package com.xq.knowledge.config;

import com.xq.knowledge.service.ChatTokenUsageService;
import dev.langchain4j.model.chat.listener.ChatModelListener;
import dev.langchain4j.model.chat.listener.ChatModelResponseContext;
import dev.langchain4j.model.chat.response.ChatResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** 监听模型响应，记录本次提问消耗的 token */
@Component
@RequiredArgsConstructor
public class ChatTokenUsageListener implements ChatModelListener {

    private final ChatTokenUsageService chatTokenUsageService;

    /** 一次提问结束后，记下模型返回的 token */
    @Override
    public void onResponse(ChatModelResponseContext context) {
        ChatResponse response = context.chatResponse();
        if (response != null) {
            chatTokenUsageService.record(response.tokenUsage());
        }
    }
}
