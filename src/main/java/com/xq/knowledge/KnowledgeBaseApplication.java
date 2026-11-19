package com.xq.knowledge;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** 知识库应用启动入口 */
@MapperScan("com.xq.knowledge.mapper")
@SpringBootApplication
public class KnowledgeBaseApplication {

    /** 启动应用 */
    public static void main(String[] args) {
        SpringApplication.run(KnowledgeBaseApplication.class, args);
    }
}
