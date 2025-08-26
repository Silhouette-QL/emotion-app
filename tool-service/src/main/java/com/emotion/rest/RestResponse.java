package com.emotion.rest;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.google.common.collect.Lists;
import lombok.*;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@NoArgsConstructor
@Getter
@Setter
@ToString
public class RestResponse<T> implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    // 状态码
    private int code;

    // 返回消息
    private String message;

    // 承载数据
    private T data;

    // 是否成功
    private boolean success;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private List<String> errors;

    private RestResponse(T data) {
        this.success = true;
        this.data = data;
        this.code = RestCode.SUCCESS.getCode();
        this.message = RestCode.SUCCESS.getMessage();
    }

    private RestResponse(int code, String message, List<String> errors) {
        this.success = false;
        this.code = code;
        this.message = message;
        this.errors = errors;
    }


    // 成功
    public static <T> RestResponse<T> success() {
        return new RestResponse<>(null);
    }

    public static <T> RestResponse<T> success(T data) {
        return new RestResponse<>(data);
    }

    public static <T> RestResponse<T> failure(String message) {
        return failure(RestCode.SUCCESS.getCode(), message, Lists.newArrayList());
    }

    public static <T> RestResponse<T> failure(int code, String message) {
        return failure(code, message, Lists.newArrayList());
    }

    public static <T> RestResponse<T> failure(int code, String message, List<String> errors) {
        return new RestResponse<>(code, message, errors);
    }
}
