package com.emotion.aspect;

import com.emotion.context.UserContext;
import com.emotion.exception.RestException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.lang.reflect.Method;
import java.util.concurrent.TimeUnit;

@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class PreventDuplicateSubmitAspect {
    private final StringRedisTemplate stringRedisTemplate;

    @Around("@annotation(preventDuplicateSubmit)")
    public Object around(ProceedingJoinPoint joinPoint, PreventDuplicateSubmit preventDuplicateSubmit) throws Throwable {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();

        // 1 解析key
        String key;
        if (StringUtils.hasText(preventDuplicateSubmit.key())) {
            key = preventDuplicateSubmit.key();
        } else {
            Long userId = UserContext.getUserId();
            key = "dup:" + method.getDeclaringClass().getName()
                    + ":" + method.getName() + ":" + userId;
        }

        long windowMs = preventDuplicateSubmit.windowMs();

        // 2 尝试占坑
        Boolean success = stringRedisTemplate.opsForValue().setIfAbsent(key, "1", windowMs, TimeUnit.MILLISECONDS);
        log.info("Redis占坑结果: key={}, success={}", key, success);
        if (Boolean.FALSE.equals(success)) {
            // 已经存在，则说明是重复提交
            log.warn("用户重复提交，key={}", key);
            throw new RestException(preventDuplicateSubmit.message());
        }

        try {
            // 3. 执行原方法
            return joinPoint.proceed();
        } catch (Throwable e) {
            throw new RestException(e.getMessage());
        }
    }
}
