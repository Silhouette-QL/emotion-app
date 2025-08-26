package com.emotion.utils;

import eu.bitwalker.useragentutils.Browser;
import eu.bitwalker.useragentutils.OperatingSystem;
import eu.bitwalker.useragentutils.UserAgent;

import jakarta.servlet.http.HttpServletRequest;

public class RequestUtil {
    // 获取客户端 IP
    public static String getClientIp(HttpServletRequest request) {
        String[] headerKeys = {
                "X-Forwarded-For", "Proxy-Client-IP", "WL-Proxy-Client-IP",
                "HTTP_CLIENT_IP", "HTTP_X_FORWARDED_FOR"
        };

        for (String key : headerKeys) {
            String ip = request.getHeader(key);
            if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
                return ip.split(",")[0];
            }
        }

        return request.getRemoteAddr();
    }

    // 获取操作系统 + 浏览器信息
    public static String getUserAgentInfo(HttpServletRequest request) {
        String ua = request.getHeader("User-Agent");
        if (ua == null) {
            return "未知设备";
        }

        UserAgent userAgent = UserAgent.parseUserAgentString(ua);
        OperatingSystem os = userAgent.getOperatingSystem();
        Browser browser = userAgent.getBrowser();

        return os.getName() + " / " + browser.getName();
    }
}
