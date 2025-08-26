package com.emotion.task;


import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.emotion.domain.dto.UpdateInfoDTO;
import com.emotion.domain.entity.MessageOutbox;
import com.emotion.mapper.MessageOutboxMapper;
import com.emotion.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

// 同步用户修改的信息到user表中
@Component
@Slf4j
@RequiredArgsConstructor
public class SyncUserInfo {

    private final UserMapper userMapper;

    private final MessageOutboxMapper messageOutboxMapper;


    @Scheduled(cron = "0 */3 * * * ?") // 单条消息处理，性能查，若消息量巨大，对数据库压力过大
    public void syncUserInfoBySingle() {
        log.info("开始同步用户更新的个人信息>>>>>>>>>>>>");

        LambdaQueryWrapper<MessageOutbox> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(MessageOutbox::getStatus, 0)
                .orderByDesc(MessageOutbox::getCreatedAt);
        List<MessageOutbox> msgList = messageOutboxMapper.selectList(queryWrapper);
        if (msgList == null || msgList.isEmpty()) {
            log.info("本次无用户信息需要同步>>>>>>>>>>");
            return;
        }
        // 若用户重复修改信息，需要过滤出用户最后一次修改的信息
        // key为用户当前id
        Map<Long, MessageOutbox> msgMap = msgList.stream()
                .collect(Collectors.toMap(MessageOutbox::getBizId,
                                msg -> msg,
                                (existing, replacement) -> existing.getCreatedAt().isAfter(replacement.getCreatedAt()) ? existing : replacement
                        )
                );
        LocalDateTime now = LocalDateTime.now();
        for (Map.Entry<Long, MessageOutbox> entry : msgMap.entrySet()) {
            Long userId = entry.getKey();
            MessageOutbox msg = entry.getValue();
            try {
                UpdateInfoDTO infoDTO = JSONUtil.toBean(msg.getPayload(), UpdateInfoDTO.class);
                userMapper.updateInfoById(userId, infoDTO);
                msg.setStatus((byte) 1); // 处理成功
            } catch (Exception e) {
                log.error("同步数据失败", e);
                msg.setStatus((byte) 2); // 处理失败
            }
            msg.setUpdatedAt(now);
            messageOutboxMapper.updateById(msg);
        }
        log.info("用户信息同步结束，本次共同步{}条数据", msgList.size());
    }

}
