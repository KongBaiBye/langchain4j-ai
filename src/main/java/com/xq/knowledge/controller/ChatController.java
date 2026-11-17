package com.xq.knowledge.controller;

import com.xq.knowledge.aiservice.StreamAssistant;
import com.xq.knowledge.auth.AuthContext;
import com.xq.knowledge.domain.bo.ChatBo;
import com.xq.knowledge.service.ChatSessionService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final StreamAssistant streamAssistant;
    private final ChatSessionService chatSessionService;

    public ChatController(StreamAssistant streamAssistant, ChatSessionService chatSessionService) {
        this.streamAssistant = streamAssistant;
        this.chatSessionService = chatSessionService;
    }

    /** 带知识库检索的流式对话 */
    @PostMapping(produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> chat(@Valid @RequestBody ChatBo request) {
        chatSessionService.touch(AuthContext.get().userId(), request.memoryId(), request.message());
        return streamAssistant.chat(request.memoryId(), request.message());
    }
}
