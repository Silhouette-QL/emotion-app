package com.emotion.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class FollowVO {

    private String nickName;

    private String avatarUrl;

    private Long userId; // 可以是当前我的关注列表中，所有被关注者的用户id，也可以是我的粉丝中所有粉丝的用户id

    private LocalDateTime createAt;
}
