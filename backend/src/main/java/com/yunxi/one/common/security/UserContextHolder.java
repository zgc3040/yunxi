package com.yunxi.one.common.security;

import java.util.Optional;

public final class UserContextHolder {

    private static final ThreadLocal<CurrentUser> HOLDER = new ThreadLocal<>();

    private UserContextHolder() {
    }

    public static void set(CurrentUser user) {
        HOLDER.set(user);
    }

    public static Optional<CurrentUser> get() {
        return Optional.ofNullable(HOLDER.get());
    }

    public static CurrentUser requireUser() {
        return get().orElseThrow(() -> new IllegalStateException("Current user is not available"));
    }

    public static void clear() {
        HOLDER.remove();
    }
}
