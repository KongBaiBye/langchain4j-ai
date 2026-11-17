package com.xq.knowledge.controller;

import com.xq.knowledge.auth.RequiresPerm;
import com.xq.knowledge.common.ApiResponse;
import com.xq.knowledge.domain.bo.PasswordBo;
import com.xq.knowledge.domain.bo.UserSaveBo;
import com.xq.knowledge.domain.vo.RoleOptionVo;
import com.xq.knowledge.domain.vo.UserVo;
import com.xq.knowledge.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/system/users")
public class SysUserController {

    private final UserService userService;

    public SysUserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @RequiresPerm("system:user:list")
    public ApiResponse<List<UserVo>> list() {
        return ApiResponse.ok(userService.list());
    }

    @GetMapping("/role-options")
    @RequiresPerm("system:user:list")
    public ApiResponse<List<RoleOptionVo>> roleOptions() {
        return ApiResponse.ok(userService.roleOptions());
    }

    @PostMapping
    @RequiresPerm("system:user:add")
    public ApiResponse<Void> create(@Valid @RequestBody UserSaveBo request) {
        userService.create(request);
        return ApiResponse.ok(null);
    }

    @PutMapping("/{userId}")
    @RequiresPerm("system:user:edit")
    public ApiResponse<Void> update(@PathVariable Long userId, @Valid @RequestBody UserSaveBo request) {
        userService.update(userId, request);
        return ApiResponse.ok(null);
    }

    @PutMapping("/{userId}/password")
    @RequiresPerm("system:user:resetPwd")
    public ApiResponse<Void> resetPassword(@PathVariable Long userId, @Valid @RequestBody PasswordBo request) {
        userService.resetPassword(userId, request.password());
        return ApiResponse.ok(null);
    }

    @DeleteMapping("/{userId}")
    @RequiresPerm("system:user:remove")
    public ApiResponse<Void> delete(@PathVariable Long userId) {
        userService.delete(userId);
        return ApiResponse.ok(null);
    }
}
