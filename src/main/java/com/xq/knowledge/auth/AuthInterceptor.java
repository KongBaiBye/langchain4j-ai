package com.xq.knowledge.auth;

import com.xq.knowledge.service.AuthService;
import com.xq.knowledge.utils.AuthHeader;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/** 登录与权限拦截器 */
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
        Long userId = authService.userIdOf(AuthHeader.token(request));
        if (userId == null) {
            throw new UnauthorizedException("请先登录");
        }
        AuthContext.set(authService.loadUser(userId));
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
