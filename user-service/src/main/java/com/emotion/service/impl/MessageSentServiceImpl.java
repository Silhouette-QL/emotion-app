package com.emotion.service.impl;

import cn.hutool.core.util.RandomUtil;
import com.emotion.constants.RedisConstant;
import com.emotion.exception.RestException;
import com.emotion.service.MessageSentService;
import com.emotion.service.TencentSmsService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class MessageSentServiceImpl implements MessageSentService {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private TencentSmsService tencentSmsService;

    @Override
    public void sentCodeByPhone(String phone) {
        // 1. 防重复发送（1分钟内最多1次）
        String repeatKey = RedisConstant.REPEAT_SENT + phone;
        Boolean locked = stringRedisTemplate.opsForValue().setIfAbsent(repeatKey, "1", 1, TimeUnit.MINUTES);
        if (!Boolean.TRUE.equals(locked)) {
            throw new RestException("验证码发送过于频繁，请稍后再试");
        }

        // 2. 生成验证码
        String code = RandomUtil.randomNumbers(6);
        String codeKey = RedisConstant.PHONE_SENT + phone;
        stringRedisTemplate.opsForValue().set(codeKey, code, 5, TimeUnit.MINUTES);
        log.info("【验证码】手机号: {}, 验证码: {}", phone, code);

        // 基于腾讯云发送手机验证码
        // tencentSmsService.sendCode(phone, code);
    }
}
