package com.emotion.utils;

public class IdUtil {
    // 生成UUID（无-）
    public static String uuid() {
        return cn.hutool.core.util.IdUtil.simpleUUID();
    }

    // 生成雪花ID
    public static long snowflakeId() {
        return cn.hutool.core.util.IdUtil.getSnowflake().nextId();
    }
}
