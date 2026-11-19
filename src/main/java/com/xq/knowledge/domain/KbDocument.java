package com.xq.knowledge.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** 知识库文档 */
@Getter
@Setter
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
}
