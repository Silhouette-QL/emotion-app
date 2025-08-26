package com.emotion.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emotion.domain.entity.Comment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;


@Mapper
public interface CommentMapper extends BaseMapper<Comment> {
    List<Comment> findFirstLevelComment(@Param("recordId") Long recordId);

    Integer findFirstLevelCount(@Param("id") Long id);

    void incrementReplyCount(@Param("finalParentId") Long finalParentId);

    long countRootComments(@Param("recordId") Long recordId);

    List<Comment> selectRootCommentsByPage(@Param("recordId")Long recordId);

    List<Comment> selectReplyPreviewsByRootIds(@Param("rootIds")List<Long> rootIds,  @Param("previewSize") Integer previewSize);

    long countRepliesByRootId(@Param("rootId") Long rootId);

    void updateCommentById(@Param("commentId") Long commentId, @Param("countLike") Integer countLike);
}
