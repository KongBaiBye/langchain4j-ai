package com.xq.knowledge.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 修改密码入参 */
public record PasswordBo(
        /**
         * 新密码
         */
        @NotBlank(message = "请填写密码")
        @Size(min = 6, max = 50, message = "密码长度为 6 到 50 个字符")
        String password
) {
}
