package com.emotion.domain.vo;

import com.emotion.domain.ref.UserSimpleRef;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ReplyVO {
    private Long replyId; // 回复ID
    private String content; // 回复内容
    private LocalDateTime createdAt; // 回复时间
    private Integer likeCount; // 点赞数
    private UserSimpleRef replier; // 回复者信息
    private UserSimpleRef repliedUser; // 被回复者信息（如果是回复某个人）
    private Long parentId; // 父评论ID（可能是一级评论ID，也可能是其他子回复ID）
    private Boolean hasLiked; // 是否点赞
}
