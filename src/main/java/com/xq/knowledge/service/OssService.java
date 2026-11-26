package com.xq.knowledge.service;

import com.xq.knowledge.common.PageResult;
import com.xq.knowledge.domain.vo.OssVo;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

/** 对象存储文件的上传、下载与删除。 */
public interface OssService {

    /** 按原始文件名分页查询已上传文件 */
    PageResult<OssVo> list(String originalName, Long page, Long size);

    /** 把文件写入对象存储并记录 */
    OssVo upload(MultipartFile file);

    /** 把字节内容写入对象存储并记录 */
    OssVo upload(byte[] content, String originalName, String contentType);

    /** 下载对象存储中的文件 */
    ResponseEntity<Resource> download(Long ossId);

    /** 删除对象存储中的文件及记录 */
    void delete(Long ossId);
}
