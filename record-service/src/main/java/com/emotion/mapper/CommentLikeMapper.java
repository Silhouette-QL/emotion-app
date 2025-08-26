package com.emotion.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emotion.domain.entity.CommentLike;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Mapper
public interface CommentLikeMapper extends BaseMapper<CommentLike> {
    void batchInsert(@Param("list") List<CommentLike> list);

    void updateBatchByCommentId(@Param("commentId") Long commentId, @Param("set") Set<Long> set, @Param("isCancel") byte isCancel, @Param("now") LocalDateTime now);
}
