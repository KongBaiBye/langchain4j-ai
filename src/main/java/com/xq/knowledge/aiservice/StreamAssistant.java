package com.xq.knowledge.aiservice;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.spring.AiService;
import dev.langchain4j.service.spring.AiServiceWiringMode;
import reactor.core.publisher.Flux;

@AiService(
        wiringMode = AiServiceWiringMode.EXPLICIT,
        streamingChatModel = "openAiStreamingChatModel",
        chatMemoryProvider = "chatMemoryProvider",
        retrievalAugmentor = "retrievalAugmentor"
)
public interface StreamAssistant {

    /** 结合检索资料和会话记忆进行流式回答 */
    @SystemMessage("你是企业知识库助手。请根据给出的资料和已有对话回答。资料没有写到的内容，直接说明不知道。")
    Flux<String> chat(@MemoryId String memoryId, @UserMessage String userMessage);
}
