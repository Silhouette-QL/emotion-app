package com.emotion.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.emotion.domain.entity.RecordLike;
import com.emotion.mapper.EmotionRecordMapper;
import com.emotion.mapper.RecordLikeMapper;
import com.emotion.utils.IdUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import static com.emotion.constants.RedisConstant.*;

@Slf4j
@Component
@RequiredArgsConstructor
public class SyncUpdateRecords {

    private final StringRedisTemplate stringRedisTemplate;

    private final RecordLikeMapper recordLikeMapper;

    private final EmotionRecordMapper emotionRecordMapper;

    @Scheduled(cron = "0 */4 * * * ?")// 每10分钟执行一次
    public void syncUpdateRecords() {
        log.info("Sync update records>>>>>>>>>>>>>");

        // 1. 从变动池获取一批记录ID（最多获取五百条，控制压力）
        List<String> updateRecordIds = stringRedisTemplate.opsForSet().pop(RECORD_LIKE_UPDATE, 500);
        if (updateRecordIds == null || updateRecordIds.isEmpty()) {
            log.info("无记录变更，同步结束>>>>>>>>>>>>>>>");
            return;
        }
        // 2.批量处理这批记录
        for (String recordIdStr : updateRecordIds) {
            Long recordId = Long.valueOf(recordIdStr);
            try {
                syncSingleRecord(recordId); // 同步单条记录
            } catch (Exception e) {
                log.error("同步记录[{}]的点赞数据失败，将重试", recordId, e);
                stringRedisTemplate.opsForSet().add(RECORD_LIKE_UPDATE, recordIdStr);
            }
        }
        log.info("本次同步完成，处理记录数{}", updateRecordIds.size());
    }

    private void syncSingleRecord(Long recordId) {
        String likeSetKey = RECORD_LIKE_SET + recordId;
        String countKey = RECORD_LIKE_COUNT + recordId;

        // 1.从redis获取当前记录的所有点赞用户和点赞数
        Set<String> userIdStrs = stringRedisTemplate.opsForSet().members(likeSetKey);
        Long likeCount = stringRedisTemplate.opsForValue().get(countKey) != null ? Long.parseLong(Objects.requireNonNull(stringRedisTemplate.opsForValue().get(countKey))) : 0L;

        if (userIdStrs == null || userIdStrs.isEmpty()) {
            userIdStrs = Collections.emptySet();
        }
        Set<Long> userIds = userIdStrs.stream().map(Long::valueOf).collect(Collectors.toSet());

        // 2.从数据库查询该记录现有的点赞数据（方便比对）
        List<RecordLike> dbLikes = recordLikeMapper.selectList(new LambdaQueryWrapper<RecordLike>().eq(RecordLike::getRecordId, recordId));
        Map<Long, RecordLike> dbLikeMap = dbLikes.stream().collect(Collectors.toMap(RecordLike::getUserId, like -> like));

        // 3.计算需要新增、恢复、取消的用户
        Set<Long> needAdd = new HashSet<>(); // redis有，db无
        Set<Long> needRecover = new HashSet<>(); // redis有，db有，但is_cancel=1
        Set<Long> needCancel = new HashSet<>(); // redis无，但db有且is_cancel = 0
        for (Long userId : userIds) {
            RecordLike dbLike = dbLikeMap.get(userId);
            if (dbLike == null) {
                needAdd.add(userId);
            } else if (dbLike.getIsCancel() == 1) {
                needRecover.add(userId);
            }
        }
        for (Map.Entry<Long, RecordLike> entry : dbLikeMap.entrySet()) {
            Long userId = entry.getKey();
            RecordLike dbLike = entry.getValue();
            if (!userIds.contains(userId) && dbLike.getIsCancel() == 0) {
                needCancel.add(userId);
            }
        }

        // 4.批量更新数据库
        LocalDateTime now = LocalDateTime.now();
        // 4.1批量新增
        if (!needAdd.isEmpty()) {
            List<RecordLike> addList = needAdd.stream().map(userId -> {
                RecordLike recordLike = new RecordLike();
                recordLike.setUserId(userId);
                recordLike.setRecordId(recordId);
                recordLike.setId(IdUtil.snowflakeId());
                recordLike.setIsCancel((byte) 0);
                recordLike.setCreatedAt(now);
                recordLike.setUpdatedAt(now);
                return recordLike;
            }).toList();
            recordLikeMapper.batchInsert(addList);
        }

        // 4.2批量恢复
        if (!needRecover.isEmpty()) {
            recordLikeMapper.batchUpdateIsCancel(recordId, needRecover, (byte) 0, now);
        }

        // 4.3批量取消（is_cancel=1）
        if (!needCancel.isEmpty()) {
            recordLikeMapper.batchUpdateIsCancel(recordId, needCancel, (byte) 1, now);
        }

        // 5更新记录的总点赞数直接覆盖为redis中的最新值
        emotionRecordMapper.updateLikeCountById(recordId, likeCount);

        log.info("本次同步记录[{}]完成：新增{}，恢复{}，取消{}，总点赞数{}", recordId, needAdd.size(), needRecover.size(), needCancel.size(), likeCount);
    }
}
