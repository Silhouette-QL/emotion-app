package com.emotion.domain.support;


import com.emotion.domain.ref.UserSimpleRef;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class RecordPayload {
    private String content;

    private Integer emotionType;

    private Double score;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    private UserSimpleRef userSimpleRef;
}
