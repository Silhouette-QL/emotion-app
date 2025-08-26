package com.emotion.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

public class LoginDTO {

    @Data
    @Schema(description = "手机验证码登录")
    public static class LoginByCodeDTO {
        @NotBlank(message = "验证码不能为空")
        @Schema(description = "验证码")
        private String code;

        @NotBlank(message = "手机号不能为空")
        @Schema(description = "用户手机")
        @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
        private String phone;
    }

    @Data
    @Schema(description = "手机验证码登录")
    public static class LoginByPasswordDTO {
        @NotBlank(message = "密码不能为空")
        @Schema(description = "密码")
        private String password;

        @NotBlank(message = "手机不能为空")
        @Schema(description = "用户手机")
        @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
        private String phone;
    }

    @Data
    @Schema(description = "第三方登录参数对象")
    public static class ThirdLoginDTO {
        @NotBlank(message = "授权码不能为空")
        @Schema(description = "授权码")
        private String code;

        @NotBlank(message = "平台标识不能为空")
        @Schema(description = "平台标识，比如 wechat / douyin")
        private String platform;
    }
}
