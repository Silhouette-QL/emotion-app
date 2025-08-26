package com.emotion.domain.vo;

import com.emotion.domain.ref.ReplyRef;
import com.emotion.domain.ref.UserSimpleRef;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class CommentDetailVO {
    private Long commentId;
    private String content;
    private Integer likeCount; // 原 commentLike
    private Integer replyCount;
    private Byte isTop;
    private UserSimpleRef userSimpleRef; // 评论者信息
    private Long rootId;
    private Long parentId;
    @JsonFormat(pattern = "yyyy:MM:dd:HH:mm:ss", locale = "zh", timezone = "GMT+8")
    private LocalDateTime createdAt; // 原 createAt
    private List<ReplyRef> replyRefs;
}
