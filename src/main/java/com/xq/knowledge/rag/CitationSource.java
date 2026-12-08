package com.xq.knowledge.rag;

/** 回答引用的一条知识库来源 */
public record CitationSource(
        String title,
        String snippet
) {
}
