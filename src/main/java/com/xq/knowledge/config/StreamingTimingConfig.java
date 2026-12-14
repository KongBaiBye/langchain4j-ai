package com.xq.knowledge.config;

import dev.langchain4j.model.chat.StreamingChatModel;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 注册带首字计时的流式模型 Bean。
 * StreamAssistant 显式点名 timingStreamingChatModel，不要直接用 openAiStreamingChatModel。
 */
@Configuration
public class StreamingTimingConfig {

    /** 包装官方自动配置的 openAiStreamingChatModel */
    @Bean
    public StreamingChatModel timingStreamingChatModel(
            @Qualifier("openAiStreamingChatModel") StreamingChatModel openAiStreamingChatModel,
            StreamFirstTokenTracker streamFirstTokenTracker) {
        return new FirstTokenTrackingStreamingChatModel(openAiStreamingChatModel, streamFirstTokenTracker);
    }
}
