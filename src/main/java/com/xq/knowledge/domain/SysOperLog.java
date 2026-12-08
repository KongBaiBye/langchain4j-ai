package com.xq.knowledge.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** 操作日志 */
@Getter
@Setter
@TableName("sys_oper_log")
public class SysOperLog {

    @TableId(type = IdType.ASSIGN_ID)
    private Long operId;
    private String title;
    private String operPerms;
    /** 业务类型：0 其它，1 新增，2 修改，3 删除 */
    private Integer businessType;
    private String method;
    private String requestMethod;
    private String operUrl;
    private String operIp;
    private String operName;
    private String operParam;
    private String jsonResult;
    /** 状态：0 正常，1 异常 */
    private Integer status;
    private String errorMsg;
    private LocalDateTime operTime;
    private Long costTime;
}
