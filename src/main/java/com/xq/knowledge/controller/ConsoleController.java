package com.xq.knowledge.controller;

import com.xq.knowledge.auth.RequiresPerm;
import com.xq.knowledge.common.ApiResponse;
import com.xq.knowledge.domain.vo.ConsoleOverviewVo;
import com.xq.knowledge.service.ConsoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 控制台概览接口 */
@RestController
@RequestMapping("/api/console")
@RequiredArgsConstructor
public class ConsoleController {

    private final ConsoleService consoleService;

    /** 控制台概览（仅管理员） */
    @GetMapping("/overview")
    @RequiresPerm("console:overview")
    public ApiResponse<ConsoleOverviewVo> overview() {
        return ApiResponse.ok(consoleService.overview());
    }
}
