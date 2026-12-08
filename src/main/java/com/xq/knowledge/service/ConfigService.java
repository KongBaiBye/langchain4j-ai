package com.xq.knowledge.service;

import com.xq.knowledge.common.PageResult;
import com.xq.knowledge.domain.bo.ConfigSaveBo;
import com.xq.knowledge.domain.vo.ConfigVo;

/** 参数配置。 */
public interface ConfigService {

    PageResult<ConfigVo> list(Long page, Long size);

    void create(ConfigSaveBo request);

    void update(Long configId, ConfigSaveBo request);

    void delete(Long configId);

    /** 按键读取参数值，没有则返回空 */
    String value(String configKey);

    /** 按键读取整数，解析失败或没有时用默认值 */
    int intValue(String configKey, int defaultValue);

    /** 按键读取浮点数，解析失败或没有时用默认值 */
    double doubleValue(String configKey, double defaultValue);
}
