package com.emotion.task;

import cn.hutool.json.JSONUtil;
import com.emotion.domain.entity.Follow;
import com.emotion.domain.entity.MessageOutbox;
import com.emotion.domain.event.FollowEvent;
import com.emotion.mapper.FollowMapper;
import com.emotion.service.MessageOutboxService;
import com.emotion.task.dto.FollowSyncDTO;
import com.emotion.utils.IdUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.emotion.constants.RedisConstant.FOLLOW_CHANGE_PREFIX;
import static com.emotion.constants.RedisConstant.FOLLOW_INFO_PREFIX;

@Component
@Slf4j
@RequiredArgsConstructor
public class SyncUpdateFollow {

    private final MessageOutboxService messageOutboxService;

    private final FollowMapper followMapper;

    private final StringRedisTemplate stringRedisTemplate;

    @Scheduled(cron = "0 */1 * * * ?")
    public void sync() {
        log.info("同步关注数据开始>>>>>>>>>>>>>>>");
        List<String> followRelationship = stringRedisTemplate.opsForSet().pop(FOLLOW_CHANGE_PREFIX, 500);
        if (followRelationship == null || followRelationship.isEmpty()) {
            log.info("本次无关注数据同步");
            return;
        }
        log.info("本次待同步的关系数量：{}", followRelationship.size());

        List<FollowSyncDTO> syncList = new ArrayList<>(followRelationship.size());

        for (String ship : followRelationship) {
            // 解析关系标识：currentUserId:targetUserId
            String[] split = ship.split(":");
            if (split.length != 2) {
                log.warn("无效的关系标识：{}，跳过处理", ship);
                continue;
            }
            long currentUserId;
            long targetUserId;
            try {
                currentUserId = Long.parseLong(split[0]);
                targetUserId = Long.parseLong(split[1]);
            } catch (NumberFormatException e) {
                log.warn("关系标识格式错误：{}，跳过处理", ship, e);
                continue;
            }

            // 获取对应的hash元数据
            String infoKey = FOLLOW_INFO_PREFIX + ship;
            Map<Object, Object> infoMap = stringRedisTemplate.opsForHash().entries(infoKey);
            if (infoMap.isEmpty()) {
                log.warn("关系标识{}对应的元数据不存在，跳过处理", ship);
                continue;
            }
            // 解析元数据
            FollowSyncDTO dto = new FollowSyncDTO();
            dto.setCurrentUserId(currentUserId);
            dto.setTargetUserId(targetUserId);
            dto.setIsCancel(infoMap.getOrDefault("is_cancel", "1").toString()); // 默认取关
            dto.setCreatedAt(LocalDateTime.parse((String) infoMap.get("created_at"), DateTimeFormatter.ofPattern("yyyy-MM-dd:HH:mm:ss")));
            dto.setUpdatedAt(LocalDateTime.parse((String) infoMap.get("updated_at"), DateTimeFormatter.ofPattern("yyyy-MM-dd:HH:mm:ss")));

            syncList.add(dto);

            // 清理redis中已经读取的元数据
            stringRedisTemplate.delete(infoKey);
        }

        if (syncList.isEmpty()) {
            log.info("有效待同步数据为空，结束同步");
            return;
        }

        // 批量查询数据库中已有的关系，减少循环查询
        List<FollowSyncDTO.FollowQuery> queries = syncList.stream().map(dto ->
                new FollowSyncDTO.FollowQuery(dto.getCurrentUserId(), dto.getTargetUserId())
        ).toList();

        List<Follow> existingFollows = followMapper.batchFind(queries);
        Map<String, Follow> existMap = existingFollows.stream().collect(Collectors.toMap(x -> x.getUserId() + ":" + x.getFollowUserId(), Function.identity()));

        // 分类处理：新增、更新（取消/恢复关注）
        List<Follow> toInsert = new ArrayList<>();
        List<Follow> toUpdate = new ArrayList<>();


        for (FollowSyncDTO dto : syncList) {
            String key = dto.getCurrentUserId() + ":" + dto.getTargetUserId();
            Follow exist = existMap.get(key);
            String isCancel = dto.getIsCancel();

            if ("0".equals(isCancel)) {
                if (exist == null) {
                    Follow follow = new Follow();
                    follow.setId(IdUtil.snowflakeId());
                    follow.setUserId(dto.getCurrentUserId());
                    follow.setFollowUserId(dto.getTargetUserId());
                    follow.setCreatedAt(dto.getCreatedAt());
                    follow.setUpdatedAt(dto.getUpdatedAt());
                    follow.setIsCancel((byte) 0);
                    toInsert.add(follow);
                }
            } else if (exist != null && exist.getIsCancel() == 1) {
                // 恢复关注
                exist.setIsCancel((byte) 0);
                exist.setUpdatedAt(dto.getUpdatedAt());
                toUpdate.add(exist);

            } else { // 需要取消

                if (exist != null && exist.getIsCancel() == 0) {
                    exist.setIsCancel((byte) 1);
                    exist.setUpdatedAt(dto.getUpdatedAt());
                    toUpdate.add(exist);

                }
            }
        }

        List<MessageOutbox> msgToSave = new ArrayList<>();
        if (!toInsert.isEmpty()) {
            followMapper.batchInsert(toInsert);
            log.info("批量新增关注关系{}条", toInsert.size());
            for (Follow follow : toInsert) {
                FollowEvent event = new FollowEvent();
                event.setCurrentUserId(follow.getUserId());
                event.setTargetUserId(follow.getFollowUserId());
                event.setOperationType(1);

                MessageOutbox msg = getMessageOutbox(follow, event);
                msg.setMessageType("FOLLOW");
                msgToSave.add(msg);
            }
        }
        if (!toUpdate.isEmpty()) {
            followMapper.batchUpdate(toUpdate);
            log.info("批量更新关注关系{}条", toUpdate.size());

            for (Follow follow : toUpdate) {
                FollowEvent event = new FollowEvent();
                event.setCurrentUserId(follow.getUserId());
                event.setTargetUserId(follow.getFollowUserId());
                // 关注状态：0 关注，1 取消关注
                event.setOperationType(follow.getIsCancel() == 1 ? 2 : 1);

                MessageOutbox msg = getMessageOutbox(follow, event);
                msg.setMessageType(event.getOperationType() == 1 ? "FOLLOW" : "UNFOLLOW");
                msgToSave.add(msg);
            }
        }

        messageOutboxService.batchInsert(msgToSave);

        log.info("关注关系同步完成>>>>>>>>>>>>>>>>>>>>>>>>");
    }

    private static @NotNull MessageOutbox getMessageOutbox(Follow follow, FollowEvent event) {
        MessageOutbox msg = new MessageOutbox();
        msg.setId(IdUtil.snowflakeId());
        msg.setBizId(follow.getId());
        msg.setPayload(JSONUtil.toJsonStr(event));
        msg.setStatus((byte) 0);
        msg.setRetryCount(0);
        msg.setNextRetryTime(null);
        msg.setCreatedAt(LocalDateTime.now());
        msg.setUpdatedAt(LocalDateTime.now());
        return msg;
    }
}
