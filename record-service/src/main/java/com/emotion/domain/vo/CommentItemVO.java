package com.emotion.domain.vo;

import com.emotion.domain.ref.UserSimpleRef;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CommentItemVO {
    // 1、基础信息
    private Long commentId; // 评论/回复Id
    private String content; // 内容
    private Integer likeCount; // 点赞数
    @JsonFormat(pattern = "yyyy:MM:dd:HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createdAt; // 创建时间

    // 2、层级关系
    private Long rootId; // 根评论ID（始终指向一级评论ID）
    private Long parentId; // 父评论ID（一级评论为0，回复指向被回复的ID）
    private Integer level; // 层级（1=一级评论，2=二级回复，3=三级回复...）

    // 用户信息
    private UserSimpleRef user; // 评论者/回复者信息

    // 4. 被回复者信息（仅回复需要，用于前端显示“回复 @XXX”）
    private UserSimpleRef repliedUser; // 被回复的用户（如回复“用户A”，则这里是用户A的信息

    // 5. 特殊标记
    private Boolean isAuthorReply; // 是否为作者回复（用于前端高亮）
    private Boolean isTop; // 是否置顶（仅一级评论有效）
}
