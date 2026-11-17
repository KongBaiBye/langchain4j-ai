package com.xq.knowledge.controller;

import com.xq.knowledge.aiservice.StreamAssistant;
import com.xq.knowledge.domain.bo.ChatBo;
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

    public ChatController(StreamAssistant streamAssistant) {
        this.streamAssistant = streamAssistant;
    }

    @PostMapping(produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> chat(@Valid @RequestBody ChatBo request) {
        return streamAssistant.chat(request.memoryId(), request.message());
    }
}
