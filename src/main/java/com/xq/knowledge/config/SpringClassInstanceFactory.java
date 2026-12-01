package com.xq.knowledge.config;

import dev.langchain4j.spi.classloading.ClassInstanceFactory;
import org.springframework.beans.factory.NoSuchBeanDefinitionException;

/** 优先从 Spring 取实例；没有对应 Bean 时再无参 new。 */
public class SpringClassInstanceFactory implements ClassInstanceFactory {

    @Override
    public <T> T getInstanceOfClass(Class<T> clazz) {
        try {
            return SpringContext.getBean(clazz);
        } catch (IllegalStateException | NoSuchBeanDefinitionException ignored) {
            try {
                return clazz.getDeclaredConstructor().newInstance();
            } catch (ReflectiveOperationException e) {
                throw new RuntimeException(e);
            }
        }
    }
}
