package com.emotion.domain.vo;

import com.emotion.domain.ref.UserSimpleRef;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CommentVO {

    private Long commentId;

    private LocalDateTime createAt;

    private UserSimpleRef userSimpleRef; //当前发表评论/回复的用户信息

    private Long rootId;

    private Long parentId;

    private String content;

    private Boolean hasLiked;

    private Integer likeCount;
}
