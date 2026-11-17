package com.xq.knowledge.controller;

import com.xq.knowledge.auth.AuthContext;
import com.xq.knowledge.common.ApiResponse;
import com.xq.knowledge.domain.vo.ChatSessionVo;
import com.xq.knowledge.domain.vo.ChatTurnVo;
import com.xq.knowledge.service.ChatSessionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/chat/sessions")
public class ChatSessionController {

    private final ChatSessionService chatSessionService;

    public ChatSessionController(ChatSessionService chatSessionService) {
        this.chatSessionService = chatSessionService;
    }

    /** 新建会话 */
    @PostMapping
    public ApiResponse<ChatSessionVo> create() {
        return ApiResponse.ok(chatSessionService.create(AuthContext.get().userId()));
    }

    /** 会话列表 */
    @GetMapping
    public ApiResponse<List<ChatSessionVo>> list() {
        return ApiResponse.ok(chatSessionService.list(AuthContext.get().userId()));
    }

    /** 会话消息 */
    @GetMapping("/{memoryId}/messages")
    public ApiResponse<List<ChatTurnVo>> messages(@PathVariable String memoryId) {
        return ApiResponse.ok(chatSessionService.messages(AuthContext.get().userId(), memoryId));
    }
}
