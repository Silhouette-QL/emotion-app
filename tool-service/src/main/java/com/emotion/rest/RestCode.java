package com.emotion.rest;

import lombok.AllArgsConstructor;
import lombok.Getter;

import javax.servlet.http.HttpServletResponse;
import java.util.Arrays;

@Getter
@AllArgsConstructor
public enum RestCode {
    // 200 操作成功
    SUCCESS(HttpServletResponse.SC_OK, "操作成功"),

    // 400 非法请求参数
    BAD_REQUEST(HttpServletResponse.SC_BAD_REQUEST, "非法请求参数"),

    // 401 请求未授权
    UN_AUTHORIZED(HttpServletResponse.SC_UNAUTHORIZED, "请求未授权"),

    // 404 没找到请求
    NOT_FOUND(HttpServletResponse.SC_NOT_FOUND, "没找到请求"),

    //500 服务器内部异常
    INTERNAL_SERVER_ERROR(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "服务器内部异常"),

    /**
     * 504 网关未能及时响应
     */
    GATEWAY_TIMEOUT(HttpServletResponse.SC_GATEWAY_TIMEOUT, "网关服务请求超时"),

    /**
     * 503 服务暂时不可用
     */
    SERVICE_UNAVAILABLE(HttpServletResponse.SC_SERVICE_UNAVAILABLE, "服务暂时不可用");

    private final int code;
    private final String message;


    public static RestCode valueOf(int statusCode) {
        RestCode series = resolve(statusCode);
        if (series == null) {
            throw new IllegalArgumentException("No matching constant for [" + statusCode + "]");
        } else {
            return series;
        }
    }

    public static RestCode resolve(int statusCode) {
        RestCode[] temp = values();
        return Arrays.stream(temp).filter(s -> s.getCode() == statusCode).findFirst().orElse(RestCode.INTERNAL_SERVER_ERROR);
    }
}
