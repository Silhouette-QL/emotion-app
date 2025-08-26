package com.emotion.listener;

import cn.hutool.json.JSONUtil;
import com.emotion.domain.event.FollowEvent;
import com.emotion.exception.RestException;
import com.emotion.service.UserService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RocketMQMessageListener(
        topic = "user-follow-topic",
        consumerGroup = "user-follow-group"
)
public class UserFollowMessageListener implements RocketMQListener<String> {

    @Resource
    private UserService userService;


    @Override
    public void onMessage(String messageStr) {
        try {
            log.info("收到关注/取关消息: {}", messageStr);

            // 解析消息体
            FollowEvent event = JSONUtil.toBean(messageStr, FollowEvent.class);

            // 更新表中字段
            userService.updateFollowCount(event);
        } catch (Exception e) {
            log.error("处理关注消息失败：{}", messageStr, e);
            throw new RestException("消息处理失败");
        }
    }
}
