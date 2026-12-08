package com.xq.knowledge.domain.vo;

import java.time.LocalDateTime;

/** 操作日志视图 */
public record OperLogVo(
        Long operId,
        String title,
        String operPerms,
        Integer businessType,
        String method,
        String requestMethod,
        String operUrl,
        String operIp,
        String operName,
        String operParam,
        String jsonResult,
        Integer status,
        String errorMsg,
        LocalDateTime operTime,
        Long costTime
) {
}
