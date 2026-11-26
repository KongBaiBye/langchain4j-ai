package com.xq.knowledge.controller;

import com.xq.knowledge.auth.RequiresPerm;
import com.xq.knowledge.common.ApiResponse;
import com.xq.knowledge.common.PageResult;
import com.xq.knowledge.domain.bo.FollowUpStatusBo;
import com.xq.knowledge.domain.vo.ChatFollowUpVo;
import com.xq.knowledge.service.ChatFollowUpService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 人工跟进问答接口 */
@RestController
@RequestMapping("/api/chat/follow-ups")
@RequiredArgsConstructor
public class ChatFollowUpController {

    private final ChatFollowUpService chatFollowUpService;

    /** 待人工解答列表 */
    @GetMapping
    @RequiresPerm("chat:followUp:list")
    public ApiResponse<PageResult<ChatFollowUpVo>> list(
            @RequestParam(required = false) Long page,
            @RequestParam(required = false) Long size
    ) {
        return ApiResponse.ok(chatFollowUpService.list(page, size));
    }

    /** 标记是否已解决 */
    @PutMapping("/{followUpId}/status")
    @RequiresPerm("chat:followUp:list")
    public ApiResponse<Void> updateStatus(@PathVariable Long followUpId, @Valid @RequestBody FollowUpStatusBo request) {
        chatFollowUpService.updateStatus(followUpId, request.status());
        return ApiResponse.ok(null);
    }
}
