package com.emotion.domain.ref;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class ReplyRef {

    private Long commentId;
    private String content;
    private UserSimpleRef userSimpleRef; // 回复者信息
    private Long parentId; // 直接父评论ID
    private Long rootId; // 根评论ID（一级评论ID）
    private Integer likeCount; // 原 commentLike
    @JsonFormat(pattern = "yyyy:MM:dd:HH:mm:ss", locale = "zh", timezone = "GMT+8")
    private LocalDateTime createdAt; // 新增：回复时间
    //支持三级回复
    private List<ReplyRef> childReplies;

}
