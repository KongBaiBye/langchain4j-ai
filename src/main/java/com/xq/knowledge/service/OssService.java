package com.xq.knowledge.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.xq.knowledge.auth.AuthContext;
import com.xq.knowledge.domain.entity.SysOss;
import com.xq.knowledge.domain.entity.SysOssConfig;
import com.xq.knowledge.domain.vo.OssVo;
import com.xq.knowledge.mapper.SysOssMapper;
import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.StatObjectArgs;
import io.minio.StatObjectResponse;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class OssService {

    private final SysOssMapper ossMapper;
    private final OssConfigService configService;
    private volatile MinioClient client;
    private volatile String clientKey = "";

    public OssService(SysOssMapper ossMapper, OssConfigService configService) {
        this.ossMapper = ossMapper;
        this.configService = configService;
    }

    public List<OssVo> list(String originalName) {
        String keyword = originalName == null ? "" : originalName.trim();
        return ossMapper.selectList(Wrappers.<SysOss>lambdaQuery()
                        .like(!keyword.isEmpty(), SysOss::getOriginalName, keyword)
                        .orderByDesc(SysOss::getOssId))
                .stream()
                .map(this::toVo)
                .toList();
    }

    public OssVo upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("请选择文件");
        }
        SysOssConfig config = configService.required();
        String originalName = originalName(file.getOriginalFilename());
        String suffix = suffix(originalName);
        String stored = UUID.randomUUID().toString().replace("-", "") + suffix;
        String contentType = file.getContentType() == null || file.getContentType().isBlank()
                ? MediaType.APPLICATION_OCTET_STREAM_VALUE
                : file.getContentType();
        try (InputStream input = file.getInputStream()) {
            client(config).putObject(PutObjectArgs.builder()
                    .bucket(config.getBucketName())
                    .object(stored)
                    .stream(input, file.getSize(), -1)
                    .contentType(contentType)
                    .build());
        } catch (Exception exception) {
            throw new IllegalStateException(storageMessage(exception));
        }
        SysOss row = new SysOss();
        row.setFileName(stored);
        row.setOriginalName(originalName);
        row.setFileSuffix(suffix);
        row.setUrl(objectUrl(config, stored));
        row.setFileSize(file.getSize());
        row.setService(config.getConfigKey());
        row.setCreateBy(AuthContext.get().userName());
        row.setCreateTime(LocalDateTime.now());
        ossMapper.insert(row);
        return toVo(row);
    }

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
        } catch (Exception exception) {
            throw new IllegalArgumentException("文件不存在");
        }
    }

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

    private String endpoint(SysOssConfig config) {
        String endpoint = config.getEndpoint() == null ? "" : config.getEndpoint().trim();
        if (endpoint.startsWith("http://") || endpoint.startsWith("https://")) {
            return endpoint;
        }
        return ("Y".equals(config.getIsHttps()) ? "https://" : "http://") + endpoint;
    }

    private String objectUrl(SysOssConfig config, String objectName) {
        String base = endpoint(config);
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + "/" + config.getBucketName() + "/" + objectName;
    }

    private String storageMessage(Exception exception) {
        String message = exception.getMessage();
        if (message == null || message.isBlank()) {
            return "对象存储操作失败";
        }
        return "对象存储操作失败：" + message;
    }

    private SysOss required(Long ossId) {
        SysOss row = ossMapper.selectById(ossId);
        if (row == null) {
            throw new IllegalArgumentException("文件不存在");
        }
        return row;
    }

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
