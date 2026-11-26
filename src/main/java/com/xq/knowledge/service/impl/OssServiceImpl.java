package com.xq.knowledge.service.impl;

import com.xq.knowledge.service.OssConfigService;
import com.xq.knowledge.service.OssService;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xq.knowledge.auth.AuthContext;
import com.xq.knowledge.common.PageResult;
import com.xq.knowledge.common.Pages;
import com.xq.knowledge.domain.SysOss;
import com.xq.knowledge.domain.SysOssConfig;
import com.xq.knowledge.domain.vo.OssVo;
import com.xq.knowledge.mapper.SysOssMapper;
import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.StatObjectArgs;
import io.minio.StatObjectResponse;
import io.minio.errors.ErrorResponseException;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** 对象存储文件的上传、下载与删除。 */
@Service
@RequiredArgsConstructor
public class OssServiceImpl implements OssService {

    private final SysOssMapper ossMapper;
    private final OssConfigService configService;
    private volatile MinioClient client;
    private volatile String clientKey = "";

    /** 按原始文件名分页查询已上传文件 */
    public PageResult<OssVo> list(String originalName, Long page, Long size) {
        String keyword = originalName == null ? "" : originalName.trim();
        Page<SysOss> result = ossMapper.selectPage(
                Pages.of(page, size),
                Wrappers.<SysOss>lambdaQuery()
                        .like(!keyword.isEmpty(), SysOss::getOriginalName, keyword)
                        .orderByDesc(SysOss::getOssId));
        return PageResult.of(result, this::toVo);
    }

