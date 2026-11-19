package com.xq.knowledge.domain.vo;

import java.time.LocalDateTime;

/** 对象存储文件视图 */
public record OssVo(
        /**
         * 文件主键
         */
        Long ossId,
        /**
         * 桶中的对象名
         */
        String fileName,
        /**
         * 原始文件名
         */
        String originalName,
        /**
         * 文件后缀，含点
         */
        String fileSuffix,
        /**
         * 对象访问地址
         */
        String url,
        /**
         * 文件大小，单位字节
         */
        Long fileSize,
        /**
         * 存储服务标识
         */
        String service,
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
