package com.xq.knowledge.domain.vo;

import java.time.LocalDateTime;

public record OssVo(
        Long ossId,
        String fileName,
        String originalName,
        String fileSuffix,
        String url,
        Long fileSize,
        String service,
        String createBy,
        LocalDateTime createTime
) {
}
