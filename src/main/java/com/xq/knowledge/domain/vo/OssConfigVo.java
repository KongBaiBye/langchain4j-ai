package com.xq.knowledge.domain.vo;

/** 对象存储配置视图 */
public record OssConfigVo(
        /**
         * 配置主键
         */
        Long ossConfigId,
        /**
         * 配置标识
         */
        String configKey,
        /**
         * 访问密钥
         */
        String accessKey,
        /**
         * 私有密钥
         */
        String secretKey,
        /**
         * 桶名称
         */
        String bucketName,
        /**
         * 访问站点
         */
        String endpoint,
        /**
         * 是否 HTTPS：Y 是，N 否
         */
        String https
) {
}
