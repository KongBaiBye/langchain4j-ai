package com.xq.knowledge.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

/** 系统菜单 */
@Getter
@Setter
@TableName("sys_menu")
public class SysMenu {

    /** 菜单主键 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long menuId;
    /** 菜单名称 */
    private String menuName;
    /** 上级菜单，0 表示顶级 */
    private Long parentId;
    /** 显示顺序 */
    private Integer orderNum;
    /** 路由地址 */
    private String path;
    /** 前端组件名 */
    private String component;
    /** 类型：M 目录，C 菜单，F 按钮 */
    private String menuType;
    /** 是否显示：0 显示，1 隐藏 */
    private String visible;
    /** 状态：0 正常，1 停用 */
    private String status;
    /** 权限标识 */
    private String perms;
}
