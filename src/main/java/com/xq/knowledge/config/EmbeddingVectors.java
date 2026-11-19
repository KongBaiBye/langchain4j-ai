package com.xq.knowledge.config;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.data.embedding.Embedding;

/** 向量和数据库里 JSON 数组的转换 */
public final class EmbeddingVectors {

    /** 用于向量与 JSON 互转的 ObjectMapper */
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /** 工具类不允许实例化 */
    private EmbeddingVectors() {
    }

    /** 把向量编码成可入库的 JSON 数组字符串 */
    public static String encode(Embedding embedding) {
        try {
            return MAPPER.writeValueAsString(embedding.vector());
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("向量无法写入数据库");
        }
    }

    /** 把 RedisJSON 里带引号的正文还原成普通字符串 */
    public static String decodeText(String json) {
        try {
            String text = MAPPER.readValue(json, String.class);
            if (text == null) {
                throw new IllegalStateException("切片正文为空");
            }
            return text;
        } catch (IllegalStateException exception) {
            throw exception;
        } catch (RuntimeException | JsonProcessingException exception) {
            throw new IllegalStateException("Redis 里的切片正文无法读取");
        }
    }

    /** 把库里的 JSON 数组还原成 Embedding */
    public static Embedding decode(String json) {
        try {
            float[] vector = MAPPER.readValue(json, float[].class);
            if (vector == null || vector.length == 0) {
                throw new IllegalStateException("向量为空");
            }
            return Embedding.from(vector);
        } catch (IllegalStateException exception) {
            throw exception;
        } catch (RuntimeException | JsonProcessingException exception) {
            throw new IllegalStateException("数据库里的向量无法读取");
        }
    }

    /** 读取向量维度；无法解析时返回 0 */
    public static int dimension(String json) {
        if (json == null || json.isBlank()) {
            return 0;
        }
        try {
            float[] vector = MAPPER.readValue(json, float[].class);
            return vector == null ? 0 : vector.length;
        } catch (RuntimeException | JsonProcessingException exception) {
            return 0;
        }
    }
}
