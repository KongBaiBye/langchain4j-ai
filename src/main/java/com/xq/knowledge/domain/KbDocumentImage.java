package com.xq.knowledge.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** 知识库文档嵌入图 */
@Getter
@Setter
@TableName("kb_document_image")
public class KbDocumentImage {

    /** 嵌入图主键 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long imageId;
    /** 所属知识库文档 */
    private Long docId;
    /** 对象存储文件主键 */
    private Long ossId;
    /** 抽取序号，从 1 开始 */
    private Integer imageIndex;
    /** 原始文件名 */
    private String originalName;
    /** 创建时间 */
    private LocalDateTime createTime;
}
