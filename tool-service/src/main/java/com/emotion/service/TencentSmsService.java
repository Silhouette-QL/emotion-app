package com.emotion.service;

import com.emotion.exception.RestException;
import com.emotion.properties.TencentSmsProperties;
import com.tencentcloudapi.common.Credential;
import com.tencentcloudapi.common.exception.TencentCloudSDKException;
import com.tencentcloudapi.common.profile.ClientProfile;
import com.tencentcloudapi.sms.v20210111.SmsClient;
import com.tencentcloudapi.sms.v20210111.models.SendSmsRequest;
import com.tencentcloudapi.sms.v20210111.models.SendSmsResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class TencentSmsService {
    private final TencentSmsProperties properties;

    public void sendCode(String phoneNumber, String code) {
        try {
            Credential credential = new Credential(properties.getSecretId(), properties.getSecretKey());
            ClientProfile clientProfile = new ClientProfile();
            SmsClient client = new SmsClient(credential, properties.getRegion(), clientProfile);

            SendSmsRequest req = new SendSmsRequest();
            req.setSmsSdkAppId(properties.getSmsSdkAppId());
            req.setSignName(properties.getSignName());
            req.setTemplateId(properties.getTemplateId());

            // 腾讯云要求手机号格式为 +86xxxxxxxxxxx
            req.setPhoneNumberSet(new String[]{"+86" + phoneNumber});
            req.setTemplateParamSet(new String[]{code});

            SendSmsResponse response = client.SendSms(req);
            log.info("发送短信成功：{}", SendSmsResponse.toJsonString(response));
        } catch (TencentCloudSDKException e) {
            log.error("发送短信失败", e);
            throw new RestException("发送验证码失败，请稍后重试");
        }
    }
}
