package com.xq.knowledge.domain.bo;

import jakarta.validation.constraints.NotBlank;

/** 参数配置保存入参 */
public record ConfigSaveBo(
        @NotBlank(message = "请填写参数名称")
        String configName,
        @NotBlank(message = "请填写参数键名")
        String configKey,
        @NotBlank(message = "请填写参数键值")
        String configValue,
        String remark
) {
}
