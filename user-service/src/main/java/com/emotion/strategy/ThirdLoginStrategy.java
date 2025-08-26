package com.emotion.strategy;

import com.emotion.strategy.ref.ThirdLoginUserInfo;

public interface ThirdLoginStrategy {

    // 处理第三方登录，返回openid、昵称、头像等信息
    ThirdLoginUserInfo handleLogin(String code);

    // 判断当前策略是否支持指定平台
    boolean support(String platform);
}
