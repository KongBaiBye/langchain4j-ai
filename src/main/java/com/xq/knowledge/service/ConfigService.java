package com.xq.knowledge.service;

import com.xq.knowledge.domain.bo.ConfigSaveBo;
import com.xq.knowledge.domain.vo.ConfigVo;

import java.util.List;

/** 参数配置。 */
public interface ConfigService {

    List<ConfigVo> list();

    void create(ConfigSaveBo request);

    void update(Long configId, ConfigSaveBo request);

    void delete(Long configId);

    /** 按键读取参数值，没有则返回空 */
    String value(String configKey);

    /** 按键读取整数，解析失败或没有时用默认值 */
    int intValue(String configKey, int defaultValue);
}
