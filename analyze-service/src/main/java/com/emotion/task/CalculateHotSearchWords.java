package com.emotion.task;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

import static com.emotion.constants.RedisConstant.HOT_SEARCH_KEY_PREFIX;
import static com.emotion.constants.RedisConstant.SEARCH_WORD_COUNT_KEY;

@Component
@Slf4j
@RequiredArgsConstructor
public class CalculateHotSearchWords {

    private final StringRedisTemplate stringRedisTemplate;

    @Scheduled(cron = "0 0 * * * ?")
    public void calculateHotSearchWords() {
        try {
            // 获取总搜索计数并排序取前50
            Map<Object, Object> entries = stringRedisTemplate.opsForHash().entries(SEARCH_WORD_COUNT_KEY);
            List<Map.Entry<Object, Object>> sortedWords = entries.entrySet().stream()
                    .sorted((e1, e2) -> Long.compare(
                            Long.parseLong(e2.getValue().toString()),
                            Long.parseLong(e1.getValue().toString())
                    ))
                    .limit(50)
                    .toList();

            // 清空旧的热门词列表
            stringRedisTemplate.delete(HOT_SEARCH_KEY_PREFIX + "general");

            // 写入新的热门词列表
            for (Map.Entry<Object, Object> entry : sortedWords) {
                stringRedisTemplate.opsForList().rightPush(HOT_SEARCH_KEY_PREFIX + "general",
                        entry.getKey() + ":" + entry.getValue());
            }

            log.info("热门搜索词计算完成，共{}个热门词", sortedWords.size());
        } catch (Exception e) {
            log.error("计算热门搜索词失败", e);
        }
    }
}
