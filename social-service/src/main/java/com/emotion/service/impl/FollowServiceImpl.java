package com.emotion.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.emotion.client.UserServiceFeignClient;
import com.emotion.constants.MessageTypeConstant;
import com.emotion.context.UserContext;
import com.emotion.domain.entity.MessageOutbox;
import com.emotion.domain.event.FollowEvent;
import com.emotion.domain.ref.UserSimpleRef;
import com.emotion.domain.vo.FollowVO;
import com.emotion.domain.vo.UserCountVO;
import com.emotion.exception.RestException;
import com.emotion.page.EmotionPage;
import com.emotion.query.QueryCondition;
import com.emotion.rest.RestResponse;
import com.emotion.service.MessageOutboxService;
import com.emotion.utils.IdUtil;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.jetbrains.annotations.NotNull;
import org.springframework.data.redis.core.RedisOperations;
import org.springframework.data.redis.core.SessionCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.emotion.mapper.FollowMapper;
import com.emotion.domain.entity.Follow;
import com.emotion.service.FollowService;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;

import static com.emotion.constants.RedisConstant.*;

@Service
@Slf4j
@RequiredArgsConstructor
public class FollowServiceImpl extends ServiceImpl<FollowMapper, Follow> implements FollowService {

    private final FollowMapper baseMapper;

    @Resource
    private UserServiceFeignClient userServiceFeignClient;

    @Resource
    private RocketMQTemplate rocketMQTemplate;

    @Resource
    private MessageOutboxService messageOutboxService;

    @Resource
    private Executor asyncExecutor;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Override
    @Transactional
    public void follows(Long targetUserId) {
        // 远程调用user-service服务来判断当前目标用户是否存在
        RestResponse<Boolean> existResp = userServiceFeignClient.checkUserExist(targetUserId);

        if (!existResp.isSuccess() || !existResp.getData()) {
            throw new RestException("该用户不存在");
        }

        Long currentUserId = UserContext.getUserId();
        int operationType = 1; // 默认当前为关注操作
        // 验证当前关注关系是否存在
        Follow follow = baseMapper.selectByFollows(currentUserId, targetUserId);
        // 若当前关注关系不存在，则直接新增一条关注消息
        if (Objects.isNull(follow)) {
            follow = new Follow();
            follow.setId(IdUtil.snowflakeId());
            follow.setUserId(currentUserId);
            follow.setFollowUserId(targetUserId);
            baseMapper.insert(follow);
        } else if (follow.getIsCancel() == 1) {
            // 若当前关注关系已存在则验证其状态是否为已取关，若为已取关则修改为正常，即用户关注后取消关注再重新关注
            follow.setIsCancel((byte) 0);
            follow.setUpdatedAt(LocalDateTime.now());
            baseMapper.updateById(follow);
        } else {
            // 若此时关注关系为正常状态即正在关注，此时则取消关注
            follow.setIsCancel((byte) 1);
            follow.setUpdatedAt(LocalDateTime.now());
            operationType = 2;
            baseMapper.updateById(follow);
        }

        // 消息具体内容的载体
        FollowEvent followEvent = new FollowEvent(currentUserId, targetUserId, operationType);

        // 通过消息队列异步处理user表中的关注数以及被关注数
        // 封装消息
        MessageOutbox messageOutbox = createMessageOutbox(follow);
        messageOutbox.setMessageType(operationType == 1 ? MessageTypeConstant.FOLLOW : MessageTypeConstant.UNFOLLOW);
        messageOutbox.setPayload(JSONUtil.toJsonStr(followEvent));

        messageOutboxService.save(messageOutbox);

        // 异步发送
        asyncExecutor.execute(() ->
        {
            try {
                rocketMQTemplate.syncSend("user-follow-topic", messageOutbox.getPayload());
                // 若正常发送则修改当前消息记录的状态值
                messageOutbox.setStatus((byte) 1);
                messageOutboxService.updateById(messageOutbox);
            } catch (Exception e) {
                messageOutbox.setStatus((byte) 2);
                messageOutbox.setRetryCount(messageOutbox.getRetryCount() + 1);
                messageOutbox.setNextRetryTime(LocalDateTime.now().plusMinutes(5L));
                messageOutboxService.updateById(messageOutbox);
            }
        });
    }

    @Override
    public UserCountVO getUserCountById(Long targetUserId) {
        Long currentUserId = UserContext.getUserId();

        UserCountVO vo = new UserCountVO();

        // 统计目标用户关注数
        long followingCount = baseMapper.findFollowingCount(targetUserId);
        vo.setFollowingCount(followingCount);

        // 统计目标用户粉丝数
        long followerCount = baseMapper.findFollowerCount(targetUserId);
        vo.setFollowerCount(followerCount);

        // 判断当前用户是否已经关注目标用户
        long countRes = baseMapper.getFollowRelationship(currentUserId, targetUserId);
        vo.setHasFollowed(countRes > 0);

        return vo;
    }

