package com.emotion.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.emotion.domain.entity.MessageOutbox;
import com.emotion.service.MessageOutboxService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;

@Slf4j
@Component
@RequiredArgsConstructor
public class MsgSend {

    private final Executor asyncExecutor;

    private final RocketMQTemplate rocketMQTemplate;

    private final MessageOutboxService messageOutboxService;


    @Scheduled(cron = "0 */1 * * * ?")
    public void scanMeg() {
        log.info("开始处理关注消息>>>>>>>>>>>>>");

        LambdaQueryWrapper<MessageOutbox> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(MessageOutbox::getStatus, 0).
                orderByAsc(MessageOutbox::getCreatedAt).last("limit 100");
        List<MessageOutbox> msgList = messageOutboxService.list(queryWrapper);

        if (msgList == null || msgList.isEmpty()) {
            log.info("当前没有需要处理的消息>>>>>>>>>>>>>>");
            return;
        }

        LocalDateTime now = LocalDateTime.now();

        CountDownLatch countDownLatch = new CountDownLatch(msgList.size());
        for (MessageOutbox msg : msgList) {
            asyncExecutor.execute(() -> {
                try {
                    rocketMQTemplate.syncSend("user-follow-topic", msg.getPayload());
                    // 若正常发送则修改当前消息记录的状态值
                    msg.setStatus((byte) 1);
                } catch (Exception e) {
                    log.error("消息发送失败，msgID={}", msg.getId(), e);
                    msg.setStatus((byte) 2);
                } finally {
                    msg.setUpdatedAt(now);
                    messageOutboxService.updateById(msg);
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

        log.info("本次处理消息{}条", msgList.size());
    }
}
