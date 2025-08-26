package com.emotion.service.impl;

import cn.hutool.core.util.BooleanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.emotion.client.UserServiceFeignClient;
import com.emotion.context.UserContext;
import com.emotion.domain.entity.EmotionRecord;
import com.emotion.domain.ref.UserSimpleRef;
import com.emotion.domain.vo.LikeResultVO;
import com.emotion.exception.RestException;
import com.emotion.page.EmotionPage;
import com.emotion.rest.RestResponse;
import com.emotion.service.EmotionRecordService;
import com.emotion.utils.IdUtil;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.emotion.mapper.RecordLikeMapper;
import com.emotion.domain.entity.RecordLike;
import com.emotion.service.RecordLikeService;
import org.springframework.transaction.annotation.Transactional;

import static com.emotion.constants.RedisConstant.*;

@Service
@RequiredArgsConstructor
public class RecordLikeServiceImpl extends ServiceImpl<RecordLikeMapper, RecordLike> implements RecordLikeService {


    private final RecordLikeMapper baseMapper;

    @Resource
    private EmotionRecordService emotionRecordService;

    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    @Resource
    private UserServiceFeignClient userServiceFeignClient;

    @Override
    @Transactional
    public void likesByDB(Long recordId) {
        // 1.基础校验
        // 1.1 用户登录校验
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new RestException("当前用户未登录，请登录");
        }

        // 1.2 记录合法性校验
        if (recordId == null) {
            throw new RestException("recordId不能为空");
        }
        EmotionRecord record = emotionRecordService.getById(recordId);
        if (Objects.isNull(record)) {
            throw new RestException("当前记录不存在或已被删除");
        }

        // 2.判断当前用户对该条记录是否存在点赞记录，若不存在则直接新增点赞记录
        LambdaQueryWrapper<RecordLike> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(RecordLike::getRecordId, recordId)
                .eq(RecordLike::getUserId, userId);
        RecordLike recordLike = baseMapper.selectOne(queryWrapper);
        boolean isIncrement = true;
        if (Objects.isNull(recordLike)) {
            recordLike = new RecordLike();
            recordLike.setId(IdUtil.snowflakeId());
            recordLike.setRecordId(recordId);
            recordLike.setUserId(userId);
            recordLike.setIsCancel((byte) 0);
            recordLike.setCreatedAt(LocalDateTime.now());
            recordLike.setUpdatedAt(LocalDateTime.now());

            baseMapper.insert(recordLike);
        } else if (recordLike.getIsCancel() == (byte) 1) { // 若当前点赞记录存在则验证是否已取消点赞
            updateRecordLike(recordLike, 0);
            baseMapper.updateById(recordLike);
        } else { // 若点赞记录存在且已点赞则修改其点赞状态为已取消
            updateRecordLike(recordLike, 1);
            isIncrement = false;
            baseMapper.updateById(recordLike);
        }

        // 同步更新emotion_record表中like_count字段，正常来说这里应该使用redis来记录点赞数据，而后使用定时任务将redis数据同步至emotion_record表中
        Integer change = isIncrement ? 1 : -1;
        emotionRecordService.updateLikeCount(change, recordId);
    }

    @Override
    public LikeResultVO likeOrCancel(Long recordId) {
        // 1.基础校验
        // 1.1 用户登录校验
        Long currentUserId = UserContext.getUserId();
        if (currentUserId == null) {
            throw new RestException("当前用户未登录，请登录");
        }

        // 1.2 记录合法性校验
        if (recordId == null) {
            throw new RestException("recordId不能为空");
        }
        EmotionRecord record = emotionRecordService.getById(recordId);
        if (record == null) {
            throw new RestException("当前记录不存在或已不可见");
        }
        Long authorId = record.getUserId();
        String likeSetKey = getLikeSetKey(recordId);
        String totalLikeCountKey = TOTAL_LIKE_COUNT_PREFIX + authorId;

        Boolean hasLiked = redisTemplate.opsForSet().isMember(likeSetKey, currentUserId.toString());
        Long newCount;
        if (BooleanUtil.isTrue(hasLiked)) {
            // 已经点赞，则取消点赞
            redisTemplate.opsForSet().remove(likeSetKey, currentUserId.toString());
            newCount = redisTemplate.opsForValue().decrement(RECORD_LIKE_COUNT + recordId);
            redisTemplate.opsForValue().decrement(totalLikeCountKey);
        } else {
            // 未点赞，则点赞
            redisTemplate.opsForSet().add(likeSetKey, currentUserId.toString());
            newCount = redisTemplate.opsForValue().increment(RECORD_LIKE_COUNT + recordId);
            redisTemplate.opsForValue().increment(totalLikeCountKey);
        }

        // 将当前记录Id加入“变动池”（标记需要同步到数据库）
        redisTemplate.opsForSet().add(RECORD_LIKE_UPDATE, recordId.toString());

        // 返回结果
        LikeResultVO vo = new LikeResultVO();
        vo.setRecordId(recordId);
        vo.setLikeCount(newCount == null ? 0 : newCount);
        vo.setHasLiked(!BooleanUtil.isTrue(hasLiked));

        return vo;
    }

    @Override
    public EmotionPage<UserSimpleRef> getLikedUsers(Long recordId, Integer pageNum, Integer pageSize) {
        // 1.基础校验
        // 1.1 用户登录校验
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new RestException("当前用户未登录，请登录");
        }

        // 1.2 记录合法性校验
        if (recordId == null) {
            throw new RestException("recordId不能为空");
        }
        EmotionRecord record = emotionRecordService.getById(recordId);
        if (Objects.isNull(record)) {
            throw new RestException("当前记录不存在或已被删除");
        }

        // 2.构建分页对象
        LambdaQueryWrapper<RecordLike> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(RecordLike::getRecordId, recordId)
                .eq(RecordLike::getIsCancel, 0)
                .orderByDesc(RecordLike::getCreatedAt);
        PageInfo<RecordLike> pageInfo = PageHelper.startPage(pageNum, pageSize).doSelectPageInfo(() -> baseMapper.selectList(queryWrapper));
        EmotionPage<UserSimpleRef> pageResult = new EmotionPage<>();
        pageResult.setPageNum(pageNum);
        pageResult.setPageSize(pageSize);
        if (pageInfo.getList().isEmpty()) {
            return new EmotionPage<>();
        }
        Set<Long> userIds = pageInfo.getList().stream().map(RecordLike::getUserId).collect(Collectors.toSet());
        RestResponse<Map<Long, UserSimpleRef>> userInfoResp = userServiceFeignClient.getSimpleInfo(new ArrayList<>(userIds));
        if (!userInfoResp.isSuccess() || userInfoResp.getData() == null) {
            throw new RestException("远程调用user-service失败");
        }
        Map<Long, UserSimpleRef> userMap = userInfoResp.getData();
        List<UserSimpleRef> list = pageInfo.getList().stream().map(like -> userMap.getOrDefault(like.getUserId(), new UserSimpleRef(like.getUserId()))).toList();
        pageResult.setRecords(list);
        pageResult.setTotal(pageInfo.getTotal());
        return pageResult;
    }

    private void updateRecordLike(RecordLike recordLike, int x) {
        recordLike.setIsCancel((byte) x);
        recordLike.setUpdatedAt(LocalDateTime.now());
    }

    private String getLikeSetKey(Long recordId) {
        return "record:like:set:" + recordId;
    }
}
