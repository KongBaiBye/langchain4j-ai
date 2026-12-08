package com.xq.knowledge.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** 登录日志 */
@Getter
@Setter
@TableName("sys_logininfor")
public class SysLogininfor {

    @TableId(type = IdType.ASSIGN_ID)
    private Long infoId;
    private String userName;
    private String nickName;
    private String ipaddr;
    private String deviceType;
    /** 状态：0 成功，1 失败 */
    private String status;
    private String msg;
    private LocalDateTime loginTime;
}
