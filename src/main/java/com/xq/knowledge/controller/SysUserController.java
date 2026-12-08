package com.xq.knowledge.controller;

import com.xq.knowledge.auth.RequiresPerm;
import com.xq.knowledge.common.ApiResponse;
import com.xq.knowledge.common.PageResult;
import com.xq.knowledge.domain.bo.PasswordBo;
import com.xq.knowledge.domain.bo.UserSaveBo;
import com.xq.knowledge.domain.vo.RoleOptionVo;
import com.xq.knowledge.domain.vo.UserVo;
import com.xq.knowledge.service.UserService;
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

import java.util.List;

/** 系统用户管理接口 */
@RestController
@RequestMapping("/api/system/users")
@RequiredArgsConstructor
public class SysUserController {

    private final UserService userService;

    /** 用户列表 */
    @GetMapping
    @RequiresPerm("system:user:list")
    public ApiResponse<PageResult<UserVo>> list(
            @RequestParam(required = false) Long page,
            @RequestParam(required = false) Long size
    ) {
        return ApiResponse.ok(userService.list(page, size));
    }

    /** 可分配角色 */
    @GetMapping("/role-options")
    @RequiresPerm("system:user:list")
    public ApiResponse<List<RoleOptionVo>> roleOptions() {
        return ApiResponse.ok(userService.roleOptions());
    }

    /** 新增用户 */
    @PostMapping
    @RequiresPerm("system:user:add")
    public ApiResponse<Void> create(@Valid @RequestBody UserSaveBo request) {
        userService.create(request);
        return ApiResponse.ok(null);
    }

    /** 修改用户 */
    @PutMapping("/{userId}")
    @RequiresPerm("system:user:edit")
    public ApiResponse<Void> update(@PathVariable Long userId, @Valid @RequestBody UserSaveBo request) {
        userService.update(userId, request);
        return ApiResponse.ok(null);
    }

    /** 重置密码 */
    @PutMapping("/{userId}/password")
    @RequiresPerm("system:user:resetPwd")
    public ApiResponse<Void> resetPassword(@PathVariable Long userId, @Valid @RequestBody PasswordBo request) {
        userService.resetPassword(userId, request.password());
        return ApiResponse.ok(null);
    }

    /** 删除用户 */
    @DeleteMapping("/{userId}")
    @RequiresPerm("system:user:remove")
    public ApiResponse<Void> delete(@PathVariable Long userId) {
        userService.delete(userId);
        return ApiResponse.ok(null);
    }

    /** 强制下线 */
    @PostMapping("/{userId}/kick")
    @RequiresPerm("system:user:kick")
    public ApiResponse<Void> kick(@PathVariable Long userId) {
        userService.kick(userId);
        return ApiResponse.ok(null);
    }
}
