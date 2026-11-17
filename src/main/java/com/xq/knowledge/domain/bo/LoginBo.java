package com.xq.knowledge.domain.bo;

import jakarta.validation.constraints.NotBlank;

public record LoginBo(
        @NotBlank(message = "请填写账号") String userName,
        @NotBlank(message = "请填写密码") String password
) {
}
