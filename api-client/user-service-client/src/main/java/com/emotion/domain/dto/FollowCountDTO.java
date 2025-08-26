package com.emotion.domain.dto;


import lombok.Data;

@Data
public class FollowCountDTO {

    // 被关注或取关者的用户Id"
    private Long targetUserId;

    //当前操作类型是取关还是关注，1为关注，2为取关
    private Integer operationType;

}
