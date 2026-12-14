package com.xq.knowledge.config;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.guardrail.OutputGuardrail;
import dev.langchain4j.guardrail.OutputGuardrailResult;

public class NoCompetitorOutputGuardrail implements OutputGuardrail {

    @Override
    public OutputGuardrailResult validate(AiMessage responseFromLLM) {
        String text = responseFromLLM.text();
        if (text != null && text.contains("竞品Y")) {
            // 失败后用新提示让模型重答（可配 maxRetries）
            return reprompt("回答包含竞品引用", "请不要提及任何竞争对手，重新回答。");
        }
        return success();
    }

}