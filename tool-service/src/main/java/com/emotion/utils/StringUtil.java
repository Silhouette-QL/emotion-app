package com.emotion.utils;

import cn.hutool.core.util.StrUtil;
import org.apache.commons.lang3.StringUtils;

public class StringUtil {
    // 判空
    public static boolean isEmpty(String str) {
        return StrUtil.isEmpty(str);
    }

    // 非空
    public static boolean isNotEmpty(String str) {
        return StrUtil.isNotEmpty(str);
    }

    // 去除首尾空格
    public static String trim(String str) {
        return StrUtil.trim(str);
    }

    // 分割字符串
    public static String[] split(String str, String separator) {
        return StringUtils.split(str, separator);
    }

    // 连接字符串
    public static String join(Iterable<?> iterable, String separator) {
        return StringUtils.join(iterable, separator);
    }

    // 判断是否为数字
    public static boolean isNumeric(String str) {
        return StringUtils.isNumeric(str);
    }
}
