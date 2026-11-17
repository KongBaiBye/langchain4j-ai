package com.xq.knowledge.domain.vo;

public record KbChunkVo(
        /**
         * 切片主键
         */
        Long chunkId,
        /**
         * 切片序号，从 0 开始
         */
        Integer chunkIndex,
        /**
         * 切片正文
         */
        String content
) {
}
