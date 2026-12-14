package com.xq.knowledge.domain.vo;

/**
 * 模型使用日志列表项。
 * firstTokenMs：首字（TTFT）；durationMs：整次调用总耗时；tokensPerSecond：按输出 token / 总耗时估算。
 */
public record ModelUsageLogVo(
        String usageId,
        String createTime,
        String modelName,
        boolean stream,
        Integer inputTokens,
        Integer outputTokens,
        Long firstTokenMs,
        Long durationMs,
        Double tokensPerSecond
) {
}
