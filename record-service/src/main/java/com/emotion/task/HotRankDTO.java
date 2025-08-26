package com.emotion.task;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema
public class HotRankDTO {

    @Schema(description = "热榜类型：all-全部，emotion-按情绪分类")
    private String type = "all";

    @Schema(description = "情绪类型（当type=emotion时使用）")
    private String emotionType;

    @Schema(description = "返回数量，默认50")
    private Integer size = 50;
}
