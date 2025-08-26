package com.emotion.controller;


import com.emotion.domain.vo.CommentDetailVO;
import com.emotion.domain.vo.CommentVO;
import com.emotion.domain.vo.ReplyVO;
import com.emotion.domain.vo.RootCommentVO;
import com.emotion.page.EmotionPage;
import com.emotion.query.QueryCondition;
import com.emotion.rest.RestResponse;
import com.emotion.service.CommentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/comment")
@Tag(name = "评论管理")
public class CommentController {

    private final CommentService commentService;

    @Operation(summary = "创建评论（一级评论/回复）")
    @PostMapping("/comments")
    public RestResponse<CommentVO> createComment(@RequestParam(value = "recordId") Long recordId,
                                                 @RequestParam(value = "content") String content,
                                                 @RequestParam(value = "rootId", required = false) Long rootId,
                                                 @RequestParam(value = "parentId", required = false) Long parentId) {
        return RestResponse.success(commentService.createComment(recordId, content, rootId, parentId));
    }

    @Operation(summary = "删除自己的评论")
    @DeleteMapping("/comments/{commentId}")
    public RestResponse<Object> deleteComment(@PathVariable("commentId") Long commentId) {
        commentService.deleteById(commentId);
        return RestResponse.success();
    }

    @Operation(summary = "展示当前记录下的评论列表,基于树结构嵌套处理，十分麻烦，在实际开发中基本不会被使用")
    @GetMapping("/records/comments")
    public RestResponse<EmotionPage<CommentDetailVO>> getCommentDetail(@RequestParam(value = "recordId") Long recordId,
                                                                       @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
                                                                       @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize) {
        QueryCondition qc = new QueryCondition();
        qc.setPageNum(pageNum);
        qc.setPageSize(pageSize);
        return RestResponse.success(commentService.commentDetail(recordId, qc));
    }


    @Operation(summary = "展示当前记录下的一级评论列表")
    @GetMapping("/comments/records/{recordId}")
    public RestResponse<EmotionPage<RootCommentVO>> getRootComments(
            @PathVariable Long recordId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize
    ) {
        EmotionPage<RootCommentVO> resultPage = commentService.getRootComments(recordId, pageNum, pageSize);
        // 直接返回EmotionPage<RootCommentVO>
        return RestResponse.success(resultPage);
    }

    @Operation(summary = "查询一级评论下的所有子回复")
    @GetMapping("/comments/root/{rootId}/replies")
    public RestResponse<EmotionPage<ReplyVO>> getRepliesByRootId(
            @PathVariable Long rootId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "20") Integer pageSize
    ) {
        EmotionPage<ReplyVO> replyPage = commentService.getRepliesByRootId(rootId, pageNum, pageSize);
        return RestResponse.success(replyPage);
    }
}
