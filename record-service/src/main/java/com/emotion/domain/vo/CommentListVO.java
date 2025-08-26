package com.emotion.domain.vo;

import lombok.Data;

import java.util.List;

@Data
public class CommentListVO {
    private Long totalRootComments; // 一级评论总数

    private List<RootCommentVO> rootComments; // 一级评论列表（带部分回复预览）
}
