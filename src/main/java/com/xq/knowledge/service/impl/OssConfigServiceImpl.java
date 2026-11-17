package com.xq.knowledge.service.impl;

import com.xq.knowledge.service.OssConfigService;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.xq.knowledge.domain.bo.OssConfigSaveBo;
import com.xq.knowledge.domain.SysOssConfig;
import com.xq.knowledge.domain.vo.OssConfigVo;
import com.xq.knowledge.mapper.SysOssConfigMapper;
import org.springframework.stereotype.Service;

@Service
public class OssConfigServiceImpl implements OssConfigService {

    private final SysOssConfigMapper configMapper;

    public OssConfigServiceImpl(SysOssConfigMapper configMapper) {
        this.configMapper = configMapper;
    }

    /** 查询当前对象存储配置 */
    public OssConfigVo current() {
        return toVo(required());
    }

    /** 读取启用中的对象存储配置 */
    public SysOssConfig required() {
        SysOssConfig config = configMapper.selectOne(Wrappers.<SysOssConfig>lambdaQuery()
                .eq(SysOssConfig::getStatus, "Y")
                .orderByAsc(SysOssConfig::getOssConfigId)
                .last("limit 1"));
        if (config == null) {
            throw new IllegalStateException("请先配置对象存储");
        }
        return config;
    }

    /** 保存对象存储配置 */
    public void save(OssConfigSaveBo request) {
        String https = request.https().trim();
        if (!"Y".equals(https) && !"N".equals(https)) {
            throw new IllegalArgumentException("是否 HTTPS 不正确");
        }
        String bucket = request.bucketName().trim();
        if (!bucket.matches("^[a-z0-9][a-z0-9.-]{1,61}[a-z0-9]$")) {
            throw new IllegalArgumentException("桶名称不正确");
        }
        SysOssConfig config = configMapper.selectOne(Wrappers.<SysOssConfig>lambdaQuery()
                .orderByAsc(SysOssConfig::getOssConfigId)
                .last("limit 1"));
        if (config == null) {
            config = new SysOssConfig();
            config.setConfigKey("minio");
            config.setStatus("Y");
        }
        config.setEndpoint(request.endpoint().trim());
        config.setAccessKey(request.accessKey().trim());
        config.setSecretKey(request.secretKey().trim());
        config.setBucketName(bucket);
        config.setIsHttps(https);
        if (config.getOssConfigId() == null) {
            configMapper.insert(config);
        } else {
            configMapper.updateById(config);
        }
    }

    /** 转成存储配置 */
    private OssConfigVo toVo(SysOssConfig config) {
        return new OssConfigVo(
                config.getOssConfigId(),
                config.getConfigKey(),
                config.getAccessKey(),
                config.getSecretKey(),
                config.getBucketName(),
                config.getEndpoint(),
                config.getIsHttps()
        );
    }
}
