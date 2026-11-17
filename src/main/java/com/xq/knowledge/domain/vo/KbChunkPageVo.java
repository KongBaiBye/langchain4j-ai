package com.xq.knowledge.domain.vo;

import java.util.List;

public record KbChunkPageVo(
        Long docId,
        String originalName,
        Integer total,
        List<KbChunkVo> chunks
) {
}
