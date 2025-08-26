package com.emotion.domain.vo;

import com.emotion.domain.ref.UserSimpleRef;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;


@Data
public class RootCommentVO {
    // 一级评论自身信息
    private Long commentId; // 评论ID
    private String content; // 评论内容
    private Long likeCount; // 点赞数
    private LocalDateTime createdAt; // 发布时间
    private UserSimpleRef user; // 发布者信息
    private Boolean isTop; // 是否置顶
    private Boolean hasLiked; // 是否点赞

    // 子回复相关信息
    private Long totalReplyCount; // 该一级评论下的子回复总数
    private List<ReplyVO> replyPreviews; // 子回复预览（比如前3条）
    private Boolean hasMoreReply; // 是否有更多子回复（用于显示“查看全部”按钮）

}
