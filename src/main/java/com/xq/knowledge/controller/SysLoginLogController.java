package com.xq.knowledge.controller;

import com.xq.knowledge.auth.RequiresPerm;
import com.xq.knowledge.common.ApiResponse;
import com.xq.knowledge.common.PageResult;
import com.xq.knowledge.domain.vo.LoginLogVo;
import com.xq.knowledge.service.LoginLogService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

/** 登录日志接口 */
@RestController
@RequestMapping("/api/system/login-logs")
@RequiredArgsConstructor
public class SysLoginLogController {

    private final LoginLogService loginLogService;

    /** 分页查询登录日志 */
    @GetMapping
    @RequiresPerm("monitor:login:list")
    public ApiResponse<PageResult<LoginLogVo>> list(
            @RequestParam(required = false) Long page,
            @RequestParam(required = false) Long size,
            @RequestParam(required = false) String userName,
            @RequestParam(required = false) String nickName,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String deviceType) {
        return ApiResponse.ok(loginLogService.list(page, size, userName, nickName, status, deviceType));
    }

    /** 清空登录日志；beforeDays 为空清全部，否则清 N 天前 */
    @DeleteMapping
    @RequiresPerm("monitor:login:remove")
    public ApiResponse<Void> clear(@RequestParam(required = false) Integer beforeDays) {
        loginLogService.clear(beforeDays);
        return ApiResponse.ok(null);
    }

    /** 导出登录日志 CSV */
    @GetMapping("/export")
    @RequiresPerm("monitor:login:export")
    public void export(HttpServletResponse response) throws Exception {
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=login-logs.csv");
        loginLogService.export(response.getWriter());
    }
}
