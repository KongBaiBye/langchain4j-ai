package com.xq.knowledge.domain.vo;

import java.util.List;

/** 知识库切片分页视图。page/size/total 用 int，避免 Long→字符串后前端分页不渲染。 */
public record KbChunkPageVo(
        Long docId,
        String originalName,
        int total,
        int page,
        int size,
        List<KbChunkVo> chunks
) {
}
