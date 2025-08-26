package com.emotion.strategy.ref;

import lombok.Data;

@Data
public class ThirdLoginUserInfo {
    private String openid;

    private String nickname;

    private String avatar;

    private String platform; // WeChat or DouYin
}
