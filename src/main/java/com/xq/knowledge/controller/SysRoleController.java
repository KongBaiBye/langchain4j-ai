package com.xq.knowledge.controller;

import com.xq.knowledge.auth.RequiresPerm;
import com.xq.knowledge.common.ApiResponse;
import com.xq.knowledge.common.PageResult;
import com.xq.knowledge.domain.bo.RoleSaveBo;
import com.xq.knowledge.domain.vo.RoleVo;
import com.xq.knowledge.service.RoleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 系统角色管理接口 */
@RestController
@RequestMapping("/api/system/roles")
@RequiredArgsConstructor
public class SysRoleController {

    private final RoleService roleService;

    /** 角色列表 */
    @GetMapping
    @RequiresPerm("system:role:list")
    public ApiResponse<PageResult<RoleVo>> list(
            @RequestParam(required = false) Long page,
            @RequestParam(required = false) Long size
    ) {
        return ApiResponse.ok(roleService.list(page, size));
    }

    /** 新增角色 */
    @PostMapping
    @RequiresPerm("system:role:add")
    public ApiResponse<Void> create(@Valid @RequestBody RoleSaveBo request) {
        roleService.create(request);
        return ApiResponse.ok(null);
    }

    /** 修改角色 */
    @PutMapping("/{roleId}")
    @RequiresPerm("system:role:edit")
    public ApiResponse<Void> update(@PathVariable Long roleId, @Valid @RequestBody RoleSaveBo request) {
        roleService.update(roleId, request);
        return ApiResponse.ok(null);
    }

    /** 删除角色 */
    @DeleteMapping("/{roleId}")
    @RequiresPerm("system:role:remove")
    public ApiResponse<Void> delete(@PathVariable Long roleId) {
        roleService.delete(roleId);
        return ApiResponse.ok(null);
    }
}
