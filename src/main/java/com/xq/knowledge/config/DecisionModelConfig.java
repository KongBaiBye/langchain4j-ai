package com.xq.knowledge.config;

import dev.langchain4j.http.client.spring.restclient.SpringRestClient;
import dev.langchain4j.model.decision.DecisionModel;
import dev.langchain4j.model.ollama.OllamaDecisionModel;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 本地 Ollama 决策模型（如 tev1 / nimble），给幻觉输出护栏做 yes/no。
 * 与主对话 DeepSeek 分离；模型名见 knowledge.decision-model.model-name。
 */
@Configuration
public class DecisionModelConfig {

    @Bean
    public DecisionModel decisionModel(
            @Value("${knowledge.decision-model.base-url}") String baseUrl,
            @Value("${knowledge.decision-model.model-name}") String modelName) {
        return OllamaDecisionModel.builder()
                // classpath 同时有 Spring / JDK 客户端时必须显式指定，否则启动报冲突
                .httpClientBuilder(SpringRestClient.builder())
                .baseUrl(baseUrl)
                .modelName(modelName)
                // 本地 CPU/小显卡首包可能较慢
                .timeout(Duration.ofMinutes(2))
                .logRequests(true)
                .logResponses(true)
                .build();
    }
}
