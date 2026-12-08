package com.xq.knowledge.controller;

import com.xq.knowledge.aiservice.StreamAssistant;
import com.xq.knowledge.common.ApiResponse;
import com.xq.knowledge.domain.bo.ChatBo;
import com.xq.knowledge.domain.vo.ChatTurnVo;
import com.xq.knowledge.utils.ChatMemoryKeys;
import com.xq.knowledge.utils.ClientIp;
import com.xq.knowledge.service.ChatFigureService;
import com.xq.knowledge.service.ChatSessionService;
import com.xq.knowledge.service.GuestRateLimiter;
import com.xq.knowledge.service.console.ConsoleQuestionStats;
import dev.langchain4j.guardrail.InputGuardrailException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.util.List;

/** 游客临时对话接口 */
@RestController
@RequestMapping("/api/chat/guest")
@RequiredArgsConstructor
public class GuestChatController {

    private final StreamAssistant streamAssistant;
    private final ChatSessionService chatSessionService;
    private final ChatFigureService chatFigureService;
    private final GuestRateLimiter guestRateLimiter;
    private final ConsoleQuestionStats questionStats;

    /** 未登录的临时流式对话，不写会话表 */
    @PostMapping(produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> chat(@Valid @RequestBody ChatBo request, HttpServletRequest httpRequest) {
        if (!ChatMemoryKeys.isGuest(request.memoryId())) {
            throw new IllegalArgumentException("临时会话无效");
        }
        guestRateLimiter.checkChat(ClientIp.of(httpRequest));
        questionStats.incrementGuest();
        Flux<String> tokens;
        try {
            tokens = streamAssistant.chat(request.memoryId(), request.message());
        } catch (InputGuardrailException e) {
            tokens = Flux.just("我无法回答");
        }
        return chatFigureService.attach(request.memoryId(), tokens);
    }

    /** 读取这个浏览器临时会话里的对话 */
    @GetMapping("/{memoryId}/messages")
    public ApiResponse<List<ChatTurnVo>> messages(@PathVariable String memoryId) {
        return ApiResponse.ok(chatSessionService.guestMessages(memoryId));
    }
}
