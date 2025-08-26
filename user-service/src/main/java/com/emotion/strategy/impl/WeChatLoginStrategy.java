package com.emotion.strategy.impl;

import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.emotion.properties.TencentProperties;
import com.emotion.strategy.ThirdLoginStrategy;
import com.emotion.strategy.ref.ThirdLoginUserInfo;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

@Component
public class WeChatLoginStrategy implements ThirdLoginStrategy {

    @Resource
    private TencentProperties tencentProperties;

    @Override
    public ThirdLoginUserInfo handleLogin(String code) {
        ThirdLoginUserInfo thirdLoginUserInfo = new ThirdLoginUserInfo();

        // 根据code 和 AppId 和 appSecret 请求微信端获取access_token和openid
        String url = String.format("https://api.weixin.qq.com/sns/oauth2/access_token?appid=%s&secret=%s&code=%s&grant_type=authorization_code"
                , tencentProperties.getAppId(), tencentProperties.getAppSecret(), code);

        // 获取结果并进行相应的解析
        String rsp = HttpUtil.get(url);
        JSONObject rspJson = JSONUtil.parseObj(rsp);
        String accessToken = rspJson.getStr("access_token");
        String openid = rspJson.getStr("openid");

        // 通过accessToken和openid再次请求微信端拉取用户在微信的个人数据
        String userInfoRsp = String.format(
                "https://api.weixin.qq.com/sns/userinfo?access_token=%s&openid=%s",
                accessToken, openid);
        String userInfoRspJson = HttpUtil.get(userInfoRsp);
        JSONObject userInfoJson = JSONUtil.parseObj(userInfoRspJson);
        String nickname = userInfoJson.getStr("nickname");
        String avatar = userInfoJson.getStr("headimgurl");

        thirdLoginUserInfo.setOpenid(openid);
        thirdLoginUserInfo.setNickname(nickname);
        thirdLoginUserInfo.setAvatar(avatar);
        thirdLoginUserInfo.setPlatform("WeChat");

        return thirdLoginUserInfo;
    }

    @Override
    public boolean support(String platform) {
        return "wechat".equalsIgnoreCase(platform);
    }
}
