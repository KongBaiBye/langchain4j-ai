package com.xq.knowledge.auth;

/** 当前请求登录用户上下文 */
public final class AuthContext {

    /** 当前线程绑定的登录用户 */
    private static final ThreadLocal<LoginUser> CURRENT = new ThreadLocal<>();

    /** 禁止实例化 */
    private AuthContext() {
    }

    /** 绑定当前请求的登录用户 */
    public static void set(LoginUser user) {
        CURRENT.set(user);
    }

    /** 读取当前请求的登录用户 */
    public static LoginUser get() {
        return CURRENT.get();
    }

    /** 清掉当前请求的登录用户 */
    public static void clear() {
        CURRENT.remove();
    }

    /** 当前用户是否拥有指定权限，管理员拥有全部权限 */
    public static boolean has(String permission) {
        LoginUser user = CURRENT.get();
        if (user == null || user.permissions() == null) {
            return false;
        }
        return user.permissions().contains("*:*:*") || user.permissions().contains(permission);
    }
}
