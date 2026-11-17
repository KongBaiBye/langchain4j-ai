package com.xq.knowledge.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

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

    public Long getOssConfigId() {
        return ossConfigId;
    }

    public void setOssConfigId(Long ossConfigId) {
        this.ossConfigId = ossConfigId;
    }

    public String getConfigKey() {
        return configKey;
    }

    public void setConfigKey(String configKey) {
        this.configKey = configKey;
    }

    public String getAccessKey() {
        return accessKey;
    }

    public void setAccessKey(String accessKey) {
        this.accessKey = accessKey;
    }

    public String getSecretKey() {
        return secretKey;
    }

    public void setSecretKey(String secretKey) {
        this.secretKey = secretKey;
    }

    public String getBucketName() {
        return bucketName;
    }

    public void setBucketName(String bucketName) {
        this.bucketName = bucketName;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public String getIsHttps() {
        return isHttps;
    }

    public void setIsHttps(String isHttps) {
        this.isHttps = isHttps;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
