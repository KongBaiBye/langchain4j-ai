package com.xq.knowledge.rag;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** 调本地 rerank 服务（Jina 风格 /v1/rerank），按「问题 + 片段」相关度重新排序。 */
@Component
public class RerankClient {

    /** 调 rerank 服务的 HTTP 客户端，已设置超时 */
    private final RestClient restClient;
    /** rerank 接口地址，取自 knowledge.rerank.url */
    private final String url;

    /** 连接超时 3 秒、读取超时 30 秒；rerank 在 CPU 上较慢，读取时间放宽 */
    public RerankClient(@Value("${knowledge.rerank.url}") String url) {
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build());
        factory.setReadTimeout(Duration.ofSeconds(30));
        this.restClient = RestClient.builder().requestFactory(factory).build();
        this.url = url;
    }

    /** 重排结果：documents 下标和相关度分数（原始 logit，可为负） */
    public record Ranked(int index, double score) {}

    /**
     * 按相关度从高到低，最多返回 topN 个。
     * 请求体是 Jina 风格的 query / documents / top_n；服务不通或返回格式不对时抛异常，由调用方决定怎么降级。
     */
    public List<Ranked> rank(String query, List<String> documents, int topN) {
        Map<String, Object> response = restClient.post()
                .uri(url)
                .body(Map.of("query", query, "documents", documents, "top_n", topN))
                .retrieve()
                .body(new ParameterizedTypeReference<>() {});
        if (response == null || !(response.get("results") instanceof List<?> results)) {
            throw new IllegalStateException("rerank 返回格式不对");
        }
        // 返回的 results 已按分数从高到低排好，index 对应请求里 documents 的下标
        List<Ranked> ranked = new ArrayList<>();
        for (Object item : results) {
            if (item instanceof Map<?, ?> row
                    && row.get("index") instanceof Number index
                    && row.get("relevance_score") instanceof Number score) {
                ranked.add(new Ranked(index.intValue(), score.doubleValue()));
            }
        }
        return ranked;
    }
}
