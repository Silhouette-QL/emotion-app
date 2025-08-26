package com.emotion.service;

import com.emotion.domain.entity.CommentLike;
import com.baomidou.mybatisplus.extension.service.IService;
import com.emotion.domain.vo.CommentLikeResultVO;

public interface CommentLikeService extends IService<CommentLike>{


    CommentLikeResultVO likeOrUnlike(Long commentId);
}
