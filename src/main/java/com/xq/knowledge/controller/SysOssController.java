package com.xq.knowledge.controller;

import com.xq.knowledge.auth.RequiresPerm;
import com.xq.knowledge.common.ApiResponse;
import com.xq.knowledge.domain.bo.OssConfigSaveBo;
import com.xq.knowledge.domain.vo.OssConfigVo;
import com.xq.knowledge.domain.vo.OssVo;
import com.xq.knowledge.service.OssConfigService;
import com.xq.knowledge.service.OssService;
import jakarta.validation.Valid;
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

import java.util.List;

@RestController
@RequestMapping("/api/system/oss")
public class SysOssController {

    private final OssService ossService;
    private final OssConfigService configService;

    public SysOssController(OssService ossService, OssConfigService configService) {
        this.ossService = ossService;
        this.configService = configService;
    }

    @GetMapping("/config")
    @RequiresPerm("system:oss:list")
    public ApiResponse<OssConfigVo> config() {
        return ApiResponse.ok(configService.current());
    }

    @PutMapping("/config")
    @RequiresPerm("system:ossConfig:edit")
    public ApiResponse<Void> saveConfig(@Valid @RequestBody OssConfigSaveBo request) {
        configService.save(request);
        return ApiResponse.ok(null);
    }

    @GetMapping
    @RequiresPerm("system:oss:list")
    public ApiResponse<List<OssVo>> list(@RequestParam(required = false) String originalName) {
        return ApiResponse.ok(ossService.list(originalName));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @RequiresPerm("system:oss:upload")
    public ApiResponse<OssVo> upload(@RequestPart("file") MultipartFile file) {
        return ApiResponse.ok(ossService.upload(file));
    }

    @GetMapping("/{ossId}/download")
    @RequiresPerm("system:oss:download")
    public ResponseEntity<Resource> download(@PathVariable Long ossId) {
        return ossService.download(ossId);
    }

    @DeleteMapping("/{ossId}")
    @RequiresPerm("system:oss:remove")
    public ApiResponse<Void> delete(@PathVariable Long ossId) {
        ossService.delete(ossId);
        return ApiResponse.ok(null);
    }
}
