package com.xq.knowledge.common;

/** 请求过于频繁 */
public class TooManyRequestsException extends RuntimeException {

    public TooManyRequestsException(String message) {
        super(message);
    }
}
