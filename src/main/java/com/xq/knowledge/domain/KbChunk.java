package com.xq.knowledge.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** 知识库文档切片 */
@Getter
@Setter
@TableName("kb_chunk")
public class KbChunk {

    /** 切片主键 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long chunkId;
    /** 所属知识库文档 */
    private Long docId;
    /** 切片序号，从 0 开始 */
    private Integer chunkIndex;
    /** 切片正文 */
    private String content;
    /** Redis 向量记录编号 */
    private String embeddingId;
    /** 向量，JSON 数组。列表查询不读取 */
    @TableField(select = false)
    private String embedding;
    /** 创建时间 */
    private LocalDateTime createTime;
}
