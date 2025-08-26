package com.emotion.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class FeedQueryDTO {

    @Schema(description = "Feed流类型：follow-关注用户， recommend-推荐")
    private String feedType;

    @Schema(description = "最后一条记录用于分页")
    private Long lastRecord;

    @Schema(description = "最后一条记录的时间戳，用于分页")
    private Long lastTimeStamp;

    @Schema(description = "每页大小")
    private Integer pageSize = 20;

}
