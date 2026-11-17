package com.xq.knowledge.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record UserSaveBo(
        @NotBlank(message = "请填写账号") @Size(max = 30, message = "账号不能超过 30 个字符") String userName,
        @NotBlank(message = "请填写昵称") @Size(max = 30, message = "昵称不能超过 30 个字符") String nickName,
        @Size(max = 50, message = "密码不能超过 50 个字符") String password,
        @NotBlank(message = "请选择状态") String status,
        @Size(max = 500, message = "备注不能超过 500 个字符") String remark,
        List<Long> roleIds
) {
}
