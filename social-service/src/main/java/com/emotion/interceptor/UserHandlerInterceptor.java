package com.emotion.interceptor;

import cn.hutool.core.util.StrUtil;
import com.emotion.context.UserContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.http.HttpStatus;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;

@Configuration
public class UserHandlerInterceptor implements HandlerInterceptor {

    private static final String USER_ID_HEADER = "X-USER-ID";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String userIdStr = request.getHeader(USER_ID_HEADER);
        if (StrUtil.isEmpty(userIdStr)) {
            response.setStatus(HttpStatus.SC_UNAUTHORIZED);
            response.getWriter().write("Miss X-USER-ID header");
            return false;
        }

        try {
            Long userId = Long.valueOf(userIdStr);
            UserContext.setUserId(userId);
            return true;
        } catch (NumberFormatException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write("Invalid X-USER-ID header format");
            return false;
        }

    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        UserContext.removeUserId();
    }

}
