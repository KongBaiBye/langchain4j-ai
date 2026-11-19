package com.xq.knowledge.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
     * 登录密码的哈希。创建用户和修改密码时编码，登录时用 matches 比对。
     * 数据库里存的是哈希，不是明文。
     */
@Configuration
public class PasswordConfig {

    /**
     * BCrypt，使用库默认强度。同一明文每次编码的结果不同，比对时仍能通过。
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
