package com.xq.knowledge.service;

import com.xq.knowledge.common.PageResult;
import com.xq.knowledge.domain.vo.ModelUsageLogVo;
import dev.langchain4j.model.output.TokenUsage;

/** 聊天 token / 模型使用日志。 */
public interface ChatTokenUsageService {

    /** 记下一次模型调用的用量与耗时；没有用量时忽略 */
    void record(TokenUsage usage, String modelName, boolean stream, Long firstTokenMs, Long durationMs);

    /** 已记下的 token 合计 */
    long total();

    /** 分页查询模型使用日志 */
    PageResult<ModelUsageLogVo> list(Long page, Long size, String modelName, Boolean stream);
}
