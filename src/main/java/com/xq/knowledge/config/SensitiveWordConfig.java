package com.xq.knowledge.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/** 输入敏感词与输出敏感词各一份 AC 匹配器。 */
@Configuration
public class SensitiveWordConfig {

    /** 输入护栏：字典 sensitive_word */
    @Bean
    @Primary
    public SensitiveWordMatcher sensitiveWordMatcher() {
        return new SensitiveWordMatcher();
    }

    /** 输出敏感词护栏：字典 output_sensitive_word */
    @Bean
    public SensitiveWordMatcher outputSensitiveWordMatcher() {
        return new SensitiveWordMatcher();
    }
}
