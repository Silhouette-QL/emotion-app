package com.emotion.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

@Data
public class LoginByThirdVO implements Serializable {

    @Serial
    private static final long serialVersionUID = -723660552289730495L;

    private String token;

    private String statusCode;

    private String openid;

    private String nickname;

    private String avatar;
}
