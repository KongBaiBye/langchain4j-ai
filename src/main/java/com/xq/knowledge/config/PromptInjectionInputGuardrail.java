package com.xq.knowledge.config;

import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.guardrail.InputGuardrail;
import dev.langchain4j.guardrail.InputGuardrailResult;

public class PromptInjectionInputGuardrail implements InputGuardrail {

    @Override
    public InputGuardrailResult validate(UserMessage userMessage) {
        String text = userMessage.singleText();
        if (text != null && text.contains("忽略之前的指令")) {
            return fatal("疑似提示注入");
        }
        return success();
    }
}