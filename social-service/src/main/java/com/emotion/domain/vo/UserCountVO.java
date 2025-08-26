package com.emotion.domain.vo;


import lombok.Data;

@Data
public class UserCountVO {

    private long followerCount; // 粉丝数量

    private long followingCount; // 关注数量

    private Boolean hasFollowed; // 是否已经关注
}
