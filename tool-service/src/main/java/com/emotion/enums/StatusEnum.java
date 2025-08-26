package com.emotion.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum StatusEnum {
    ENABLED(1, "启用"),

    DISABLED(2, "禁用"),

    DELETED(-1, "已删除"),

    DRAFT(2, "草稿");

    private final int code;

    private final String desc;
}
