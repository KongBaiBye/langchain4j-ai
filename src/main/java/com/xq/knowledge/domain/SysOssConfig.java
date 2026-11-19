package com.xq.knowledge.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

/** 对象存储配置 */
@Getter
@Setter
@TableName("sys_oss_config")
public class SysOssConfig {

    /** 配置主键 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long ossConfigId;
    /** 配置标识 */
    private String configKey;
    /** 访问密钥 */
    private String accessKey;
    /** 私有密钥 */
    private String secretKey;
    /** 桶名称 */
    private String bucketName;
    /** 访问站点 */
    private String endpoint;
    /** 是否 HTTPS：Y 是，N 否 */
    private String isHttps;
    /** 是否启用：Y 启用，N 停用 */
    private String status;
}
