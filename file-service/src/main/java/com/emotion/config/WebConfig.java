package com.emotion.config;

import com.emotion.interceptor.UserHandlerInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final UserHandlerInterceptor userHandlerInterceptor;


    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(userHandlerInterceptor)
                .addPathPatterns("file/**")
                .excludePathPatterns(
                "/v3/api-docs/**",     // 放行 Knife4j 的接口文档 json
                "/doc.html",           // 放行 Knife4j 页面
                "/swagger-resources/**",
                "/webjars/**",
                "/favicon.ico");
    }
}
