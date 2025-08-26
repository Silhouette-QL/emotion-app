package com.emotion.task;

import cn.hutool.core.collection.CollUtil;
import com.emotion.constants.RedisConstant;
import com.emotion.domain.entity.EmotionRecord;
import com.emotion.mapper.EmotionRecordMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Component
@Slf4j
@RequiredArgsConstructor
public class HotRankTask {

    private final StringRedisTemplate stringRedisTemplate;

    private final EmotionRecordMapper emotionRecordMapper;

    @Scheduled(fixedRate = 5 * 60 * 1000) // 5分钟= 5 * 60 * 1000毫秒
    public void hotRankTask() {
        try {
            // 1. 查询最近48小时的记录
            List<EmotionRecord> records = emotionRecordMapper.getRecentRecordsForHotRank(48, 1000);

            if (CollUtil.isEmpty(records)) {
                log.info("没有找到需要计算热榜的记录");
                return;
            }

            // 2. 计算热度分数并写入Redis
            String hotKey = RedisConstant.HOT_RECORD;
            Set<String> emotionHotKeys = new HashSet<>(); // 改用Set收集所有用到的情绪分类key

            for (EmotionRecord record : records) {
                // 计算热度分数：2*点赞数 + 3*评论数
                double hotScore = 2 * record.getLikeCount() + 3 * record.getCommentCount();

                // 时间衰减：exp(-小时数/12)
                long hoursSincePost = ChronoUnit.HOURS.between(record.getCreatedAt(), LocalDateTime.now());
                double decayedScore = hotScore * Math.exp(-hoursSincePost / 12.0);

                // 写入全局热榜
                stringRedisTemplate.opsForZSet().add(hotKey, record.getId().toString(), decayedScore);

                // 写入情绪分类热榜
                String emotionKey = RedisConstant.HOT_RECORDS_EMOTION + record.getEmotionType();
                emotionHotKeys.add(emotionKey);
                stringRedisTemplate.opsForZSet().add(emotionKey, record.getId().toString(), decayedScore);

            }

            // 3. 只保留前100名，清理过期数据
            stringRedisTemplate.opsForZSet().removeRange(hotKey, 0, -101);
            for (String emotionKey : emotionHotKeys) {
                stringRedisTemplate.opsForZSet().removeRange(emotionKey, 0, -101);
            }

            log.info("热榜计算完成，共处理{}条记录", records.size());

        } catch (Exception e) {
            log.error("热榜计算失败", e);
        }
    }
}
