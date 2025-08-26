package com.emotion.task;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Set;

import static com.emotion.constants.RedisConstant.SEARCH_WORD_COUNT_KEY_DAILY;

@Component
@Slf4j
@RequiredArgsConstructor
public class CleanExpiredDailyCounts {

    private final StringRedisTemplate stringRedisTemplate;

    // 清理过期的每日搜索词统计
    @Scheduled(cron = "0 0 1 * * ?")  // 每天凌晨1点执行
    public void cleanExpiredDailySearchWordCounts() {
        try {
            String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
            // 获取Redis中所有以search:word:count:daily:开头的key
            Set<String> keys = stringRedisTemplate.keys(SEARCH_WORD_COUNT_KEY_DAILY.replace("%s", "*") + "*");
            if (keys != null) {
                for (String key : keys) {
                    // 提取日期部分
                    String date = key.substring(SEARCH_WORD_COUNT_KEY_DAILY.length() - 8);
                    // 删除7天前的数据
                    if (!today.equals(date)) {
                        LocalDate dataDate = LocalDate.parse(date, DateTimeFormatter.ofPattern("yyyyMMdd"));
                        if (dataDate.isBefore(LocalDate.now().minusDays(7))) {
                            stringRedisTemplate.delete(key);
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.error("清理过期每日搜索词统计失败", e);
        }
    }
}
