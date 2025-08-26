package com.emotion.domain.vo;


import com.emotion.domain.ref.UserSimpleRef;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class RecordVO {

    private String recordId;

    private Integer emotionType;

    private String content;

    private LocalDateTime createAt;

    private UserSimpleRef userSimpleRef;

    private Double Score;

}
