package com.xq.knowledge.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** 系统用户 */
@Getter
@Setter
@TableName("sys_user")
public class SysUser {

    /** 用户主键 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long userId;
    /** 登录账号 */
    private String userName;
    /** 显示名称 */
    private String nickName;
    /** 密码密文，查询时不返回 */
    @TableField(select = false)
    private String password;
    /** 状态：0 正常，1 停用 */
    private String status;
    /** 备注 */
    private String remark;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 更新时间 */
    private LocalDateTime updateTime;
}
