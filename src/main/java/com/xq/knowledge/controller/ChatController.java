package com.xq.knowledge.controller;

import com.sun.source.tree.TryTree;
import com.xq.knowledge.aiservice.StreamAssistant;
import com.xq.knowledge.auth.AuthContext;
import com.xq.knowledge.domain.bo.ChatBo;
import com.xq.knowledge.service.ChatFigureService;
import com.xq.knowledge.service.ChatSessionService;
import dev.langchain4j.guardrail.InputGuardrailException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

/** 登录用户对话接口 */
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final StreamAssistant streamAssistant;
    private final ChatSessionService chatSessionService;
    private final ChatFigureService chatFigureService;

    /** 带知识库检索的流式对话 */
    @PostMapping(produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> chat(@Valid @RequestBody ChatBo request) {
        chatSessionService.touch(AuthContext.get().userId(), request.memoryId(), request.message());
        Flux<String> tokens;
        try {
            tokens = streamAssistant.chat(request.memoryId(), request.message());
        } catch (InputGuardrailException e) {
            tokens = Flux.just("我无法回答");
        }
        return chatFigureService.attach(request.memoryId(), tokens);
    }
}
