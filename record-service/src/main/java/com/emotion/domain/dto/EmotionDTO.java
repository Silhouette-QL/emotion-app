package com.emotion.domain.dto;


import com.emotion.domain.ref.FileRef;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

public class EmotionDTO {

    @Data
    public static class EmotionRecordCreateDTO {

        @Schema(description = "文字内容")
        private String content;

        @NotBlank(message = "情绪类型不能为空")
        private Integer emotionType;

        @Schema(description = "上传后的URL列表")
        private List<FileRef> fileRefs;
    }

    @Data
    public static class FeedQueryDTO {
        @Schema(description = "Feed流类型：follow-关注用户，recommend-推荐")
        private String feedType = "follow";
        
        @Schema(description = "最后一条记录的ID，用于分页")
        private Long lastRecordId;
        
        @Schema(description = "最后一条记录的时间戳，用于分页")
        private Long lastTimestamp;
        
        @Schema(description = "每页大小")
        private Integer pageSize = 20;
    }
}
