package com.xq.knowledge.auth;

public final class AuthContext {

    private static final ThreadLocal<LoginUser> CURRENT = new ThreadLocal<>();

    private AuthContext() {
    }

    public static void set(LoginUser user) {
        CURRENT.set(user);
    }

    public static LoginUser get() {
        return CURRENT.get();
    }

    public static void clear() {
        CURRENT.remove();
    }

    public static boolean has(String permission) {
        LoginUser user = CURRENT.get();
        if (user == null || user.permissions() == null) {
            return false;
        }
        return user.permissions().contains("*:*:*") || user.permissions().contains(permission);
    }
}
