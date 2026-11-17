package com.xq.knowledge.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

@TableName("sys_oss")
public class SysOss {

    /** 文件主键 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long ossId;
    /** 桶中的对象名 */
    private String fileName;
    /** 上传时的原始文件名 */
    private String originalName;
    /** 文件后缀，含点 */
    private String fileSuffix;
    /** 对象访问地址 */
    private String url;
    /** 文件大小，单位字节 */
    private Long fileSize;
    /** 存储服务标识 */
    private String service;
    /** 上传人账号 */
    private String createBy;
    /** 上传时间 */
    private LocalDateTime createTime;

    public Long getOssId() {
        return ossId;
    }

    public void setOssId(Long ossId) {
        this.ossId = ossId;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getOriginalName() {
        return originalName;
    }

    public void setOriginalName(String originalName) {
        this.originalName = originalName;
    }

    public String getFileSuffix() {
        return fileSuffix;
    }

    public void setFileSuffix(String fileSuffix) {
        this.fileSuffix = fileSuffix;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public Long getFileSize() {
        return fileSize;
    }

    public void setFileSize(Long fileSize) {
        this.fileSize = fileSize;
    }

    public String getService() {
        return service;
    }

    public void setService(String service) {
        this.service = service;
    }

    public String getCreateBy() {
        return createBy;
    }

    public void setCreateBy(String createBy) {
        this.createBy = createBy;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }
}
