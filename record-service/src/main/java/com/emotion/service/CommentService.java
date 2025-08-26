package com.emotion.service;

import com.emotion.domain.entity.Comment;
import com.baomidou.mybatisplus.extension.service.IService;
import com.emotion.domain.vo.*;
import com.emotion.page.EmotionPage;
import com.emotion.query.QueryCondition;

public interface CommentService extends IService<Comment> {


    CommentVO createComment(Long recordId, String content, Long rootId, Long parentId);

    void deleteById(Long commentId);

    EmotionPage<CommentDetailVO> commentDetail(Long recordId, QueryCondition qc);

    EmotionPage<RootCommentVO> getRootComments(Long recordId, Integer pageNum, Integer pageSize);

    EmotionPage<ReplyVO> getRepliesByRootId(Long rootId, Integer pageNum, Integer pageSize);
}

