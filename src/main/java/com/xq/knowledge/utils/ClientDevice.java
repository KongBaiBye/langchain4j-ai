package com.xq.knowledge.utils;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/** 从 User-Agent 粗分登录设备类型 */
public final class ClientDevice {

    private ClientDevice() {
    }

    /** 当前请求设备：PC / 手机 / 平板 / 未知 */
    public static String current() {
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return "未知";
        }
        return of(attributes.getRequest());
    }

    public static String of(HttpServletRequest request) {
        if (request == null) {
            return "未知";
        }
        String ua = request.getHeader("User-Agent");
        if (ua == null || ua.isBlank()) {
            return "未知";
        }
        String lower = ua.toLowerCase();
        if (lower.contains("ipad") || lower.contains("tablet") || lower.contains("kindle")) {
            return "平板";
        }
        if (lower.contains("mobi")
                || lower.contains("android")
                || lower.contains("iphone")
                || lower.contains("ipod")
                || lower.contains("windows phone")) {
            return "手机";
        }
        return "PC";
    }
}
