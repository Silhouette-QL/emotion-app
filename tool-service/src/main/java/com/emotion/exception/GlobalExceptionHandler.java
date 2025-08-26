package com.emotion.exception;

import com.emotion.rest.RestCode;
import com.emotion.rest.RestResponse;
import jakarta.validation.ConstraintViolationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // 处理自定义RestException异常
    @ExceptionHandler(RestException.class)
    public RestResponse<Object> handlerRestException(RestException e) {
        return RestResponse.failure(e.getCode(), e.getMessage());
    }

    // 处理其他异常
    @ExceptionHandler(Exception.class)
    public RestResponse<Object> handleException(Exception ex) {
        // 生产环境可隐藏详细异常信息
        return RestResponse.failure(RestCode.INTERNAL_SERVER_ERROR.getCode(), "服务器内部异常，请联系管理员");
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public RestResponse<Void> handleValidationException(ConstraintViolationException e) {
        String message = e.getConstraintViolations().stream()
                .map(violation -> String.format("%s: %s", violation.getPropertyPath(), violation.getMessage()))
                .collect(Collectors.joining("; "));
        return RestResponse.failure(400, message);
    }
}
