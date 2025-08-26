package com.emotion.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emotion.domain.dto.UpdateInfoDTO;
import com.emotion.domain.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface UserMapper extends BaseMapper<User> {
    void updateFollowCount(@Param("userId") Long userId, @Param("change") int change);

    void updateFollowerCount(@Param("targetUserId") Long targetUserId, @Param("change") int change);

    void updateInfoById(@Param("userId") Long userId, @Param("infoDTO") UpdateInfoDTO infoDTO);
}