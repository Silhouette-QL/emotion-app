package com.emotion.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.BooleanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.emotion.client.UserServiceFeignClient;
import com.emotion.constants.RedisConstant;
import com.emotion.context.UserContext;
import com.emotion.domain.dto.EmotionDTO;
import com.emotion.domain.entity.EmotionFile;
import com.emotion.domain.entity.RecordLike;
import com.emotion.domain.entity.RecordMessageOutBox;
import com.emotion.domain.ref.FileRef;
import com.emotion.domain.ref.UserSimpleRef;
import com.emotion.domain.support.RecordPayload;
import com.emotion.domain.vo.EmotionDailyStatVO;
import com.emotion.domain.vo.EmotionRecordVO;
import com.emotion.domain.vo.EmotionTrendVO;
import com.emotion.enums.PrimaryEmotionEnum;
import com.emotion.exception.RestException;
import com.emotion.helper.EmotionPageHelper;
import com.emotion.helper.EmotionScoreCalculator;
import com.emotion.mapper.EmotionRecordMapper;
import com.emotion.page.EmotionPage;
import com.emotion.query.EmotionQueryCondition;
import com.emotion.rest.RestResponse;
import com.emotion.service.EmotionFileService;
import com.emotion.service.RecordLikeService;
import com.emotion.service.RecordMessageOutBoxService;
import com.emotion.task.HotRankDTO;
import com.emotion.utils.IdUtil;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.google.common.collect.Lists;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import com.emotion.domain.entity.EmotionRecord;
import com.emotion.service.EmotionRecordService;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;

import static com.emotion.constants.RedisConstant.RECORD_LIKE_SET;

@Service
@RequiredArgsConstructor
public class EmotionRecordServiceImpl extends ServiceImpl<EmotionRecordMapper, EmotionRecord> implements EmotionRecordService {

    private final EmotionRecordMapper baseMapper;

    @Resource
    private EmotionFileService emotionFileService;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    @Lazy
    private RecordLikeService recordLikeService;

    @Resource
    private UserServiceFeignClient userServiceFeignClient;

    @Resource
    private Executor asyncExecutor;

    @Resource
    private RecordMessageOutBoxService recordMessageOutBoxService;

