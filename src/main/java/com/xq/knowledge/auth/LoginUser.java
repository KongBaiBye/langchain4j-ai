package com.xq.knowledge.auth;

import java.util.List;

/** 当前登录用户信息 */
public record LoginUser(
        /**
         * 用户主键
         */
        Long userId,
        /**
         * 登录账号
         */
        String userName,
        /**
         * 显示名称
         */
        String nickName,
        /**
         * 角色标识
         */
        List<String> roles,
        /**
         * 权限标识
         */
        List<String> permissions
) {
}
