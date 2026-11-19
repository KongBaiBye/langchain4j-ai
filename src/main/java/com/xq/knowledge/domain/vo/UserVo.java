package com.xq.knowledge.domain.vo;

import java.util.List;

/** 用户详情视图 */
public record UserVo(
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
         * 状态：0 正常，1 停用
         */
        String status,
        /**
         * 备注
         */
        String remark,
        /**
         * 角色主键
         */
        List<Long> roleIds,
        /**
         * 角色名称
         */
        List<String> roleNames
) {
}
