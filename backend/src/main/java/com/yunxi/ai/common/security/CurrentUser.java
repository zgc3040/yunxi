package com.yunxi.ai.common.security;

public final class CurrentUser {

    private static final ThreadLocal<UserSession> HOLDER = new ThreadLocal<UserSession>();

    private CurrentUser() {
    }

    public static void set(UserSession session) {
        HOLDER.set(session);
    }

    public static UserSession get() {
        return HOLDER.get();
    }

    public static Long getUserId() {
        UserSession session = HOLDER.get();
        return session == null ? null : session.getUserId();
    }

    public static String getToken() {
        UserSession session = HOLDER.get();
        return session == null ? null : session.getToken();
    }

    public static void clear() {
        HOLDER.remove();
    }
}
