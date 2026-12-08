package com.xq.knowledge.controller;

import com.xq.knowledge.auth.RequiresPerm;
import com.xq.knowledge.common.ApiResponse;
import com.xq.knowledge.common.PageResult;
import com.xq.knowledge.domain.vo.OperLogVo;
import com.xq.knowledge.service.OperLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 操作日志接口 */
@RestController
@RequestMapping("/api/system/oper-logs")
@RequiredArgsConstructor
public class SysOperLogController {

    private final OperLogService operLogService;

    @GetMapping
    @RequiresPerm("monitor:oper:list")
    public ApiResponse<PageResult<OperLogVo>> list(
            @RequestParam(required = false) Long page,
            @RequestParam(required = false) Long size,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String operName,
            @RequestParam(required = false) Integer businessType,
            @RequestParam(required = false) Integer status
    ) {
        return ApiResponse.ok(operLogService.list(page, size, title, operName, businessType, status));
    }
}
