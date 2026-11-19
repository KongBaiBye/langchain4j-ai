package com.xq.knowledge.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/** 用户保存入参 */
public record UserSaveBo(
        /**
         * 登录账号
         */
        @NotBlank(message = "请填写账号")
        @Size(max = 30, message = "账号不能超过 30 个字符")
        String userName,
        /**
         * 显示名称
         */
        @NotBlank(message = "请填写昵称")
        @Size(max = 30, message = "昵称不能超过 30 个字符")
        String nickName,
        /**
         * 密码，修改时留空表示不改
         */
        @Size(max = 50, message = "密码不能超过 50 个字符")
        String password,
        /**
         * 状态：0 正常，1 停用
         */
        @NotBlank(message = "请选择状态")
        String status,
        /**
         * 备注
         */
        @Size(max = 500, message = "备注不能超过 500 个字符")
        String remark,
        /**
         * 角色主键
         */
        List<Long> roleIds
) {
}
