package com.xq.knowledge.service;

import dev.langchain4j.model.output.TokenUsage;

/** 聊天 token 用量的记录与汇总。 */
public interface ChatTokenUsageService {

    /** 记下一次提问的实际 token。没有用量时忽略 */
    void record(TokenUsage usage);

    /** 已记下的 token 合计 */
    long total();
}
