package com.emotion.query;

import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
@Builder
public class EmotionQueryCondition extends QueryCondition{

    private String startDate;

    private String endDate;

    private Integer emotionType;
}
