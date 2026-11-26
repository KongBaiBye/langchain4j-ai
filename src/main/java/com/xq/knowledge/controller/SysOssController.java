package com.xq.knowledge.controller;

import com.xq.knowledge.auth.RequiresPerm;
import com.xq.knowledge.common.ApiResponse;
import com.xq.knowledge.common.PageResult;
import com.xq.knowledge.domain.bo.OssConfigSaveBo;
import com.xq.knowledge.domain.vo.OssConfigVo;
import com.xq.knowledge.domain.vo.OssVo;
import com.xq.knowledge.service.OssConfigService;
import com.xq.knowledge.service.OssService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** 对象存储管理接口 */
@RestController
@RequestMapping("/api/system/oss")
@RequiredArgsConstructor
public class SysOssController {

    private final OssService ossService;
    private final OssConfigService configService;


    /** 查询存储配置 */
    @GetMapping("/config")
    @RequiresPerm("system:oss:list")
    public ApiResponse<OssConfigVo> config() {
        return ApiResponse.ok(configService.current());
    }

    /** 保存存储配置 */
    @PutMapping("/config")
    @RequiresPerm("system:ossConfig:edit")
    public ApiResponse<Void> saveConfig(@Valid @RequestBody OssConfigSaveBo request) {
        configService.save(request);
        return ApiResponse.ok(null);
    }

    /** 文件列表 */
    @GetMapping
    @RequiresPerm("system:oss:list")
    public ApiResponse<PageResult<OssVo>> list(
            @RequestParam(required = false) String originalName,
            @RequestParam(required = false) Long page,
            @RequestParam(required = false) Long size
    ) {
        return ApiResponse.ok(ossService.list(originalName, page, size));
    }

    /** 上传文件 */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @RequiresPerm("system:oss:upload")
    public ApiResponse<OssVo> upload(@RequestPart("file") MultipartFile file) {
        return ApiResponse.ok(ossService.upload(file));
    }

    /** 下载文件 */
    @GetMapping("/{ossId}/download")
    @RequiresPerm("system:oss:download")
    public ResponseEntity<Resource> download(@PathVariable Long ossId) {
        return ossService.download(ossId);
    }

    /** 删除文件 */
    @DeleteMapping("/{ossId}")
    @RequiresPerm("system:oss:remove")
    public ApiResponse<Void> delete(@PathVariable Long ossId) {
        ossService.delete(ossId);
        return ApiResponse.ok(null);
    }
}
