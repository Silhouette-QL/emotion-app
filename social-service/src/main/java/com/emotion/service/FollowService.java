package com.emotion.service;

import com.emotion.domain.entity.Follow;
import com.baomidou.mybatisplus.extension.service.IService;
import com.emotion.domain.vo.FollowVO;
import com.emotion.domain.vo.UserCountVO;
import com.emotion.page.EmotionPage;
import com.emotion.query.QueryCondition;


public interface FollowService extends IService<Follow>{

    // 走数据库新配合RocketMQ发送关注消息，user-service完成监听异步更新关注数据
    void follows(Long targetUserId);

    UserCountVO getUserCountById(Long targetUserId);

    EmotionPage<FollowVO> getFollowList(QueryCondition queryCondition);

    EmotionPage<FollowVO> getFansList(QueryCondition queryCondition);

    EmotionPage<FollowVO> getMutualFollowList(QueryCondition queryCondition);

    // 走Redis配合RocketMQ发送关注消息，user-service完成监听异步更新关注数据
    void followsByRedis(Long targetUserId);
}
