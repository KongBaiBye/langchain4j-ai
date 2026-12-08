package com.xq.knowledge.config;

import org.springframework.context.annotation.Configuration;

/**
 * RAG 相关参数键。检索改由模型按需调用 {@code KnowledgeSearchTools}，不再每次提问自动注入。
 */
@Configuration
public class RagConfig {

    /** 向量检索最多返回条数 */
    public static final String KEY_MAX_RESULTS = "rag.max-results";
    /** 最低相似度阈值 */
    public static final String KEY_MIN_SCORE = "rag.min-score";
    /** 文档切段最大字符数 */
    public static final String KEY_CHUNK_SIZE = "rag.chunk-size";
    /** 相邻切段重叠字符数 */
    public static final String KEY_CHUNK_OVERLAP = "rag.chunk-overlap";
}
