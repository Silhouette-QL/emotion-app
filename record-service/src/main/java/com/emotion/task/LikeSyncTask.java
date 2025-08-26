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
import java.util.Set;

/**
 * 配合数据库完成点赞逻辑，若数据量巨大，则同步过程性能爆炸，因为数据太多，全部压在循环里面处理，数据库压力陡增
 */

@Slf4j
@Component
@RequiredArgsConstructor
public class LikeSyncTask {

    private final StringRedisTemplate redisTemplate;
    private final RecordLikeMapper recordLikeMapper;
    private final EmotionRecordMapper emotionRecordMapper;

    // 每10分钟同步一次（可配置）
    //@Scheduled(cron = "0 */10 * * * ?")
    public void syncLikeDataToDB() {
        log.info("开始同步记录点赞数据到数据库...");

        // 1. 扫描所有点赞相关的 key（可使用 scan，注意性能）
        Set<String> likeKeys = redisTemplate.keys("record:like:set:*");
        if (likeKeys == null || likeKeys.isEmpty()) {
            log.info("暂无点赞数据需要同步");
            return;
        }

        for (String likeSetKey : likeKeys) {
            try {
                syncOneRecordLikes(likeSetKey);
            } catch (Exception e) {
                log.error("同步点赞数据失败，key = {}", likeSetKey, e);
            }
        }

        log.info("点赞数据同步完成");
    }

    private void syncOneRecordLikes(String likeSetKey) {
        String recordIdStr = likeSetKey.substring("record:like:set:".length());
        Long recordId = Long.valueOf(recordIdStr);
        String zsetKey = "record:like:zset:" + recordIdStr;

        // 获取点赞用户
        Set<String> userIdSet = redisTemplate.opsForSet().members(likeSetKey);
        if (userIdSet == null || userIdSet.isEmpty()) return;

        int likeCount = 0;

        for (String userIdStr : userIdSet) {
            Long userId = Long.valueOf(userIdStr);

            // 判断是否已有记录
            RecordLike existing = recordLikeMapper.selectOne(
                    new LambdaQueryWrapper<RecordLike>()
                            .eq(RecordLike::getRecordId, recordId)
                            .eq(RecordLike::getUserId, userId)
            );

            if (existing == null) {
                // 新增记录
                RecordLike like = new RecordLike();
                like.setId(IdUtil.snowflakeId());
                like.setUserId(userId);
                like.setRecordId(recordId);
                like.setIsCancel((byte) 0);
                like.setCreatedAt(LocalDateTime.now());
                like.setUpdatedAt(LocalDateTime.now());
                recordLikeMapper.insert(like);
                likeCount++;
            } else if (existing.getIsCancel() == 1) {
                // 曾经取消，现在恢复点赞
                existing.setIsCancel((byte) 0);
                existing.setUpdatedAt(LocalDateTime.now());
                recordLikeMapper.updateById(existing);
                likeCount++;
            }
        }

        // 更新 emotion_record 表的 like_count
        if (likeCount > 0) {
            emotionRecordMapper.incrLikeCount(recordId, likeCount);
        }

        // 清除 Redis 中的数据（可选：视是否需保留头像展示）
        redisTemplate.delete(likeSetKey);
        redisTemplate.delete(zsetKey);
    }
}
