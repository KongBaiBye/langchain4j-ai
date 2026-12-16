package com.xq.knowledge.config;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.guardrail.OutputGuardrail;
import dev.langchain4j.guardrail.OutputGuardrailResult;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

/** 输出护栏：用字典 output_sensitive_word 扫回答敏感词，命中则 reprompt。 */
@Component
public class OutputSensitiveWordGuardrail implements OutputGuardrail {

    private final SensitiveWordMatcher outputSensitiveWordMatcher;

    public OutputSensitiveWordGuardrail(
            @Qualifier("outputSensitiveWordMatcher") SensitiveWordMatcher outputSensitiveWordMatcher) {
        this.outputSensitiveWordMatcher = outputSensitiveWordMatcher;
    }

    @Override
    public OutputGuardrailResult validate(AiMessage responseFromLLM) {
        String text = responseFromLLM.text();
        if (text != null && outputSensitiveWordMatcher.contains(text)) {
            // 失败后用新提示让模型重答（可配 maxRetries）
            return reprompt("回答包含敏感词", "请去掉敏感或不当表述后重新回答。");
        }
        return success();
    }
}
