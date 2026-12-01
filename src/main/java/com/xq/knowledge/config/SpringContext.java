package com.xq.knowledge.config;

import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;

/** 给 LangChain4j SPI 取 Spring Bean 用。 */
@Component
public class SpringContext implements ApplicationContextAware {

    private static ApplicationContext context;

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) {
        context = applicationContext;
    }

    static <T> T getBean(Class<T> type) {
        if (context == null) {
            throw new IllegalStateException("Spring 容器尚未就绪");
        }
        return context.getBean(type);
    }
}
