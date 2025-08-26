package com.emotion.domain.vo;

import lombok.Data;

@Data
public class LikeResultVO {

    private Long recordId;

    private Long likeCount;

    private Boolean hasLiked;
}
