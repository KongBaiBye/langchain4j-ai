package com.xq.knowledge.service;

import com.xq.knowledge.domain.bo.OssConfigSaveBo;
import com.xq.knowledge.domain.SysOssConfig;
import com.xq.knowledge.domain.vo.OssConfigVo;

/** 对象存储配置的查询与保存。 */
public interface OssConfigService {

    /** 查询当前对象存储配置 */
    OssConfigVo current();

    /** 读取启用中的对象存储配置 */
    SysOssConfig required();

    /** 保存对象存储配置 */
    void save(OssConfigSaveBo request);
}
