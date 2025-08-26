package com.emotion.domain.vo;

import lombok.Data;

import java.util.List;

@Data
public class ReplyListVO {
    private Long rootId; // 所属一级评论ID
    private Integer totalReplyCount; // 子回复总数
    private List<CommentItemVO> replies; // 所有子回复（扁平化，包含二级、三级...）
    private Boolean hasMore; // 是否有更多（分页用）
}
