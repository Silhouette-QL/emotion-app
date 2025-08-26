package com.emotion.listener;

import cn.hutool.json.JSONUtil;
import com.emotion.domain.support.RecordPayload;
import com.emotion.service.ElasticSearchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.common.message.MessageExt;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Slf4j
@Component
@RequiredArgsConstructor
@RocketMQMessageListener(
        consumerGroup = "analyse-service-consumer-group",
        topic = "user-record-topic"
)
public class RecordMessageListener implements RocketMQListener<MessageExt> {

    private final ElasticSearchService esService;

    @Override
    public void onMessage(MessageExt messageExt) {
        try {
            // 消息头
            String recordId = messageExt.getKeys();
            // 获取自定义header
            String topicName = messageExt.getUserProperty("topicName");

            // 消息体
            String body = new String(messageExt.getBody(), StandardCharsets.UTF_8);
            RecordPayload payload = JSONUtil.toBean(body, RecordPayload.class);

            // 同步至ES中
            esService.syncRecordToES(payload, recordId, topicName);
        } catch (Exception e) {
            log.error("同步消息异常，消息将由 RocketMQ 重试: {}", e.getMessage(), e);
            // 抛出 RuntimeException，让 RocketMQ 进行重试
            throw new RuntimeException(e);
        }
    }
}
