package com.xq.knowledge.domain.vo;

import java.time.LocalDateTime;

/** 知识库文档视图 */
public record KbDocumentVo(
        /**
         * 知识库文档主键
         */
        Long docId,
        /**
         * 原始文件名
         */
        String originalName,
        /**
         * 文件后缀，含点
         */
        String fileSuffix,
        /**
         * 文件大小，单位字节
         */
        Long fileSize,
        /**
         * 切片数量
         */
        Integer chunkCount,
        /**
         * 上传人账号
         */
        String createBy,
        /**
         * 上传时间
         */
        LocalDateTime createTime
) {
}
