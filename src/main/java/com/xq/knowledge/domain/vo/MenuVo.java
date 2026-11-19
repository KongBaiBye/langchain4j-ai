package com.xq.knowledge.domain.vo;

import java.util.List;

/** 菜单树视图 */
public record MenuVo(
        /**
         * 菜单主键
         */
        Long menuId,
        /**
         * 菜单名称
         */
        String menuName,
        /**
         * 上级菜单，0 表示顶级
         */
        Long parentId,
        /**
         * 显示顺序
         */
        Integer orderNum,
        /**
         * 路由地址
         */
        String path,
        /**
         * 前端组件名
         */
        String component,
        /**
         * 类型：M 目录，C 菜单，F 按钮
         */
        String menuType,
        /**
         * 是否显示：0 显示，1 隐藏
         */
        String visible,
        /**
         * 状态：0 正常，1 停用
         */
        String status,
        /**
         * 权限标识
         */
        String perms,
        /**
         * 子菜单
         */
        List<MenuVo> children
) {
}
