package com.emotion.domain.vo;

import lombok.Data;

@Data
public class UserProfileVO {

    private Long userId;             // 用户ID
    private String nickname;         // 昵称
    private String avatar;           // 头像URL
    private long followCount;     // 关注数
    private long followerCount;   // 粉丝数
    private long totalLikeCount;  // 获赞总数
    private Boolean hasFollowed;     // 当前登录用户是否已关注该用户
}
