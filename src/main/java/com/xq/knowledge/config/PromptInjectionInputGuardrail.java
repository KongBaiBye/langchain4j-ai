package com.xq.knowledge.config;

import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.guardrail.InputGuardrail;
import dev.langchain4j.guardrail.InputGuardrailResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** 输入护栏：用 AC 匹配器扫用户消息，命中敏感词则 fatal，不调用 LLM。 */
@Component
@RequiredArgsConstructor
public class PromptInjectionInputGuardrail implements InputGuardrail {

    private final SensitiveWordMatcher sensitiveWordMatcher;

    @Override
    public InputGuardrailResult validate(UserMessage userMessage) {
        String text = userMessage.singleText();
        if (text == null || text.isBlank()) {
            return success();
        }
        if (sensitiveWordMatcher.contains(text)) {
            return fatal("包含敏感内容");
        }
        return success();
    }
}
