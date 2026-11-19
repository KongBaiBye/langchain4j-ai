package com.xq.knowledge.auth;

/** 未登录异常 */
public class UnauthorizedException extends RuntimeException {

    /** 未登录或登录已失效 */
    public UnauthorizedException(String message) {
        super(message);
    }
}