    @Override
    @Transactional
    public EmotionRecordVO emotionCreate(EmotionDTO.EmotionRecordCreateDTO dto) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new RestException("请登录");
        }


        EmotionRecordVO vo = new EmotionRecordVO();

        long recordId = IdUtil.snowflakeId();
        EmotionRecord record = new EmotionRecord(recordId);
        if (StrUtil.isNotEmpty(dto.getContent())) {
            record.setContent(dto.getContent());
            vo.setContent(dto.getContent());
        }
        record.setEmotionType(dto.getEmotionType());
        record.setUserId(userId);
        baseMapper.insert(record);

        // 远程调用用户服务获取用户信息
        Map<Long, UserSimpleRef> userMap = getUserMapByIds(List.of(userId));
        vo.setUserSimpleRef(userMap.getOrDefault(userId, new UserSimpleRef(userId)));

        // 记录创建完成后，方便analyze-service进行消费，本地消息表和记录表在同一个库里面实际上是不推荐使用异步发送的
        // 同步发送就好，异步发送很可能导致，记录未创建，但消息表生成了，这种情况没有补偿处理
        LocalDateTime now = LocalDateTime.now();
        asyncExecutor.execute(() -> {
            RecordPayload payload = getPayload(record);
            payload.setUserSimpleRef(userMap.getOrDefault(userId, new UserSimpleRef(userId)));
            RecordMessageOutBox msg = new RecordMessageOutBox();
            msg.setId(IdUtil.snowflakeId());
            msg.setTopic("CREATED_RECORD");
            msg.setStatus((byte) 0);
            msg.setTryCount(0);
            msg.setPayload(payload);
            msg.setUpdatedAt(now);
            msg.setCreatedAt(now);
            msg.setRecordId(recordId);

            recordMessageOutBoxService.save(msg);
        });

        if (CollectionUtil.isNotEmpty(dto.getFileRefs())) {
            List<FileRef> fileRefs = dto.getFileRefs();
            List<EmotionFile> batch = fileRefs.stream().map(x -> {
                EmotionFile emotionFile = new EmotionFile();
                emotionFile.setId(IdUtil.snowflakeId());
                emotionFile.setFileType(x.getType());
                emotionFile.setOriginalName(x.getOriginalFilename());
                emotionFile.setFileUrl(x.getUrl());
                emotionFile.setRecordId(record.getId());
                return emotionFile;
            }).toList();
            vo.setFileList(fileRefs);
            emotionFileService.saveBatch(batch);
        }

        BeanUtils.copyProperties(record, vo);
        Boolean isMember = stringRedisTemplate.opsForSet().isMember(RECORD_LIKE_SET, userId.toString());
        vo.setHasLiked(BooleanUtil.isTrue(isMember));

        return vo;
    }

    @Override
    public EmotionPage<EmotionRecordVO> pageQuery(EmotionQueryCondition qc) {
        Long userId = UserContext.getUserId();
        PageInfo<EmotionRecord> pageInfo = PageHelper.startPage(qc.getPageNum(), qc.getPageSize())
                .doSelectPageInfo(() -> baseMapper.findList(userId, qc));
        List<EmotionRecord> list = pageInfo.getList();
        if (CollUtil.isEmpty(list)) {
            return EmotionPageHelper.of(PageInfo.of(Lists.newArrayList()));
        }

        List<Long> recordIds = list.stream().map(EmotionRecord::getId).toList();
        List<Long> userIds = list.stream().map(EmotionRecord::getUserId).distinct().toList();
        Map<Long, List<FileRef>> fileMap = getFileMapByRecordIds(recordIds);
        Map<Long, UserSimpleRef> userMap = getUserMapByIds(userIds);
        Boolean isMember = stringRedisTemplate.opsForSet().isMember(RECORD_LIKE_SET, userId.toString());
        List<EmotionRecordVO> res = list.stream().map(x -> {
            EmotionRecordVO vo = new EmotionRecordVO();
            vo.setId(x.getId());
            vo.setRecordDate(x.getRecordDate());
            vo.setContent(x.getContent());
            vo.setEmotionType(x.getEmotionType());
            vo.setLikeCount(x.getLikeCount());
            vo.setCommentCount(x.getCommentCount());
            vo.setCreatedAt(x.getCreatedAt());
            vo.setFileList(fileMap.getOrDefault(x.getId(), Collections.emptyList()));
            vo.setUserSimpleRef(userMap.getOrDefault(x.getUserId(), new UserSimpleRef(x.getUserId())));
            vo.setHasLiked(BooleanUtil.isTrue(isMember));
            return vo;
        }).toList();
        PageInfo<EmotionRecordVO> result = PageInfo.of(res);
        result.setTotal(pageInfo.getTotal());
        result.setPageNum(pageInfo.getPageNum());
        result.setPageSize(pageInfo.getPageSize());

        return EmotionPageHelper.of(result);
    }

    @Override
    public List<EmotionRecordVO> getRecordByDate(String date) {
        if (StrUtil.isEmpty(date)) {
            throw new RestException(400, "Bad Request");
        }
        Long userId = UserContext.getUserId();
        List<EmotionRecord> list = baseMapper.findByDate(userId, date);
        if (CollUtil.isEmpty(list)) return Lists.newArrayList();
        List<Long> recordIds = list.stream().map(EmotionRecord::getId).toList();
        List<Long> userIds = list.stream().map(EmotionRecord::getUserId).distinct().toList();
        Map<Long, List<FileRef>> fileMap = getFileMapByRecordIds(recordIds);
        Map<Long, UserSimpleRef> userMap = getUserMapByIds(userIds);
        Boolean isMember = stringRedisTemplate.opsForSet().isMember(RECORD_LIKE_SET, userId.toString());
        return list.stream().map(x -> {
            EmotionRecordVO vo = new EmotionRecordVO();
            vo.setId(x.getId());
            vo.setRecordDate(x.getRecordDate());
            vo.setContent(x.getContent());
            vo.setEmotionType(x.getEmotionType());
            vo.setLikeCount(x.getLikeCount());
            vo.setCommentCount(x.getCommentCount());
            vo.setCreatedAt(x.getCreatedAt());
            vo.setFileList(fileMap.getOrDefault(x.getId(), Collections.emptyList()));
            vo.setUserSimpleRef(userMap.getOrDefault(x.getUserId(), new UserSimpleRef(x.getUserId())));
            vo.setHasLiked(BooleanUtil.isTrue(isMember));
            return vo;
        }).toList();
    }

    @Override
    public List<EmotionDailyStatVO> getDailyStat(String yearMonth) {
        Long userId = UserContext.getUserId();
        List<EmotionDailyStatVO> dailyStat = baseMapper.getDailyStat(userId, yearMonth);
        dailyStat.forEach(x -> x.setEmotionName(PrimaryEmotionEnum.getDesc(x.getEmotionType())));
        return dailyStat;
    }

    @Override
    public List<EmotionTrendVO> getTrendMonth() {
        Long userId = UserContext.getUserId();
        List<EmotionTrendVO> res = baseMapper.getTrendMonth(userId);
        res.forEach(x -> x.setEmotionName(PrimaryEmotionEnum.getDesc(x.getEmotionType())));
        return res;
    }

    @Override
    public Long queryRecordIds(Long userId) {
        List<Long> ids = baseMapper.selectList(new LambdaQueryWrapper<EmotionRecord>().eq(EmotionRecord::getUserId, userId))
                .stream()
                .map(EmotionRecord::getId)
                .toList();
        if (CollUtil.isEmpty(ids)) return 0L;
        return baseMapper.selectTotalLikeCountByIds(ids);
    }

    @Override
    public void updateLikeCount(Integer change, Long recordId) {
        baseMapper.updateLikeCount(change, recordId);
    }

    @Override
    public void updateCommentCount(Long recordId) {
        baseMapper.updateCommentCount(recordId);
    }

    @Override
    public EmotionPage<EmotionRecordVO> myLike(Integer pageNum, Integer pageSize) {

        // 基础检验
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new RestException("当前用户未登录，请登录");
        }

        // 构造查询条件
        LambdaQueryWrapper<RecordLike> likeQuery = new LambdaQueryWrapper<>();
        likeQuery.eq(RecordLike::getUserId, userId)
                .eq(RecordLike::getIsCancel, 0)
                .orderByDesc(RecordLike::getCreatedAt);

        // 分页处理
        PageInfo<RecordLike> pageInfo = PageHelper.startPage(pageNum, pageSize).doSelectPageInfo(() -> recordLikeService.list(likeQuery));
        List<RecordLike> likeList = pageInfo.getList();
        // 非空校验
        if (likeList.isEmpty()) {
            return new EmotionPage<>(pageNum, pageSize, Collections.emptyList(), 0L);
        }

        // 提取分页后的记录Id
        List<Long> recordIds = likeList.stream().map(RecordLike::getRecordId).toList();
        // 查询对应的情绪记录（过滤删除/或不可见的记录）
        List<EmotionRecord> records = baseMapper.selectList(new LambdaQueryWrapper<EmotionRecord>()
                .in(EmotionRecord::getId, recordIds)
                .eq(EmotionRecord::getIsVisible, 1));

        // 构建 recordId -> record映射，方便快速匹配
        Map<Long, EmotionRecord> recordMap = records.stream().collect(Collectors.toMap(EmotionRecord::getId, record -> record));

        // 按点赞时间顺序排列记录，与点赞顺序一致，避免乱序
        List<EmotionRecord> sortedRecords = likeList.stream().map(like -> recordMap.get(like.getRecordId())) // 匹配对应记录
                .filter(Objects::nonNull) // 过滤已删除的记录（点赞记录存在但原纪录已删除或不可见）
                .toList();

        // 批量查询记录对应的文件（基于有效记录Id，减少无效查询）
        List<Long> validRecordIds = sortedRecords.stream().map(EmotionRecord::getId).toList();
        List<Long> userIds = sortedRecords.stream().map(EmotionRecord::getUserId).distinct().toList();
        Map<Long, List<FileRef>> fileRefMap = getFileMapByRecordIds(validRecordIds);
        Map<Long, UserSimpleRef> userMap = getUserMapByIds(userIds);
        // 组装数据
        List<EmotionRecordVO> voList = sortedRecords.stream().map(x -> {
            EmotionRecordVO vo = new EmotionRecordVO();
            vo.setId(x.getId());
            vo.setEmotionType(x.getEmotionType());
            vo.setCreatedAt(x.getCreatedAt());
            vo.setContent(x.getContent());
            vo.setLikeCount(x.getLikeCount());
            vo.setCommentCount(x.getCommentCount());
            vo.setHasLiked(Boolean.TRUE);
            vo.setRecordDate(x.getRecordDate());
            vo.setFileList(fileRefMap.getOrDefault(x.getId(), Collections.emptyList()));
            vo.setUserSimpleRef(userMap.getOrDefault(x.getUserId(), new UserSimpleRef(x.getUserId())));
            return vo;
        }).toList();

        return new EmotionPage<>(pageNum, pageSize, voList, pageInfo.getTotal());
    }

    @Override
    public EmotionPage<EmotionRecordVO> getFollowFeed(Long lastRecordId, Integer pageSize) {
        Long currentUserId = UserContext.getUserId();
        if (currentUserId == null) {
            throw new RestException("请先登录");
        }

        // 1.查询当前关注用户的记录Id列表（支持游标）
        List<Long> recordIds = baseMapper.getFollowUserRecordIds(currentUserId, lastRecordId, pageSize);
        if (CollUtil.isEmpty(recordIds)) {
            return new EmotionPage<>(1, pageSize, Collections.emptyList(), 0L);
        }

        // 2.批量查询记录详情
        List<EmotionRecord> records = baseMapper.batchSelectByIds(recordIds);

        // 3. 组装VO并填充相关信息
        List<EmotionRecordVO> voList = buildFeedRecordVOs(records, currentUserId);

        return new EmotionPage<>(1, pageSize, voList, voList.size());
    }

    @Override
    public EmotionPage<EmotionRecordVO> getRecommendFeed(Long lastRecordId, Integer pageSize) {
        Long currentUserId = UserContext.getUserId();
        if (currentUserId == null) {
            throw new RestException("请先登录");
        }

        // 1. 查询推荐记录ID（基于热度排序，支持游标）
        List<Long> recordIds = baseMapper.getRecommendRecordIds(currentUserId, lastRecordId, pageSize);
        if (CollUtil.isEmpty(recordIds)) {
            return new EmotionPage<>(1, pageSize, Collections.emptyList(), 0L);
        }

        // 2. 批量查询记录详情
        List<EmotionRecord> records = baseMapper.batchSelectByIds(recordIds);

        // 3. 组装VO
        List<EmotionRecordVO> voList = buildFeedRecordVOs(records, currentUserId);

        return new EmotionPage<>(1, pageSize, voList, voList.size());
    }

    @Override
    public EmotionPage<EmotionRecordVO> getHotRank(HotRankDTO hotRankDTO) {
        Long currentUserId = UserContext.getUserId();

        // 从Redis zset中获取热榜id的列表
        String hotKey = "all".equals(hotRankDTO.getType()) ?
                RedisConstant.HOT_RECORD :
                RedisConstant.HOT_RECORDS_EMOTION + hotRankDTO.getEmotionType();

        Set<Long> recordIds = Objects.requireNonNull(stringRedisTemplate.opsForZSet()
                        .reverseRange(hotKey, 0, hotRankDTO.getSize() - 1))
                .stream()
                .map(Long::valueOf)
                .collect(Collectors.toSet());

        List<EmotionRecordVO> voList;
        if (CollUtil.isNotEmpty(recordIds)) {
            // 2. 批量查询记录详情
            List<EmotionRecord> records = baseMapper.batchSelectByIds(new ArrayList<>(recordIds));
            voList = buildFeedRecordVOs(records, currentUserId);
        } else {
            // 3. 兜底：从数据库查询
            List<EmotionRecord> records = baseMapper.getRecordsByHotScore(hotRankDTO.getSize());
            voList = buildFeedRecordVOs(records, currentUserId);
        }

        return new EmotionPage<>(1, hotRankDTO.getSize(), voList, voList.size());
    }

    @Override
    @Transactional
    public void emotionDelete(Long recordId) {
        // 基础校验
        Long userId = UserContext.getUserId();

        if (userId == null) {
            throw new RestException("当前用户未登录，请登录");
        }

        // 记录存在性校验
        EmotionRecord record = baseMapper.selectById(recordId);
        if (record == null) {
            throw new RestException("记录不见了");
        }
        // 如果已经删除过（isVisible=0），直接返回成功（幂等处理）
        if (record.getIsVisible() == 0) {
            return;
        }
        record.setIsVisible((byte) 0);
        record.setUpdatedAt(LocalDateTime.now());
        baseMapper.updateById(record);

        // 异步创建消息，保证事务提交成功后才写消息表,实际上如果本地消息表和业务表在同一个库我们一般都是采取同步的方式来进行写入并非异步
        // 以此来保证数据的稳定性
        LocalDateTime now = LocalDateTime.now();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                asyncExecutor.execute(() -> {
                    RecordPayload payload = getPayload(record);
                    RecordMessageOutBox message = new RecordMessageOutBox();
                    message.setId(IdUtil.snowflakeId());
                    message.setTopic("DELETED_RECORD");
                    message.setStatus((byte) 0);
                    message.setTryCount(0);
                    message.setCreatedAt(now);
                    message.setUpdatedAt(now);
                    message.setPayload(payload);
                    message.setRecordId(recordId);
                    recordMessageOutBoxService.save(message);
                });
            }
        });
    }


    private List<EmotionRecordVO> buildFeedRecordVOs(List<EmotionRecord> records, Long currentUserId) {
        if (records == null || records.isEmpty()) {
            return Collections.emptyList();
        }

        // 1 收集所有需要的id
        List<Long> recordIds = records.stream().map(EmotionRecord::getId).toList();
        List<Long> userIds = records.stream().map(EmotionRecord::getUserId).distinct().toList();

        // 2 批量查询文件信息
        Map<Long, List<FileRef>> fileMap = getFileMapByRecordIds(recordIds);

        // 3 批量查询用户信息
        Map<Long, UserSimpleRef> userMap = getUserMapByIds(userIds);

        // 4 查询当前用户对每条记录的点赞状态
        Map<Long, Boolean> likeStatusMap = getLikeStatusMap(recordIds, currentUserId);

        // 5 封装vo
        return records.stream().map(record -> {
            EmotionRecordVO vo = new EmotionRecordVO();
            BeanUtils.copyProperties(record, vo);

            vo.setFileList(fileMap.getOrDefault(record.getId(), Collections.emptyList()));
            vo.setUserSimpleRef(userMap.getOrDefault(record.getUserId(), new UserSimpleRef(record.getUserId())));
            vo.setHasLiked(likeStatusMap.getOrDefault(record.getId(), false));
            return vo;
        }).toList();
    }

    private Map<Long, Boolean> getLikeStatusMap(List<Long> recordIds, Long currentUserId) {
        if (recordIds == null || recordIds.isEmpty()) {
            return Map.of();
        }

        Map<Long, Boolean> result = new HashMap<>();
        for (Long id : recordIds) {
            String key = RECORD_LIKE_SET + id;
            Boolean hasLiked = stringRedisTemplate.opsForSet().isMember(key, currentUserId.toString());
            result.put(id, hasLiked);
        }
        return result;
    }

    private Map<Long, UserSimpleRef> getUserMapByIds(List<Long> userIds) {
        RestResponse<Map<Long, UserSimpleRef>> response = userServiceFeignClient.getSimpleInfo(userIds);
        if (!response.isSuccess() && response.getData() == null) {
            throw new RestException("远程获取用户服务出错");
        }
        return response.getData();
    }

    private Map<Long, List<FileRef>> getFileMapByRecordIds(List<Long> recordIds) {
        LambdaQueryWrapper<EmotionFile> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.in(EmotionFile::getRecordId, recordIds);
        return emotionFileService.list(queryWrapper).stream()
                .collect(Collectors.groupingBy(EmotionFile::getRecordId,
                        Collectors.mapping(file -> {
                            FileRef ref = new FileRef();
                            ref.setUrl(file.getFileUrl());
                            ref.setType(file.getFileType());
                            ref.setOriginalFilename(file.getOriginalName());
                            return ref;
                        }, Collectors.toList())
                ));
    }

    private RecordPayload getPayload(EmotionRecord record) {
        RecordPayload payload = new RecordPayload();
        payload.setEmotionType(record.getEmotionType());
        payload.setCreatedAt(record.getCreatedAt());
        payload.setContent(record.getContent());
        payload.setScore(EmotionScoreCalculator.calculateScore(PrimaryEmotionEnum.getDesc(record.getEmotionType())));
        return payload;
    }
}
