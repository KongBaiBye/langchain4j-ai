package com.xq.knowledge.domain.vo;

import java.time.LocalDateTime;

public record KbDocumentVo(
        Long docId,
        String originalName,
        String fileSuffix,
        Long fileSize,
        Integer chunkCount,
        String createBy,
        LocalDateTime createTime
) {
}
