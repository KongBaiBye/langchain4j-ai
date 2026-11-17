package com.xq.knowledge.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

@TableName("kb_document")
public class KbDocument {

    /** 知识库文档主键 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long docId;
    /** 对应的对象存储文件 */
    private Long ossId;
    /** 原始文件名 */
    private String originalName;
    /** 文件后缀，含点 */
    private String fileSuffix;
    /** 文件大小，单位字节 */
    private Long fileSize;
    /** 切片数量 */
    private Integer chunkCount;
    /** 上传人账号 */
    private String createBy;
    /** 上传时间 */
    private LocalDateTime createTime;

    public Long getDocId() {
        return docId;
    }

    public void setDocId(Long docId) {
        this.docId = docId;
    }

    public Long getOssId() {
        return ossId;
    }

    public void setOssId(Long ossId) {
        this.ossId = ossId;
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

    public Long getFileSize() {
        return fileSize;
    }

    public void setFileSize(Long fileSize) {
        this.fileSize = fileSize;
    }

    public Integer getChunkCount() {
        return chunkCount;
    }

    public void setChunkCount(Integer chunkCount) {
        this.chunkCount = chunkCount;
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
