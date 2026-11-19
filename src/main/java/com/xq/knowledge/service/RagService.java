package com.xq.knowledge.service;

import com.xq.knowledge.domain.vo.KbChunkPageVo;
import com.xq.knowledge.domain.vo.KbDocumentVo;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/** 知识库文档上传、删除与切片查询。 */
public interface RagService {

    /** 查询知识库文档 */
    List<KbDocumentVo> list();

    /** 上传文件、写入对象存储并完成向量化 */
    KbDocumentVo upload(MultipartFile file);

    /** 删除文档、切片、向量和对象存储文件 */
    void delete(Long docId);

    /** 查询文档切片，可按正文搜索 */
    KbChunkPageVo chunks(Long docId, String keyword);
}
