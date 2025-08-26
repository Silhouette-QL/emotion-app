package com.emotion.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.emotion.domain.entity.CommentLike;
import com.emotion.mapper.CommentLikeMapper;
import com.emotion.mapper.CommentMapper;
import com.emotion.utils.IdUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import static com.emotion.constants.RedisConstant.*;

@Component
@RequiredArgsConstructor
@Slf4j
public class SyncUpdateComments {

    private final StringRedisTemplate stringRedisTemplate;

    private final CommentMapper commentMapper;

    private final CommentLikeMapper commentLikeMapper;

    @Scheduled(cron = "0 */2 * * * ?")
    public void syncUpdateComments() {
        log.info("评论数据同步过程开始>>>>>>>>>>>>>>>");
        List<String> updateCommentIds = stringRedisTemplate.opsForSet().pop(COMMENT_LIKE_UPDATE, 500);

        if (updateCommentIds == null || updateCommentIds.isEmpty()) {
            log.info("无评论数据变更，同步结束>>>>>>>>>>>>>>>");
            return;
        }

        for (String commentIdStr : updateCommentIds) {
            Long commentId = Long.valueOf(commentIdStr);
            try {
                syncSingleComments(commentId);
            } catch (Exception e) {
                log.info("同步评论[{}]失败，将重试", commentIdStr);
                stringRedisTemplate.opsForSet().add(COMMENT_LIKE_UPDATE, commentIdStr);
            }
        }

        log.info("本次同步过程结束,处理数据{}", updateCommentIds.size());
    }

    private void syncSingleComments(Long commentId) {
        String commentLikeKey = COMMENT_LIKE_PREFIX + commentId;
        String countLikeKey = COMMENT_LIKE_COUNT + commentId;

        // 该条评论的点赞用户id集合
        Set<String> userIdStrs = stringRedisTemplate.opsForSet().members(commentLikeKey);
        // 该条评论的点赞用户数
        Integer countLike = Integer.parseInt(Objects.requireNonNull(stringRedisTemplate.opsForValue().get(countLikeKey)));
        if (userIdStrs == null || userIdStrs.isEmpty()) {
            userIdStrs = Collections.emptySet();
        }
        Set<Long> userIds = userIdStrs.stream().map(Long::valueOf).collect(Collectors.toSet());

        // 从db中查询该评论现有的点赞数据
        List<CommentLike> dbLikes = commentLikeMapper.selectList(new LambdaQueryWrapper<CommentLike>().eq(CommentLike::getCommentId, commentId));
        Map<Long, CommentLike> dbLikeMap = dbLikes.stream().collect(Collectors.toMap(CommentLike::getUserId, commentLike -> commentLike));

        // 点赞行为就三种状态，点赞、取消、再赞
        // 计算需要新增、恢复、取消的用户
        // is_cancel为0则为在赞状态，为1则为取消点赞
        Set<Long> needAdd = new HashSet<>(); // 该用户id在redis中有，但db中没有的
        Set<Long> needRecover = new HashSet<>(); // 该用户id再redis中有，但在db中有，且is_cancel=1，说明之前点过赞，后来取消了，现在又重新点赞
        Set<Long> needCancel = new HashSet<>(); // 该用户id在redis中没有，但在db中有，且is_cancel = 0

        for (Long userId : userIds) {
            CommentLike commentLike = dbLikeMap.get(userId);
            // 说明数据库中没有，需要新增
            if (commentLike == null) {
                needAdd.add(userId);
            } else if (commentLike.getIsCancel() == 1) {
                needRecover.add(userId);
            }
        }
        for (Map.Entry<Long, CommentLike> entry : dbLikeMap.entrySet()) {
            Long userId = entry.getKey();
            CommentLike dbCommentLike = entry.getValue();
            if (!userIds.contains(userId) && dbCommentLike.getIsCancel() == 0) {
                needCancel.add(userId);
            }
        }

        // 批量更新数据库，插入在该条评下下新点赞的用户
        // 直接点赞
        LocalDateTime now = LocalDateTime.now();
        if (!needAdd.isEmpty()) {
            List<CommentLike> list = needAdd.stream().map(userId -> {
                CommentLike commentLike = new CommentLike();
                commentLike.setId(IdUtil.snowflakeId());
                commentLike.setCommentId(commentId);
                commentLike.setUserId(userId);
                commentLike.setIsCancel((byte) 0);
                commentLike.setCreatedAt(now);
                commentLike.setUpdatedAt(now);
                return commentLike;
            }).toList();
            commentLikeMapper.batchInsert(list);
        }

        // 点赞后取消
        // 批量取消 is_cancel = 1
        if (!needCancel.isEmpty()) {
            commentLikeMapper.updateBatchByCommentId(commentId, needRecover, (byte) 1, now);
        }

        // 点赞后取消再点赞
        // 批量恢复 is_cancel = 1
        if (!needRecover.isEmpty()) {
            commentLikeMapper.updateBatchByCommentId(commentId, needRecover, (byte) 0, now);
        }

        commentMapper.updateCommentById(commentId, countLike);

        log.info("本次同步评论数据[{}]完成：新增{}，恢复{}，取消{}，总点赞数{}", commentId, needAdd.size(), needRecover.size(), needCancel.size(), countLike);
    }
}
