package com.emotion.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Date;

@Data
public class UpdateInfoDTO {

    private String nickName;

    private String avatarUrl;

    @Schema(description = "0：未知，1：男，2：女")
    private String gender;

    private String birthday;

    private String email;

    // private String password; 密码应该另写一个接口，需要验证手机号才能修改
}
