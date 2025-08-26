package com.emotion.helper;

import java.util.HashMap;
import java.util.Map;

public class EmotionScoreCalculator {

    private static final Map<String, Double> SCORE_MAP = new HashMap<>();

    static {
        SCORE_MAP.put("happy", 1.0);
        SCORE_MAP.put("excited", 0.8);
        SCORE_MAP.put("calm", 0.3);
        SCORE_MAP.put("neutral", 0.0);
        SCORE_MAP.put("sad", -0.5);
        SCORE_MAP.put("angry", -0.8);
        SCORE_MAP.put("fear", -0.6);
    }

    /**
     * 根据 emotionType 返回情绪分值
     * @param emotionType 情绪类型
     * @return 分值（-1.0 ~ 1.0）
     */
    public static Double calculateScore(String emotionType) {
        if (emotionType == null) {
            return 0.0;
        }
        return SCORE_MAP.getOrDefault(emotionType.toLowerCase(), 0.0);
    }
}