    @Override
    public EmotionPage<FollowVO> getFollowList(QueryCondition queryCondition) {
        Long userId = UserContext.getUserId();

        // 1、启动分页
        PageHelper.startPage(queryCondition.getPageNum(), queryCondition.getPageSize());

        // 2、查询分页后的关注记录
        LambdaQueryWrapper<Follow> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Follow::getUserId, userId)
                .eq(Follow::getIsCancel, (byte) 0)
                .orderByDesc(Follow::getCreatedAt);
        List<Follow> follows = baseMapper.selectList(queryWrapper);


        // 3、手机目标用户ID
        List<Long> ids = follows.stream().map(Follow::getFollowUserId).toList();

        // 4、封装初步FollowVO列表
        Map<Long, FollowVO> collect = follows.stream().collect(Collectors.toMap(
                Follow::getFollowUserId,
                follow -> {
                    FollowVO vo = new FollowVO();
                    vo.setUserId(follow.getFollowUserId());
                    vo.setCreateAt(follow.getCreatedAt());
                    return vo;
                }
        ));

        if (CollUtil.isNotEmpty(ids)) {
            // 5、远程获取用户基本信息
            RestResponse<Map<Long, UserSimpleRef>> infoByIdsResp = userServiceFeignClient.getSimpleInfo(ids);
            Map<Long, UserSimpleRef> data = infoByIdsResp.getData();
            if (!infoByIdsResp.isSuccess() || data == null) {
                throw new RestException("远程调用失败");
            }
            // 6 合并用户信息
            for (Map.Entry<Long, UserSimpleRef> entry : data.entrySet()) {
                Long key = entry.getKey();
                UserSimpleRef value = entry.getValue();
                FollowVO vo = collect.get(key);
                if (vo != null) {
                    vo.setAvatarUrl(value.getAvatarUrl());
                    vo.setNickName(value.getNickName());
                }
            }
        }

        // 7、构造分页结果
        PageInfo<Follow> pageInfo = new PageInfo<>(follows);
        List<FollowVO> list = new ArrayList<>(collect.values());
        EmotionPage<FollowVO> result = new EmotionPage<>();
        result.setRecords(list);
        result.setTotal(pageInfo.getTotal());
        result.setPageNum(pageInfo.getPageNum());
        result.setPageSize(pageInfo.getPageSize());

