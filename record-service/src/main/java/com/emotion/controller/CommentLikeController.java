package com.emotion.controller;


import com.emotion.domain.vo.CommentLikeResultVO;
import com.emotion.rest.RestResponse;
import com.emotion.service.CommentLikeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/comment/like")
@Tag(name = "评论点赞")
@RequiredArgsConstructor
public class CommentLikeController {

    private final CommentLikeService commentLikeService;

    @Operation(summary = "评论点赞或取消点赞")
    @PostMapping("/likeOrUnlike/{commentId}")
    public RestResponse<CommentLikeResultVO> likeOrUnlike(@PathVariable("commentId") Long commentId) {
        return RestResponse.success(commentLikeService.likeOrUnlike(commentId));
    }
}
