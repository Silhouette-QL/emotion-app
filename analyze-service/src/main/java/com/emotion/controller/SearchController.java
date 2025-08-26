package com.emotion.controller;

import com.emotion.domain.vo.RecordVO;
import com.emotion.domain.vo.StatsVO;
import com.emotion.domain.vo.TrendVO;
import com.emotion.domain.vo.HotSearchVO;
import com.emotion.page.EmotionPage;
import com.emotion.rest.RestResponse;
import com.emotion.service.ElasticSearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@Tag(name = "搜索服务")
@RequestMapping("/api/search")
@RestController
@RequiredArgsConstructor
public class SearchController {

    private final ElasticSearchService elasticSearchService;

    @Operation(summary = "全文检索")
    @GetMapping("/searchVal")
    public RestResponse<EmotionPage<RecordVO>> getContent(@RequestParam String searchVal,
                                                          @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
                                                          @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize) {
        return RestResponse.success(elasticSearchService.getContent(searchVal, pageNum, pageSize));
    }

    @Operation(summary = "当前用户的情绪聚合统计")
    @GetMapping("/stats/emotions")
    public RestResponse<List<StatsVO>> statsEmotions() {
        return RestResponse.success(elasticSearchService.getStatsEmotions());
    }

    @Operation(summary = "高级搜索 - 支持情绪类型、时间范围、分数范围过滤")
    @PostMapping("/advanced-search")
    public RestResponse<EmotionPage<RecordVO>> advancedSearch(@RequestParam(required = false) String searchVal,
                                                              @RequestParam(required = false) Integer emotionType,
                                                              @Parameter(description = "开始时间，格式：yyyy-MM-dd HH:mm:ss")
                                                              @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
                                                              @RequestParam(required = false) LocalDateTime startTime,
                                                              @Parameter(description = "结束时间，格式：yyyy-MM-dd HH:mm:ss")
                                                              @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
                                                              @RequestParam(required = false) LocalDateTime endTime,
                                                              @RequestParam(required = false) Integer minScore,
                                                              @RequestParam(required = false) Integer maxScore,
                                                              @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
                                                              @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize) {
        return RestResponse.success(elasticSearchService.advancedSearch(searchVal, emotionType, startTime, endTime, minScore, maxScore, pageNum, pageSize));
    }

    @Operation(summary = "获取热门搜索词")
    @GetMapping("/hot-search")
    public RestResponse<List<HotSearchVO>> getHotSearchWords(@RequestParam(value = "type", defaultValue = "DAY") String type,
                                                             @RequestParam(value = "limit", defaultValue = "10") Integer limit) {
        return RestResponse.success(elasticSearchService.getHotSearchWords(type, limit));
    }

    @Operation(summary = "情绪趋势分析")
    @GetMapping("/trend/emotions")
    public RestResponse<List<TrendVO>> getEmotionTrend(@RequestParam(value = "timeRange", defaultValue = "WEEK") String timeRange,
                                                       @RequestParam(required = false) Integer emotionType) {
        return RestResponse.success(elasticSearchService.getEmotionTrend(timeRange, emotionType));
    }


    @Operation(summary = "获取用户搜索历史")
    @GetMapping("/history")
    public RestResponse<List<String>> getSearchHistory(@RequestParam(value = "limit", defaultValue = "20") Integer limit) {
        return RestResponse.success(elasticSearchService.getSearchHistory(limit));
    }

    @Operation(summary = "清空用户搜索历史")
    @DeleteMapping("/history")
    public RestResponse<Boolean> clearSearchHistory() {
        elasticSearchService.clearSearchHistory();
        return RestResponse.success(true);
    }
}
