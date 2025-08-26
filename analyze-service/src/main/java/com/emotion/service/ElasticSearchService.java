package com.emotion.service;

import com.emotion.domain.support.RecordPayload;
import com.emotion.domain.vo.RecordVO;
import com.emotion.domain.vo.StatsVO;
import com.emotion.domain.vo.TrendVO;
import com.emotion.domain.vo.HotSearchVO;
import com.emotion.page.EmotionPage;

import java.time.LocalDateTime;
import java.util.List;

public interface ElasticSearchService {

    void syncRecordToES(RecordPayload payload, String recordId, String topicName);

    EmotionPage<RecordVO> getContent(String searchVal, Integer pageNum, Integer pageSize);

    List<StatsVO> getStatsEmotions();

    // 高级搜索 - 支持情绪类型、时间范围、分数范围过滤
    EmotionPage<RecordVO> advancedSearch(String searchVal, Integer emotionType, LocalDateTime startTime,
                                        LocalDateTime endTime, Integer minScore, Integer maxScore,
                                        Integer pageNum, Integer pageSize);

    // 获取热门搜索词
    List<HotSearchVO> getHotSearchWords(String type, Integer limit);

    // 情绪趋势分析
    List<TrendVO> getEmotionTrend(String timeRange, Integer emotionType);


    // 获取用户搜索历史
    List<String> getSearchHistory(Integer limit);

    // 清空用户搜索历史
    void clearSearchHistory();
}