        // 8、返回封装分页结果
        return result;
    }

    @Override
    public EmotionPage<FollowVO> getFansList(QueryCondition queryCondition) {
        // 1、获取当前用户ID
        Long currentUserId = UserContext.getUserId();

        // 2、开始分页查询
        PageHelper.startPage(queryCondition.getPageNum(), queryCondition.getPageSize());
        LambdaQueryWrapper<Follow> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Follow::getFollowUserId, currentUserId)
                .eq(Follow::getIsCancel, (byte) 0)
                .orderByDesc(Follow::getCreatedAt);
        List<Follow> myFans = baseMapper.selectList(queryWrapper);

        // 3、获取所有粉丝用户的id集合
        List<Long> ids = myFans.stream().map(Follow::getUserId).toList();

        // 4、数据转换
        Map<Long, FollowVO> collect = myFans.stream().collect(Collectors.toMap(Follow::getUserId, follow -> {
            FollowVO vo = new FollowVO();
            vo.setUserId(follow.getUserId());
            vo.setCreateAt(follow.getCreatedAt());
            return vo;
        }));

        if (CollUtil.isNotEmpty(ids)) {
            // 5、开始远程调用，使用user-service服务
            RestResponse<Map<Long, UserSimpleRef>> infoByIdsResp = userServiceFeignClient.getSimpleInfo(ids);
            Map<Long, UserSimpleRef> data = infoByIdsResp.getData();
            if (!infoByIdsResp.isSuccess() || data == null) {
                throw new RestException("远程调用异常");
            }
            for (Map.Entry<Long, UserSimpleRef> entry : data.entrySet()) {
                Long key = entry.getKey();
                UserSimpleRef value = entry.getValue();
                FollowVO vo = collect.get(key);
                if (vo != null) {
                    vo.setNickName(value.getNickName());
                    vo.setAvatarUrl(value.getAvatarUrl());
                }
            }
        }

        // 6、封装分页参数
        PageInfo<Follow> pageInfo = new PageInfo<>(myFans);
        List<FollowVO> list = new ArrayList<>(collect.values());
        EmotionPage<FollowVO> result = new EmotionPage<>();
        result.setPageSize(pageInfo.getPageSize());
        result.setPageNum(pageInfo.getPageNum());
        result.setTotal(pageInfo.getTotal());
        result.setRecords(list);

        return result;
    }

    @Override
    public EmotionPage<FollowVO> getMutualFollowList(QueryCondition qc) {
        Long userId = UserContext.getUserId();
        if (userId == null) throw new RestException("当前用户未登录，请登录");

        // 获取当前用户的粉丝列表
        PageInfo<Follow> pageInfo = PageHelper.startPage(qc.getPageNum(), qc.getPageSize()).doSelectPageInfo(() -> baseMapper.findMutual(userId));
        List<Follow> list = pageInfo.getList();
        if (list.isEmpty()) {
            return new EmotionPage<>(qc.getPageNum(), qc.getPageNum(), Collections.emptyList(), 0L);
        }
        List<Long> userIds = list.stream().map(Follow::getFollowUserId).toList();
        RestResponse<Map<Long, UserSimpleRef>> infoResp = userServiceFeignClient.getSimpleInfo(userIds);
        if (!infoResp.isSuccess() || infoResp.getData() == null) {
            throw new RestException("远程获取用户信息失败");
        }
        Map<Long, UserSimpleRef> userMap = infoResp.getData();
        List<FollowVO> resultList = list.stream().map(x -> {
            FollowVO vo = new FollowVO();
            UserSimpleRef userRef = userMap.get(x.getUserId());
            if (userRef == null) {
                log.warn("用户信息不存在,userId{}", x.getUserId());
                return null;
            }
            vo.setAvatarUrl(userRef.getAvatarUrl());
            vo.setUserId(userRef.getUserId());
            vo.setNickName(userRef.getNickName());
            vo.setCreateAt(x.getCreatedAt());
            return vo;
        }).filter(Objects::nonNull).toList();
        return new EmotionPage<>(qc.getPageNum(), qc.getPageSize(), resultList, pageInfo.getTotal());
    }

    @Override
    public void followsByRedis(Long targetUserId) {
        // 远程调用user-service服务来判断当前目标用户是否存在
        RestResponse<Boolean> existResp = userServiceFeignClient.checkUserExist(targetUserId);

        if (!existResp.isSuccess() || !existResp.getData()) {
            throw new RestException("该用户不存在");
        }

        // 验证用户是否登录
        Long currentUserId = UserContext.getUserId();
        if (currentUserId == null) throw new RestException("当前用户未登录，请登录");

        Boolean hasFollowed = stringRedisTemplate.opsForSet()
                .isMember(FOLLOW_USER_PREFIX + currentUserId, targetUserId.toString());

        stringRedisTemplate.execute((SessionCallback<Object>) new SessionCallback<Object>() {
            @Override
            public Object execute(@NotNull RedisOperations operations) {
                RedisOperations<String, String> stringOps = (RedisOperations<String, String>) operations;
                stringOps.multi();

                String changeRecord = currentUserId + ":" + targetUserId;
                String followInfoKey = FOLLOW_INFO_PREFIX + changeRecord;
                String followKey = FOLLOW_USER_PREFIX + currentUserId;
                String fansKey = FANS_USER_PREFIX + targetUserId;
                String userInfoKey = USER_INFO_PREFIX + currentUserId;
                String now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd:HH:mm:ss"));


                if (Boolean.TRUE.equals(hasFollowed)) {
                    // 若已关注，则取关，对应目标用户的粉丝数也应移除当前用户id
                    stringOps.opsForSet().remove(followKey, targetUserId.toString());
                    stringOps.opsForSet().remove(fansKey, currentUserId.toString());
                    stringOps.opsForHash().put(followInfoKey, "is_cancel", "1");
                    stringOps.opsForHash().increment(userInfoKey, "followCount", -1L);
                } else {
                    // 若未关注，则关注，对应目标用户的粉丝数应添加当前用户id
                    stringOps.opsForSet().add(followKey, targetUserId.toString());
                    stringOps.opsForSet().add(fansKey, currentUserId.toString());
                    stringOps.opsForHash().put(followInfoKey, "is_cancel", "0");
                    stringOps.opsForHash().increment(userInfoKey, "followCount", 1L);
                }

                stringOps.opsForHash().put(followInfoKey, "created_at", now);
                stringOps.opsForHash().put(followInfoKey, "updated_at", now);
                stringOps.opsForSet().add(FOLLOW_CHANGE_PREFIX, changeRecord);

                operations.exec();
                return null;
            }
        });
    }


    private MessageOutbox createMessageOutbox(Follow follow) {
        MessageOutbox messageOutbox = new MessageOutbox();
        messageOutbox.setId(IdUtil.snowflakeId());
        messageOutbox.setBizId(follow.getId());
        messageOutbox.setStatus((byte) 0);
        messageOutbox.setRetryCount(0);
        messageOutbox.setNextRetryTime(LocalDateTime.now());
        messageOutbox.setCreatedAt(LocalDateTime.now());

        return messageOutbox;
    }
}
