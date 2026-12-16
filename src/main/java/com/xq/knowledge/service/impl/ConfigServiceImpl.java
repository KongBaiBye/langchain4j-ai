package com.xq.knowledge.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xq.knowledge.common.PageResult;
import com.xq.knowledge.common.Pages;
import com.xq.knowledge.domain.SysConfig;
import com.xq.knowledge.domain.bo.ConfigSaveBo;
import com.xq.knowledge.domain.vo.ConfigVo;
import com.xq.knowledge.mapper.SysConfigMapper;
import com.xq.knowledge.service.ConfigService;
import com.xq.knowledge.utils.Text;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** 参数配置维护；读取走本地缓存。 */
@Service
@RequiredArgsConstructor
public class ConfigServiceImpl implements ConfigService {

    private final SysConfigMapper configMapper;
    private final Map<String, String> cache = new ConcurrentHashMap<>();

    @PostConstruct
    void warm() {
        reload();
    }

    @Override
    public PageResult<ConfigVo> list(Long page, Long size) {
        Page<SysConfig> result = configMapper.selectPage(
                Pages.of(page, size),
                // 先按排序列，排序相同再按主键，保证顺序稳定
                Wrappers.<SysConfig>lambdaQuery()
                        .orderByAsc(SysConfig::getConfigSort)
                        .orderByAsc(SysConfig::getConfigId));
        return PageResult.of(result, this::toVo);
    }

    @Override
    @Transactional
    public void create(ConfigSaveBo request) {
        String key = normalizeKey(request.configKey());
        assertKeyAvailable(key, null);
        SysConfig row = new SysConfig();
        row.setConfigName(request.configName().trim());
        row.setConfigKey(key);
        row.setConfigValue(request.configValue().trim());
        row.setConfigType("N");
        row.setConfigSort(request.configSort());
        row.setRemark(Text.blankToEmpty(request.remark()));
        row.setCreateTime(LocalDateTime.now());
        configMapper.insert(row);
        cache.put(key, row.getConfigValue());
    }

    @Override
    @Transactional
    public void update(Long configId, ConfigSaveBo request) {
        SysConfig existing = required(configId);
        String key = normalizeKey(request.configKey());
        assertKeyAvailable(key, configId);
        String oldKey = existing.getConfigKey();
        existing.setConfigName(request.configName().trim());
        existing.setConfigKey(key);
        existing.setConfigValue(request.configValue().trim());
        existing.setConfigSort(request.configSort());
        existing.setRemark(Text.blankToEmpty(request.remark()));
        existing.setUpdateTime(LocalDateTime.now());
        configMapper.updateById(existing);
        if (!oldKey.equals(key)) {
            cache.remove(oldKey);
        }
        cache.put(key, existing.getConfigValue());
    }

    @Override
    @Transactional
    public void delete(Long configId) {
        SysConfig existing = required(configId);
        if ("Y".equals(existing.getConfigType())) {
            throw new IllegalArgumentException("系统内置参数不能删除");
        }
        configMapper.deleteById(configId);
        cache.remove(existing.getConfigKey());
    }

    @Override
    public String value(String configKey) {
        if (configKey == null || configKey.isBlank()) {
            return "";
        }
        String cached = cache.get(configKey);
        if (cached != null) {
            return cached;
        }
        SysConfig row = configMapper.selectOne(Wrappers.<SysConfig>lambdaQuery()
                .eq(SysConfig::getConfigKey, configKey));
        if (row == null || row.getConfigValue() == null) {
            return "";
        }
        cache.put(configKey, row.getConfigValue());
        return row.getConfigValue();
    }

    @Override
    public int intValue(String configKey, int defaultValue) {
        String raw = value(configKey);
        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException exception) {
            return defaultValue;
        }
    }

    /** 按键读取浮点数，解析失败或没有时用默认值 */
    @Override
    public double doubleValue(String configKey, double defaultValue) {
        String raw = value(configKey);
        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }
        try {
            return Double.parseDouble(raw.trim());
        } catch (NumberFormatException exception) {
            return defaultValue;
        }
    }

    private void reload() {
        cache.clear();
        for (SysConfig row : configMapper.selectList(null)) {
            if (row.getConfigKey() != null && row.getConfigValue() != null) {
                cache.put(row.getConfigKey(), row.getConfigValue());
            }
        }
    }

    private SysConfig required(Long configId) {
        SysConfig row = configMapper.selectById(configId);
        if (row == null) {
            throw new IllegalArgumentException("参数不存在");
        }
        return row;
    }

    private void assertKeyAvailable(String configKey, Long configId) {
        SysConfig existing = configMapper.selectOne(Wrappers.<SysConfig>lambdaQuery()
                .eq(SysConfig::getConfigKey, configKey));
        if (existing != null && (configId == null || !existing.getConfigId().equals(configId))) {
            throw new IllegalArgumentException("参数键名已存在");
        }
    }

    private static String normalizeKey(String configKey) {
        String value = configKey.trim();
        if (value.contains(" ")) {
            throw new IllegalArgumentException("参数键名不能包含空格");
        }
        return value;
    }

    private ConfigVo toVo(SysConfig row) {
        return new ConfigVo(
                row.getConfigId(),
                row.getConfigName(),
                row.getConfigKey(),
                row.getConfigValue(),
                row.getConfigType(),
                row.getConfigSort(),
                row.getRemark(),
                row.getCreateTime());
    }
}
