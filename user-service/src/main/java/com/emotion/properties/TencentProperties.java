package com.emotion.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@ConfigurationProperties(prefix = "tencent")
@EnableConfigurationProperties
@Data
@Configuration
public class TencentProperties {
    private String appId;
    private String appSecret;
}
