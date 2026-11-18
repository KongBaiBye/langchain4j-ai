package com.xq.knowledge.domain.vo;

/** 控制台文档切片量对比项。 */
public record ConsoleDocumentVo(
        String originalName,
        String fileSuffix,
        long fileSize,
        long chunkCount
) {
}
