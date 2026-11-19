package com.xq.knowledge.domain.bo;

import jakarta.validation.constraints.NotBlank;

/** 登录入参 */
public record LoginBo(
        /**
         * 登录账号
         */
        @NotBlank(message = "请填写账号")
        String userName,
        /**
         * 登录密码
         */
        @NotBlank(message = "请填写密码")
        String password
) {
}
