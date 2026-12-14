package com.xq.knowledge.config;

import dev.langchain4j.http.client.spring.restclient.SpringRestClient;
import dev.langchain4j.model.decision.DecisionModel;
import dev.langchain4j.model.ollama.OllamaDecisionModel;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 本地 Ollama DecisionModel，供输出护栏做 yes/no 判定。 */
@Configuration
public class DecisionModelConfig {

    @Bean
    public DecisionModel decisionModel(
            @Value("${knowledge.decision-model.base-url}") String baseUrl,
            @Value("${knowledge.decision-model.model-name}") String modelName) {
        return OllamaDecisionModel.builder()
                .httpClientBuilder(SpringRestClient.builder())
                .baseUrl(baseUrl)
                .modelName(modelName)
                .timeout(Duration.ofMinutes(2))
                .logRequests(true)
                .logResponses(true)
                .build();
    }
}
