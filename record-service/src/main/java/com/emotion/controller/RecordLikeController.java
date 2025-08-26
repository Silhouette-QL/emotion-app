package com.emotion.controller;

import com.emotion.domain.ref.UserSimpleRef;
import com.emotion.domain.vo.LikeResultVO;
import com.emotion.page.EmotionPage;
import com.emotion.rest.RestResponse;
import com.emotion.service.RecordLikeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/record_like")
@RequiredArgsConstructor
@Tag(name = "情绪记录点赞相关接口")
public class RecordLikeController {

    private final RecordLikeService recordLikeService;

    @Operation(description = "点赞/取消点赞")
    @PostMapping("/{recordId}")
    public RestResponse<LikeResultVO> recordId(@PathVariable("recordId") Long recordId) {
        return RestResponse.success(recordLikeService.likeOrCancel(recordId));
    }

    @Operation(summary = "查询记录的点赞用户")
    @GetMapping("/users/{recordId}")
    public RestResponse<EmotionPage<UserSimpleRef>> getLikedUsers(@PathVariable("recordId") Long recordId,
                                                                  @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
                                                                  @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize) {
        return RestResponse.success(recordLikeService.getLikedUsers(recordId, pageNum, pageSize));
    }
}
