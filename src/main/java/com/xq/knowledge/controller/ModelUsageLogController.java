package com.xq.knowledge.controller;

import com.xq.knowledge.auth.RequiresPerm;
import com.xq.knowledge.common.ApiResponse;
import com.xq.knowledge.common.PageResult;
import com.xq.knowledge.domain.vo.ModelUsageLogVo;
import com.xq.knowledge.service.ChatTokenUsageService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台「模型使用日志」接口。
 * 字段：时间、模型、是否流式、入/出 token、首字耗时、总耗时。
 */
@RestController
@RequestMapping("/api/system/model-usage-logs")
@RequiredArgsConstructor
public class ModelUsageLogController {

    private final ChatTokenUsageService chatTokenUsageService;

    /** 分页列表；可按模型名、是否流式筛选 */
    @GetMapping
    @RequiresPerm("monitor:model:list")
    public ApiResponse<PageResult<ModelUsageLogVo>> list(
            @RequestParam(required = false) Long page,
            @RequestParam(required = false) Long size,
            @RequestParam(required = false) String modelName,
            @RequestParam(required = false) Boolean stream) {
        return ApiResponse.ok(chatTokenUsageService.list(page, size, modelName, stream));
    }
}
