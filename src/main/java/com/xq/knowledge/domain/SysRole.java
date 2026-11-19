package com.xq.knowledge.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** 系统角色 */
@Getter
@Setter
@TableName("sys_role")
public class SysRole {

    /** 角色主键 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long roleId;
    /** 角色名称 */
    private String roleName;
    /** 角色标识 */
    private String roleKey;
    /** 显示顺序 */
    private Integer roleSort;
    /** 状态：0 正常，1 停用 */
    private String status;
    /** 备注 */
    private String remark;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 更新时间 */
    private LocalDateTime updateTime;
}
