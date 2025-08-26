package com.emotion.context;

public class UserContext {
    public static final ThreadLocal<Long> threadlocal = new ThreadLocal<>();

    public static void setUserId(Long userId) {
        threadlocal.set(userId);
    }

    public static Long getUserId() {
        return threadlocal.get();
    }

    public static void removeUserId() {
        threadlocal.remove();
    }
}
