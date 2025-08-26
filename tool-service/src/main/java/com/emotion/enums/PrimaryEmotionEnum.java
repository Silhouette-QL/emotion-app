package com.emotion.enums;

import com.emotion.exception.RestException;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Optional;

@Getter
@AllArgsConstructor
public enum PrimaryEmotionEnum {

    HAPPY(1, "happy"),

    SAD(2, "sad"),

    ANGRY(3, "angry"),

    FEAR(4, "fear"),

    SURPRISE(5, "excited"),

    DISGUSTED(6, "neutral"),

    CALM(7, "calm");

    private final int code;

    private final String desc;

    public static String getDesc(Integer code) {
        PrimaryEmotionEnum[] values = PrimaryEmotionEnum.values();
        Optional<PrimaryEmotionEnum> first = Arrays.stream(values).filter(value -> value.getCode() == code).findFirst();
        if (first.isEmpty()) {
            throw new RestException(400, "未知情绪");
        }
        return first.get().getDesc();
    }
}
