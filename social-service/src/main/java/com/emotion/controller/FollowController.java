package com.emotion.controller;

import com.emotion.domain.vo.FollowVO;
import com.emotion.domain.vo.UserCountVO;
import com.emotion.page.EmotionPage;
import com.emotion.query.QueryCondition;
import com.emotion.rest.RestResponse;
import com.emotion.service.FollowService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/social")
@Tag(name = "用户关注")
@RequiredArgsConstructor
public class FollowController {

    private final FollowService followService;

    @Operation(summary = "关注/取关用户")
    @PostMapping("/followsAndUnfollow")
    public RestResponse<Object> follows(@RequestParam(value = "targetUserId") Long targetUserId) {
        followService.followsByRedis(targetUserId);
        return RestResponse.success();
    }

    @GetMapping("/follow/count")
    public RestResponse<UserCountVO> getUserCountById(@RequestParam(value = "targetUserId") Long targetUserId) {
        return RestResponse.success(followService.getUserCountById(targetUserId));
    }

    @Operation(summary = "获取当前用户的关注列表")
    @GetMapping("/follow-list")
    public RestResponse<EmotionPage<FollowVO>> getFollowList(@RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
                                                             @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize) {
        QueryCondition queryCondition = new QueryCondition();
        queryCondition.setPageNum(pageNum);
        queryCondition.setPageSize(pageSize);
        return RestResponse.success(followService.getFollowList(queryCondition));
    }

    @Operation(summary = "获取当前用户的粉丝列表")
    @GetMapping("/fans-list")
    public RestResponse<EmotionPage<FollowVO>> getFansList(@RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
                                                             @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize) {
        QueryCondition queryCondition = new QueryCondition();
        queryCondition.setPageNum(pageNum);
        queryCondition.setPageSize(pageSize);
        return RestResponse.success(followService.getFansList(queryCondition));
    }

    @Operation(summary = "获取当前用户的互关列表")
    @GetMapping("/mutual-follow")
    public RestResponse<EmotionPage<FollowVO>> getMutualFollowList(@RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
                                                               @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize) {
        QueryCondition queryCondition = new QueryCondition();
        queryCondition.setPageNum(pageNum);
        queryCondition.setPageSize(pageSize);
        return RestResponse.success(followService.getMutualFollowList(queryCondition));
    }
}
