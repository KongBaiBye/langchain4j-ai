package com.xq.knowledge.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** 参数配置 */
@Getter
@Setter
@TableName("sys_config")
public class SysConfig {

    @TableId(type = IdType.ASSIGN_ID)
    private Long configId;
    private String configName;
    private String configKey;
    private String configValue;
    /** 是否系统内置：Y 是，N 否 */
    private String configType;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
