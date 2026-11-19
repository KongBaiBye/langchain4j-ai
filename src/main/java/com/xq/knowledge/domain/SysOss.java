package com.xq.knowledge.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** 对象存储文件 */
@Getter
@Setter
@TableName("sys_oss")
public class SysOss {

    /** 文件主键 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long ossId;
    /** 桶中的对象名 */
    private String fileName;
    /** 上传时的原始文件名 */
    private String originalName;
    /** 文件后缀，含点 */
    private String fileSuffix;
    /** 对象访问地址 */
    private String url;
    /** 文件大小，单位字节 */
    private Long fileSize;
    /** 存储服务标识 */
    private String service;
    /** 上传人账号 */
    private String createBy;
    /** 上传时间 */
    private LocalDateTime createTime;
}
