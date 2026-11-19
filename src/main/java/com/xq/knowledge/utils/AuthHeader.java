package com.xq.knowledge.utils;

import jakarta.servlet.http.HttpServletRequest;

/** 认证请求头工具 */
public final class AuthHeader {

    /** 禁止实例化 */
    private AuthHeader() {
    }

    /** 从 Authorization 头取出 Bearer 令牌 */
    public static String token(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            return null;
        }
        String token = header.substring(7).trim();
        return token.isEmpty() ? null : token;
    }
}
