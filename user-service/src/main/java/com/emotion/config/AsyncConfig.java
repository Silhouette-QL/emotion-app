package com.emotion.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

@Configuration
public class AsyncConfig {

    @Bean(name = "asyncExecutor")
    public Executor asyncConfig() {
        return Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());
    }
}
