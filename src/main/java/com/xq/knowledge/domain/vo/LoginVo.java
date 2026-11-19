package com.xq.knowledge.domain.vo;

/** 登录结果视图 */
public record LoginVo(
        /**
         * 登录令牌
         */
        String token,
        /**
         * 登录账号
         */
        String userName,
        /**
         * 显示名称
         */
        String nickName
) {
}
