package com.xq.knowledge.auth;

import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.stp.StpUtil;
import com.xq.knowledge.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/** 登录与权限拦截器（登录态由 Sa-Token 校验） */
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private final AuthService authService;

    /** 校验登录，并按方法上的权限注解拦截 */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        AuthContext.clear();
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        try {
            StpUtil.checkLogin();
        } catch (NotLoginException exception) {
            throw new UnauthorizedException("请先登录");
        }
        AuthContext.set(authService.loadUser(StpUtil.getLoginIdAsLong()));
        if (handler instanceof HandlerMethod method) {
            RequiresPerm permission = method.getMethodAnnotation(RequiresPerm.class);
            if (permission != null && !AuthContext.has(permission.value())) {
                AuthContext.clear();
                throw new ForbiddenException("没有权限");
            }
        }
        return true;
    }

    /** 请求结束后清掉当前用户 */
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception exception) {
        AuthContext.clear();
    }
}
