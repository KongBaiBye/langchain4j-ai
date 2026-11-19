package com.xq.knowledge.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

/** 切片与嵌入图关联 */
@Getter
@Setter
@TableName("kb_chunk_image")
public class KbChunkImage {

    /** 关联主键 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    /** 切片主键 */
    private Long chunkId;
    /** 嵌入图主键 */
    private Long imageId;
    /** 图序号，对应正文中的图N */
    private Integer imageIndex;
}