    /** 把文件写入对象存储并记录 */
    public OssVo upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("请选择文件");
        }
        byte[] content;
        try {
            content = file.getBytes();
        } catch (Exception exception) {
            throw new IllegalArgumentException("文件读取失败");
        }
        return upload(content, file.getOriginalFilename(), file.getContentType());
    }

    /** 把字节内容写入对象存储并记录 */
    public OssVo upload(byte[] content, String originalName, String contentType) {
        if (content == null || content.length == 0) {
            throw new IllegalArgumentException("请选择文件");
        }
        SysOssConfig config = configService.required();
        String name = originalName(originalName);
        String fileSuffix = suffix(name);
        String stored = UUID.randomUUID().toString().replace("-", "") + fileSuffix;
        String type = contentType == null || contentType.isBlank()
                ? MediaType.APPLICATION_OCTET_STREAM_VALUE
                : contentType;
        try (InputStream input = new ByteArrayInputStream(content)) {
            client(config).putObject(PutObjectArgs.builder()
                    .bucket(config.getBucketName())
                    .object(stored)
                    .stream(input, content.length, -1)
                    .contentType(type)
                    .build());
        } catch (Exception exception) {
            throw new IllegalStateException(storageMessage(exception));
        }
        SysOss row = new SysOss();
        row.setFileName(stored);
        row.setOriginalName(name);
        row.setFileSuffix(fileSuffix);
        row.setUrl(objectUrl(config, stored));
        row.setFileSize((long) content.length);
        row.setService(config.getConfigKey());
        row.setCreateBy(AuthContext.get() == null ? null : AuthContext.get().userName());
        row.setCreateTime(LocalDateTime.now());
        ossMapper.insert(row);
        return toVo(row);
    }

    /** 下载对象存储中的文件 */
    public ResponseEntity<Resource> download(Long ossId) {
        SysOss row = required(ossId);
        SysOssConfig config = configService.required();
        try {
            StatObjectResponse stat = client(config).statObject(StatObjectArgs.builder()
                    .bucket(config.getBucketName())
                    .object(row.getFileName())
                    .build());
            InputStream stream = client(config).getObject(GetObjectArgs.builder()
                    .bucket(config.getBucketName())
                    .object(row.getFileName())
                    .build());
            String encoded = URLEncoder.encode(row.getOriginalName(), StandardCharsets.UTF_8).replace("+", "%20");
            MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;
            if (stat.contentType() != null && !stat.contentType().isBlank()) {
                mediaType = MediaType.parseMediaType(stat.contentType());
            }
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encoded)
                    .contentType(mediaType)
                    .contentLength(stat.size())
                    .body(new InputStreamResource(stream));
        } catch (ErrorResponseException exception) {
            String code = exception.errorResponse() == null ? "" : exception.errorResponse().code();
            if ("NoSuchKey".equals(code) || "NoSuchBucket".equals(code)) {
                throw new IllegalArgumentException("文件不存在");
            }
            throw new IllegalStateException(storageMessage(exception));
        } catch (Exception exception) {
            throw new IllegalStateException(storageMessage(exception));
        }
    }

    /** 删除对象存储中的文件及记录 */
    public void delete(Long ossId) {
        SysOss row = required(ossId);
        SysOssConfig config = configService.required();
        try {
            client(config).removeObject(RemoveObjectArgs.builder()
                    .bucket(config.getBucketName())
                    .object(row.getFileName())
                    .build());
        } catch (Exception exception) {
            throw new IllegalStateException(storageMessage(exception));
        }
        ossMapper.deleteById(ossId);
    }

    /** 按当前配置复用或重建存储客户端 */
    private MinioClient client(SysOssConfig config) {
        String key = endpoint(config) + "|" + config.getAccessKey() + "|" + config.getSecretKey();
        MinioClient current = client;
        if (current != null && key.equals(clientKey)) {
            return current;
        }
        synchronized (this) {
            if (client == null || !key.equals(clientKey)) {
                client = MinioClient.builder()
                        .endpoint(endpoint(config))
                        .credentials(config.getAccessKey(), config.getSecretKey())
                        .build();
                clientKey = key;
            }
            return client;
        }
    }

    /** 补全存储站点的协议 */
    private String endpoint(SysOssConfig config) {
        String endpoint = config.getEndpoint() == null ? "" : config.getEndpoint().trim();
        if (endpoint.startsWith("http://") || endpoint.startsWith("https://")) {
            return endpoint;
        }
        return ("Y".equals(config.getIsHttps()) ? "https://" : "http://") + endpoint;
    }

    /** 拼出对象访问地址 */
    private String objectUrl(SysOssConfig config, String objectName) {
        String base = endpoint(config);
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + "/" + config.getBucketName() + "/" + objectName;
    }

    /** 整理对象存储失败的提示 */
    private String storageMessage(Exception exception) {
        String message = exception.getMessage();
        if (message == null || message.isBlank()) {
            return "对象存储操作失败";
        }
        return "对象存储操作失败：" + message;
    }

    /** 按主键读取文件记录 */
    private SysOss required(Long ossId) {
        SysOss row = ossMapper.selectById(ossId);
        if (row == null) {
            throw new IllegalArgumentException("文件不存在");
        }
        return row;
    }

    /** 转成文件列表项 */
    private OssVo toVo(SysOss row) {
        return new OssVo(
                row.getOssId(),
                row.getFileName(),
                row.getOriginalName(),
                row.getFileSuffix(),
                row.getUrl(),
                row.getFileSize(),
                row.getService(),
                row.getCreateBy(),
                row.getCreateTime()
        );
    }

    /** 去掉路径，只保留原始文件名 */
    private String originalName(String raw) {
        String name = raw == null ? "" : raw.replace('\\', '/');
        int slash = name.lastIndexOf('/');
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        name = name.trim();
        if (name.isEmpty() || ".".equals(name) || "..".equals(name)) {
            name = "未命名";
        }
        if (name.length() > 255) {
            name = name.substring(name.length() - 255);
        }
        return name;
    }

    /** 取出小写文件后缀，含点 */
    private String suffix(String originalName) {
        int dot = originalName.lastIndexOf('.');
        if (dot <= 0 || dot == originalName.length() - 1) {
            return "";
        }
        String value = originalName.substring(dot).toLowerCase();
        if (value.length() > 20) {
            return "";
        }
        return value;
    }
}
