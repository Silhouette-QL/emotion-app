package com.emotion.domain.vo;


import lombok.Data;

import java.io.Serial;
import java.io.Serializable;


@Data
public class EmotionDailyStatVO implements Serializable {


    @Serial
    private static final long serialVersionUID = 400250721475142994L;

    private Integer count;

    private Integer emotionType; // 情绪类型

    private String emotionName;
}
