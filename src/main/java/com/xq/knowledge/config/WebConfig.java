package com.xq.knowledge.config;

import com.xq.knowledge.auth.AuthInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
     * 浏览器访问接口的跨域，以及登录、权限拦截。
     * 拦截器只挂在 /api/** 上，页面和静态资源不经过这里。
     */
@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final AuthInterceptor authInterceptor;

    /**
     * 只放行本机 Vite 开发服务 http://localhost（80 端口）调用 /api/**。
     * 允许 GET、POST、PUT、DELETE 和预检 OPTIONS，请求头不限制。
     */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins("http://localhost")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*");
    }

    /**
     * /api/** 先过登录拦截器。登录接口和未登录临时聊天不拦截。
     * 其余接口要带令牌；方法上有权限注解时，再校验当前用户有没有这个权限。
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns(
                        "/api/auth/login",
                        "/api/chat/guest",
                        "/api/chat/guest/**",
                        "/actuator/health",
                        "/actuator/health/**");
    }
}
