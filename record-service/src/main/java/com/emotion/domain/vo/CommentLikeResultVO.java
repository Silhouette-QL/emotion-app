package com.emotion.domain.vo;


import lombok.Data;

@Data
public class CommentLikeResultVO {
    private Long commentId; // 当前评论的主键ID

    private Long likeCount; // 点赞数

    private Boolean hasLiked; // 是否点赞
}
