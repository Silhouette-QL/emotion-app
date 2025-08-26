package com.emotion.gateway.filter;


import com.emotion.utils.JwtUtil;
import jakarta.annotation.Resource;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Duration;

@Component
public class JwtAuthFilter implements GlobalFilter, Ordered {

    private static final String AUTH_HEADER = "Authorization";
    private static final String USER_ID_HEADER = "X-USER-ID";
    private static final String TOKEN_PREFIX = "login:token:";

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();
        HttpMethod method = exchange.getRequest().getMethod();
        if (HttpMethod.OPTIONS.equals(method)) {
            exchange.getResponse().setStatusCode(HttpStatus.OK);
            return exchange.getResponse().setComplete();
        }
        // 如果是登录或注册接口，直接放行
        if (path.contains("/login") || path.contains("/code")) {
            return chain.filter(exchange);
        }

        HttpHeaders headers = exchange.getRequest().getHeaders();
        String token = headers.getFirst(AUTH_HEADER);

        // 使用Bearer 的原因：OAuth 2.0 和 HTTP 标准 定义的行为 —— 它是一个约定俗成的格式，
        // 用于告诉服务器你使用的认证方式是 Bearer Token（令牌认证）。
        if (token == null || !token.startsWith("Bearer ")) {
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }

        token = token.substring(7);
        if (!JwtUtil.isTokenValid(token)) {
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }

        Long userId = JwtUtil.getUserId(token);

        //校验redis中是否存在token
        String redisKey = TOKEN_PREFIX + token;
        String redisUserId = stringRedisTemplate.opsForValue().get(redisKey);
        if (redisUserId == null || !redisUserId.equals(userId.toString())) {
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }
        // 续期
        stringRedisTemplate.expire(redisKey, Duration.ofMinutes(30));

        // 将 userId 透传给下游服务
        ServerWebExchange mutatedExchange = exchange.mutate()
                .request(r -> r.headers(h -> h.set(USER_ID_HEADER, String.valueOf(userId))))
                .build();

        return chain.filter(mutatedExchange);
    }

    @Override
    public int getOrder() {
        return -1; // 最高优先级
    }
}
