package com.emotion.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum GenderEnum {
    MALE(0, "男性"),

    FEMALE(1, "女性"),

    UNKNOWN(2, "未知");

    private final int code;

    private final String desc;
}
