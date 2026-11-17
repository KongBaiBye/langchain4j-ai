package com.xq.knowledge.controller;

import com.xq.knowledge.auth.AuthHeader;
import com.xq.knowledge.common.ApiResponse;
import com.xq.knowledge.domain.bo.LoginBo;
import com.xq.knowledge.domain.vo.LoginVo;
import com.xq.knowledge.domain.vo.MenuVo;
import com.xq.knowledge.domain.vo.ProfileVo;
import com.xq.knowledge.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /** 登录 */
    @PostMapping("/login")
    public ApiResponse<LoginVo> login(@Valid @RequestBody LoginBo request) {
        return ApiResponse.ok(authService.login(request));
    }

    /** 退出登录 */
    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpServletRequest request) {
        authService.logout(AuthHeader.token(request));
        return ApiResponse.ok(null);
    }

    /** 当前登录用户 */
    @GetMapping("/me")
    public ApiResponse<ProfileVo> me() {
        return ApiResponse.ok(authService.profile());
    }

    /** 当前用户菜单 */
    @GetMapping("/menus")
    public ApiResponse<List<MenuVo>> menus() {
        return ApiResponse.ok(authService.menus());
    }
}
