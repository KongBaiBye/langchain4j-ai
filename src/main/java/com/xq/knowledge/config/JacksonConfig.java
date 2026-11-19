package com.xq.knowledge.config;

import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.databind.ser.std.ToStringSerializer;

/**
     * 接口 JSON 的序列化。
     * 浏览器里的数字只有 53 位有效精度，雪花算法生成的用户、文档等 Long 主键超过这个范围，
     * 前端用数字接收时会被改掉。这里让 Long 和 long 都输出成字符串。
     */
@Configuration
public class JacksonConfig {

    /** 注册 Long 和 long 的序列化器，响应里这两类字段输出成字符串。请求体的反序列化不变 */
    @Bean
    public JsonMapperBuilderCustomizer longAsString() {
        SimpleModule module = new SimpleModule();
        module.addSerializer(Long.class, ToStringSerializer.instance);
        module.addSerializer(Long.TYPE, ToStringSerializer.instance);
        return builder -> builder.addModule(module);
    }
}
