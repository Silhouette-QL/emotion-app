package com.emotion.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

@Data
public class EmotionTrendVO implements Serializable {


    @Serial
    private static final long serialVersionUID = 1536867603181895455L;

    private String date;        // 日期，格式：yyyy-MM-dd

    private Integer emotionType; // 情绪类型（1, "开心"）(2, "伤心")(3, "生气")(4, "恐惧")(5, "惊讶")(6, "厌恶")(7, "冷静")

    private Integer count;       // 该类型情绪当天出现的次数

    private String emotionName; // 情绪名称
}
