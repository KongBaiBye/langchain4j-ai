package com.xq.knowledge.controller;

import com.xq.knowledge.auth.RequiresPerm;
import com.xq.knowledge.common.ApiResponse;
import com.xq.knowledge.domain.bo.ConfigSaveBo;
import com.xq.knowledge.domain.vo.ConfigVo;
import com.xq.knowledge.service.ConfigService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 参数设置接口 */
@RestController
@RequestMapping("/api/system/configs")
@RequiredArgsConstructor
public class SysConfigController {

    private final ConfigService configService;

    @GetMapping
    @RequiresPerm("system:config:list")
    public ApiResponse<List<ConfigVo>> list() {
        return ApiResponse.ok(configService.list());
    }

    @PostMapping
    @RequiresPerm("system:config:add")
    public ApiResponse<Void> create(@Valid @RequestBody ConfigSaveBo request) {
        configService.create(request);
        return ApiResponse.ok(null);
    }

    @PutMapping("/{configId}")
    @RequiresPerm("system:config:edit")
    public ApiResponse<Void> update(@PathVariable Long configId, @Valid @RequestBody ConfigSaveBo request) {
        configService.update(configId, request);
        return ApiResponse.ok(null);
    }

    @DeleteMapping("/{configId}")
    @RequiresPerm("system:config:remove")
    public ApiResponse<Void> delete(@PathVariable Long configId) {
        configService.delete(configId);
        return ApiResponse.ok(null);
    }
}
