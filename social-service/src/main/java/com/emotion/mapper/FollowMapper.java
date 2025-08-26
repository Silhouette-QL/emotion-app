package com.emotion.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emotion.domain.entity.Follow;
import com.emotion.task.dto.FollowSyncDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface FollowMapper extends BaseMapper<Follow> {

    Follow selectByFollows(@Param("currentUserId") Long currentUserId, @Param("targetUserId") Long targetUserId);

    long findFollowingCount(@Param("targetUserId") Long targetUserId);

    long findFollowerCount(@Param("targetUserId") Long targetUserId);

    long getFollowRelationship(@Param("currentUserId") Long currentUserId, @Param("targetUserId") Long targetUserId);

    List<Follow> findMutual(@Param("userId") Long userId);

    Follow findFollow(@Param("currentUserId") Long currentUserId, @Param("targetUserId") Long targetUserId);

    void updateFollow(@Param("currentUserId") Long currentUserId, @Param("targetUserId") Long targetUserId, @Param("isCancel") byte isCancel, @Param("updatedAt") LocalDateTime updatedAt);

    List<Follow> batchFind(@Param("queries") List<FollowSyncDTO.FollowQuery> queries);

    void batchInsert(@Param("toInsert") List<Follow> toInsert);

    void batchUpdate(@Param("toUpdate") List<Follow> toUpdate);
}
