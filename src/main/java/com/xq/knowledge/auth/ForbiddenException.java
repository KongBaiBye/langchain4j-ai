package com.xq.knowledge.auth;

/** 无权限异常 */
public class ForbiddenException extends RuntimeException {

    /** 已登录但没有访问权限 */
    public ForbiddenException(String message) {
        super(message);
    }
}
