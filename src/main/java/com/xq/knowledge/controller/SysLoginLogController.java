package com.xq.knowledge.controller;

import com.xq.knowledge.auth.RequiresPerm;
import com.xq.knowledge.common.ApiResponse;
import com.xq.knowledge.common.PageResult;
import com.xq.knowledge.domain.vo.LoginLogVo;
import com.xq.knowledge.service.LoginLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 登录日志接口 */
@RestController
@RequestMapping("/api/system/login-logs")
@RequiredArgsConstructor
public class SysLoginLogController {

    private final LoginLogService loginLogService;

    @GetMapping
    @RequiresPerm("monitor:login:list")
    public ApiResponse<PageResult<LoginLogVo>> list(
            @RequestParam(required = false) Long page,
            @RequestParam(required = false) Long size,
            @RequestParam(required = false) String userName,
            @RequestParam(required = false) String nickName,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String deviceType
    ) {
        return ApiResponse.ok(loginLogService.list(page, size, userName, nickName, status, deviceType));
    }
}
