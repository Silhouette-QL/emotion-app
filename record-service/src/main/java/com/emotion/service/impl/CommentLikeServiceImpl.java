package com.emotion.service.impl;

import cn.hutool.core.util.BooleanUtil;
import com.emotion.context.UserContext;
import com.emotion.domain.entity.Comment;
import com.emotion.domain.vo.CommentLikeResultVO;
import com.emotion.exception.RestException;
import com.emotion.mapper.CommentLikeMapper;
import com.emotion.service.CommentService;
import jakarta.annotation.Resource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.emotion.domain.entity.CommentLike;
import com.emotion.service.CommentLikeService;

import java.util.Objects;

import static com.emotion.constants.RedisConstant.*;

@Service
public class CommentLikeServiceImpl extends ServiceImpl<CommentLikeMapper, CommentLike> implements CommentLikeService {

    @Resource
    private CommentLikeMapper baseMapper;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private CommentService commentService;

    @Override
    public CommentLikeResultVO likeOrUnlike(Long commentId) {
        // 1.基础校验
        Long userId = UserContext.getUserId();
        if (userId == null) throw new RestException("当前用户未登录，请登录");

        // 1.1 评论存在性校验
        if (commentId == null) {
            throw new RestException("commentId不能为空");
        }
        Comment comment = commentService.getById(commentId);
        if (Objects.isNull(comment) || comment.getIsVisible() == 0) {
            throw new RestException("当前评论不存在或已被删除");
        }
        String key = COMMENT_LIKE_PREFIX + commentId;
        Boolean hasLiked = stringRedisTemplate.opsForSet().isMember(key, userId.toString());
        Long newCount;
        if (Boolean.TRUE.equals(hasLiked)) {
            // 若已经点赞，则取消点赞
            stringRedisTemplate.opsForSet().remove(COMMENT_LIKE_PREFIX + commentId, userId.toString());
            newCount = stringRedisTemplate.opsForValue().decrement(COMMENT_LIKE_COUNT + commentId);
        } else {
            stringRedisTemplate.opsForSet().add(COMMENT_LIKE_PREFIX + commentId, userId.toString());
            newCount = stringRedisTemplate.opsForValue().increment(COMMENT_LIKE_COUNT + commentId);
        }

        // 将点赞情况有变动的评论id放入“变动池”，等待后续将数据同步至数据库中
        stringRedisTemplate.opsForSet().add(COMMENT_LIKE_UPDATE, commentId.toString());

        // 封装VO进行返回
        CommentLikeResultVO vo = new CommentLikeResultVO();
        vo.setCommentId(commentId);
        vo.setLikeCount(newCount == null ? 0 : newCount);
        vo.setHasLiked(!BooleanUtil.isTrue(hasLiked));

        return vo;
    }
}
