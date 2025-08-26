package com.emotion.factory;

import com.emotion.exception.RestException;
import com.emotion.strategy.ThirdLoginStrategy;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ThirdLoginStrategyFactory {

    @Resource
    private List<ThirdLoginStrategy> strategies;

    public ThirdLoginStrategy getStrategy(String platform) {
        return strategies.stream()
                .filter(s -> s.support(platform))
                .findFirst()
                .orElseThrow(() -> new RestException("不支持平台登录：" + platform));
    }
}
