package com.xq.knowledge.controller;

import com.xq.knowledge.auth.RequiresPerm;
import com.xq.knowledge.common.ApiResponse;
import com.xq.knowledge.common.PageResult;
import com.xq.knowledge.domain.vo.OperLogVo;
import com.xq.knowledge.service.OperLogService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

/** 操作日志接口 */
@RestController
@RequestMapping("/api/system/oper-logs")
@RequiredArgsConstructor
public class SysOperLogController {

    private final OperLogService operLogService;

    /** 分页查询操作日志 */
    @GetMapping
    @RequiresPerm("monitor:oper:list")
    public ApiResponse<PageResult<OperLogVo>> list(
            @RequestParam(required = false) Long page,
            @RequestParam(required = false) Long size,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String operName,
            @RequestParam(required = false) Integer businessType,
            @RequestParam(required = false) Integer status) {
        return ApiResponse.ok(operLogService.list(page, size, title, operName, businessType, status));
    }

    /** 清空操作日志；beforeDays 为空清全部，否则清 N 天前 */
    @DeleteMapping
    @RequiresPerm("monitor:oper:remove")
    public ApiResponse<Void> clear(@RequestParam(required = false) Integer beforeDays) {
        operLogService.clear(beforeDays);
        return ApiResponse.ok(null);
    }

    /** 导出操作日志 CSV */
    @GetMapping("/export")
    @RequiresPerm("monitor:oper:export")
    public void export(HttpServletResponse response) throws Exception {
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=oper-logs.csv");
        operLogService.export(response.getWriter());
    }
}
