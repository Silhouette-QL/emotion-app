package com.emotion.aspect;

import java.lang.annotation.*;

// 接口防抖处理
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface PreventDuplicateSubmit {
    /** 去重窗口，毫秒 */
    long windowMs() default 3000;

    /**
     * 唯一键（SpEL 表达式），为空则默认使用：用户ID + 方法签名
     */
    String key() default "";

    /**
     * 提示信息
     */
    String message() default "操作过于频繁，请稍后再试";
}
