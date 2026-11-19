package com.xq.knowledge.config;

import com.xq.knowledge.service.ChatTokenUsageService;
import dev.langchain4j.model.chat.listener.ChatModelListener;
import dev.langchain4j.model.chat.listener.ChatModelResponseContext;
import dev.langchain4j.model.chat.response.ChatResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
     * 模型每次返回后记下真实 token 用量，写入 chat_token_usage。
     * 用量来自响应里的 tokenUsage，包括输入、输出和缓存命中，不是按字数估算。
     * OpenAI 的自动配置会把容器里的 ChatModelListener 挂到对话模型和流式模型上。
     */
@Component
@RequiredArgsConstructor
public class ChatTokenUsageListener implements ChatModelListener {

    private final ChatTokenUsageService chatTokenUsageService;

    /**
     * 一次模型调用结束就记一条。响应为空，或输入、输出、合计都是 0 时，服务里会直接跳过。
     */
    @Override
    public void onResponse(ChatModelResponseContext context) {
        ChatResponse response = context.chatResponse();
        if (response != null) {
            chatTokenUsageService.record(response.tokenUsage());
        }
    }
}
