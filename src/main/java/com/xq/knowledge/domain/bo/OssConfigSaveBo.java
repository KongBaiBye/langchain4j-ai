package com.xq.knowledge.domain.bo;

import jakarta.validation.constraints.NotBlank;

public record OssConfigSaveBo(
        @NotBlank(message = "请填写访问站点") String endpoint,
        @NotBlank(message = "请填写 AccessKey") String accessKey,
        @NotBlank(message = "请填写 SecretKey") String secretKey,
        @NotBlank(message = "请填写桶名称") String bucketName,
        @NotBlank(message = "请选择是否 HTTPS") String https
) {
}
