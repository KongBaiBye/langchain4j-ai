package com.xq.knowledge.rag;

/** 回答引用的一条知识库来源 */
public record CitationSource(
        /** 文档标题，一般是原始文件名 */
        String title,
        /** 切片摘要，供前端「来源」展示 */
        String snippet) {}
