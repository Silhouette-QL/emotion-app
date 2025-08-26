package com.emotion.controller;

import com.emotion.aspect.PreventDuplicateSubmit;
import com.emotion.domain.dto.EmotionDTO;
import com.emotion.domain.vo.EmotionDailyStatVO;
import com.emotion.domain.vo.EmotionRecordVO;
import com.emotion.domain.vo.EmotionTrendVO;
import com.emotion.page.EmotionPage;
import com.emotion.query.EmotionQueryCondition;
import com.emotion.rest.RestResponse;
import com.emotion.service.EmotionRecordService;
import com.emotion.task.HotRankDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/records")
@Tag(name = "情绪管理接口")
@RequiredArgsConstructor
public class EmotionRecordController {

    private final EmotionRecordService emotionRecordService;

    @Operation(summary = "创建情绪记录")
    @PostMapping("/create")
    @PreventDuplicateSubmit(windowMs = 5000, message = "请勿重复提交请求")
    public RestResponse<EmotionRecordVO> emotionCreate(@RequestBody EmotionDTO.EmotionRecordCreateDTO dto) {
        return RestResponse.success(emotionRecordService.emotionCreate(dto));
    }

    @Operation(summary = "删除情绪记录")
    @PostMapping("/delete/{recordId}")
    @PreventDuplicateSubmit(windowMs = 5000, message = "请勿重复提交请求")
    public RestResponse<Object> emotionDelete(@PathVariable("recordId") Long recordId) {
        emotionRecordService.emotionDelete(recordId);
        return RestResponse.success();
    }

    @Operation(summary = "分页查询情绪记录")
    @GetMapping("/pageList")
    public RestResponse<EmotionPage<EmotionRecordVO>> queryPage(@RequestParam(value = "startDate") String startDate,
                                                                @RequestParam(value = "endDate") String endDate,
                                                                @RequestParam(value = "emotionType", required = false) Integer emotionType,
                                                                @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
                                                                @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize) {

        EmotionQueryCondition qc = EmotionQueryCondition.builder()
                .startDate(startDate)
                .endDate(endDate)
                .emotionType(emotionType)
                .build();
        qc.setPageNum(pageNum);
        qc.setPageSize(pageSize);
        return RestResponse.success(emotionRecordService.pageQuery(qc));
    }

    @Operation(summary = "查询指定日期记录")
    @GetMapping("/byDate")
    public RestResponse<List<EmotionRecordVO>> getRecordByDate(@RequestParam(value = "date") String date) {
        return RestResponse.success(emotionRecordService.getRecordByDate(date));
    }

    @Operation(summary = "某月情绪分布,饼图处理")
    @GetMapping("/statistics")
    public RestResponse<List<EmotionDailyStatVO>> getDailyStat(@Pattern(regexp = "^\\d{4}-\\d{2}$") @RequestParam(value = "yearMonth") String yearMonth) {
        return RestResponse.success(emotionRecordService.getDailyStat(yearMonth));
    }

    @Operation(summary = "查询当前用户近30天每天的情绪记录统计，用于绘制情绪趋势折线图")
    @GetMapping("/trend/month")
    public RestResponse<List<EmotionTrendVO>> getTrendMonth() {
        return RestResponse.success(emotionRecordService.getTrendMonth());
    }

    // 被user-service远程调用，获取该用户所有记录的总点赞数
    @GetMapping("/queryRecordIds")
    public RestResponse<Long> queryRecordIds(@RequestParam(value = "userId") Long userId) {
        return RestResponse.success(emotionRecordService.queryRecordIds(userId));
    }

    @Operation(summary = "我的喜欢")
    @GetMapping("/myLike")
    public RestResponse<EmotionPage<EmotionRecordVO>> myLike(@RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
                                                             @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize) {
        return RestResponse.success(emotionRecordService.myLike(pageNum, pageSize));
    }


    @Operation(summary = "关注Feed流")
    @GetMapping("/feed/follow")
    public RestResponse<EmotionPage<EmotionRecordVO>> getFollowFeed(@RequestParam(value = "lastRecordId", required = false) Long lastRecordId,
                                                                    @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize) {
        return RestResponse.success(emotionRecordService.getFollowFeed(lastRecordId, pageSize));
    }

    @Operation(summary = "推荐Feed流")
    @GetMapping("/feed/recommend")
    public RestResponse<EmotionPage<EmotionRecordVO>> getRecommendFeed(@RequestParam(value = "lastRecordId", required = false) Long lastRecordId,
                                                                       @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize) {
        return RestResponse.success(emotionRecordService.getRecommendFeed(lastRecordId, pageSize));
    }

    @Operation(summary = "获取热榜")
    @GetMapping("/hot")
    public RestResponse<EmotionPage<EmotionRecordVO>> getHotRank(HotRankDTO hotRankDTO) {
        return RestResponse.success(emotionRecordService.getHotRank(hotRankDTO));
    }
}
