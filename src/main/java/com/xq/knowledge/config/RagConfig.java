package com.xq.knowledge.config;

import org.springframework.context.annotation.Configuration;

/**
 * RAG 相关参数键。检索改由模型按需调用 {@code KnowledgeSearchTools}，不再每次提问自动注入。
 */
@Configuration
public class RagConfig {

    public static final String KEY_MAX_RESULTS = "rag.max-results";
    public static final String KEY_MIN_SCORE = "rag.min-score";
    public static final String KEY_CHUNK_SIZE = "rag.chunk-size";
    public static final String KEY_CHUNK_OVERLAP = "rag.chunk-overlap";
}
