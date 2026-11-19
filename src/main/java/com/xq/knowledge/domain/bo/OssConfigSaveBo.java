package com.xq.knowledge.domain.bo;

import jakarta.validation.constraints.NotBlank;

/** 对象存储配置保存入参 */
public record OssConfigSaveBo(
        /**
         * 访问站点
         */
        @NotBlank(message = "请填写访问站点")
        String endpoint,
        /**
         * 访问密钥
         */
        @NotBlank(message = "请填写 AccessKey")
        String accessKey,
        /**
         * 私有密钥
         */
        @NotBlank(message = "请填写 SecretKey")
        String secretKey,
        /**
         * 桶名称
         */
        @NotBlank(message = "请填写桶名称")
        String bucketName,
        /**
         * 是否 HTTPS：Y 是，N 否
         */
        @NotBlank(message = "请选择是否 HTTPS")
        String https
) {
}
