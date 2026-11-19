package com.xq.knowledge.config;

import dev.langchain4j.memory.chat.ChatMemoryProvider;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.service.tool.ToolArgumentsErrorHandler;
import dev.langchain4j.service.tool.ToolExecutionErrorHandler;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
     * StreamAssistant 用到的会话记忆和工具出错处理。
     * 装配方式是显式点名，Bean 名字要和 @AiService 上写的一致。
     */
@Configuration
public class AiServiceConfig {

    /**
     * 每个 memoryId 一份记忆，只保留最近 20 条消息，更早的不再送给模型。
     * 消息正文放在 ChatMemoryStore：登录会话写 Redis，闲置半小时后落库；未登录的临时会话到期直接丢掉。
     */
    @Bean
    public ChatMemoryProvider chatMemoryProvider(ChatMemoryStore chatMemoryStore) {
        return memoryId -> MessageWindowChatMemory.builder()
                .id(memoryId)
                .chatMemoryStore(chatMemoryStore)
                .maxMessages(20)
                .build();
    }

    /**
     * 模型传给工具的参数解析失败时，把异常信息当作工具结果交回模型。
     * 模型看到具体错误后可以改参数再调，这次对话不会因此中断。
     */
    @Bean
    public ToolArgumentsErrorHandler toolArgumentsErrorHandler() {
        return ToolArgumentsErrorHandler.sendExceptionMessageToLlm();
    }

    /**
     * 工具方法自己抛错时的处理。
     * 异常若标明可以给模型看，就把信息交回模型继续对话；其余异常直接失败，避免把内部细节送进下一轮。
     */
    @Bean
    public ToolExecutionErrorHandler toolExecutionErrorHandler() {
        return ToolExecutionErrorHandler.failInvocationUnlessVisibleToLlm();
    }
}
