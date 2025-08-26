package com.emotion.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.emotion.domain.entity.RecordMessageOutBox;
import com.emotion.domain.support.RecordPayload;
import com.emotion.mapper.RecordMessageOutBoxMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.apache.rocketmq.spring.support.RocketMQHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;

@Component
@Slf4j
@RequiredArgsConstructor
public class SyncMesToAnalyze {

    private final RocketMQTemplate rocketMqTemplate;

    private final RecordMessageOutBoxMapper recordMessageOutBoxMapper;

    private final Executor asyncExecutor;

    @Scheduled(cron = "0 */1 * * * ?")
    public void syncMesToAnalyze() {
        log.info("本次消息同步开始>>>>>>>>>>>>>>");

        int batchSize = 500; // 每次最多取 500 条
        int maxRetry = 5;    // 最多重试 5 次
        // 批量扫描record_message_outbox表中status为0的数据
        LambdaQueryWrapper<RecordMessageOutBox> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(RecordMessageOutBox::getStatus, 0)
                .orderByDesc(RecordMessageOutBox::getCreatedAt)
                .last("limit " + batchSize);
        List<RecordMessageOutBox> msgList = recordMessageOutBoxMapper.selectList(queryWrapper);
        if (msgList.isEmpty()) {
            log.info("本次无待同步消息>>>>>>>>>>>>>>>>");
            return;
        }
        CountDownLatch countDownLatch = new CountDownLatch(msgList.size());
        // 异步线程开始发送消息
        for (RecordMessageOutBox msg : msgList) {
            asyncExecutor.execute(() -> {
                try {
                    // 如果直接对retryCount进行先取再改再更新，显然会出现并发安全问题
                    // 所以我们采用占坑再发送的方式
                    // 1 抢占：ready（0） -> sending（10）
                    int taken = recordMessageOutBoxMapper.markSending(msg.getId(), (byte) 0, (byte) 10);
                    if (taken == 0) {
                        return;
                    }

                    // 2) 发送（推荐加业务 key / tag，便于追踪；幂等靠 recordId 当 ES _id）
                    Message<RecordPayload> message = MessageBuilder
                            .withPayload(Objects.isNull(msg.getPayload()) ? new RecordPayload() : msg.getPayload())
                            .setHeader(RocketMQHeaders.KEYS, msg.getRecordId().toString()) // 业务检索键
                            .setHeader("topicName", msg.getTopic()) // 当前消息的主题内容，方便消费者知晓本条消息到底是做插入还是删除
                            .build();
                    rocketMqTemplate.syncSend("user-record-topic", message, 3000);

                    // 3) 成功落库 sending(10) -> sent(1)
                    recordMessageOutBoxMapper.markSent(msg.getId(), (byte) 10);
                } catch (Exception e) {
                    log.error("消息发送失败，recordId={}", msg.getRecordId(), e);

                    // 4) 失败回退：SENDING(10) -> (retry+1<max ? READY(0) : DEAD(2))
                    // 重试机制非常有必要，这是因为mq可能连接超时，导致消息投递不及时
                    recordMessageOutBoxMapper.onSendFailed(msg.getId(), (byte) 10, maxRetry);
                } finally {
                    countDownLatch.countDown();
                }
            });
        }

        try {
            countDownLatch.await(); // 等待所有异步任务完成，确保批次完整处理
        } catch (InterruptedException e) {
            log.error("等待消息发送线程被中断", e);
            Thread.currentThread().interrupt();
        }

        log.info("本次消息同步结束，共同步{}条消息", msgList.size());
    }
}
