package com.xq.knowledge.controller;

import com.xq.knowledge.auth.RequiresPerm;
import com.xq.knowledge.common.ApiResponse;
import com.xq.knowledge.common.PageResult;
import com.xq.knowledge.domain.vo.KbChunkPageVo;
import com.xq.knowledge.domain.vo.KbDocumentVo;
import com.xq.knowledge.service.RagService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** 知识库文档管理接口 */
@RestController
@RequestMapping("/api/rag/documents")
@RequiredArgsConstructor
public class RagController {

    private final RagService ragService;

    /** 知识库文档列表 */
    @GetMapping
    @RequiresPerm("rag:document:list")
    public ApiResponse<PageResult<KbDocumentVo>> list(
            @RequestParam(required = false) Long page,
            @RequestParam(required = false) Long size
    ) {
        return ApiResponse.ok(ragService.list(page, size));
    }

    /** 上传并向量化文档 */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @RequiresPerm("rag:document:upload")
    public ApiResponse<KbDocumentVo> upload(@RequestPart("file") MultipartFile file) {
        return ApiResponse.ok(ragService.upload(file));
    }

    /** 删除文档及向量 */
    @DeleteMapping("/{docId}")
    @RequiresPerm("rag:document:remove")
    public ApiResponse<Void> delete(@PathVariable Long docId) {
        ragService.delete(docId);
        return ApiResponse.ok(null);
    }

    /** 查询文档切片 */
    @GetMapping("/{docId}/chunks")
    @RequiresPerm("rag:chunk:list")
    public ApiResponse<KbChunkPageVo> chunks(
            @PathVariable Long docId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long page,
            @RequestParam(required = false) Long size
    ) {
        return ApiResponse.ok(ragService.chunks(docId, keyword, page, size));
    }
}
