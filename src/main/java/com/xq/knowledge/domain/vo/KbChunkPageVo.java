package com.xq.knowledge.domain.vo;

import java.util.List;

/** 知识库切片分页视图 */
public record KbChunkPageVo(
        /**
         * 知识库文档主键
         */
        Long docId,
        /**
         * 原始文件名
         */
        String originalName,
        /**
         * 切片总数
         */
        Integer total,
        /**
         * 当前查出的切片
         */
        List<KbChunkVo> chunks
) {
}
