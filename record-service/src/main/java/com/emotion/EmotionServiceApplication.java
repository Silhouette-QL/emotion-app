package com.emotion;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = "com.emotion")
@EnableScheduling
@EnableFeignClients(basePackages = {"com.emotion.client"})
@EnableAspectJAutoProxy
public class EmotionServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(EmotionServiceApplication.class, args);
    }
}
