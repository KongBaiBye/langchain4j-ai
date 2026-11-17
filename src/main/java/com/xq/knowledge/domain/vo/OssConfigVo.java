package com.xq.knowledge.domain.vo;

public record OssConfigVo(
        Long ossConfigId,
        String configKey,
        String accessKey,
        String secretKey,
        String bucketName,
        String endpoint,
        String https
) {
}
