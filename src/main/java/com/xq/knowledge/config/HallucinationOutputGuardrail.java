package com.xq.knowledge.config;

import dev.langchain4j.guardrail.OutputGuardrail;
import dev.langchain4j.guardrail.OutputGuardrailRequest;
import dev.langchain4j.guardrail.OutputGuardrailResult;
import dev.langchain4j.guardrails.DecisionModelOutputGuardrail;
import dev.langchain4j.model.decision.DecisionModel;
import org.springframework.stereotype.Component;

/**
 * 用本地 DecisionModel 对照对话里的 tool/检索结果，检查回答是否编造事实。
 * yes = 判定为幻觉，触发 reprompt。
 */
@Component
public class HallucinationOutputGuardrail implements OutputGuardrail {

    private final DecisionModelOutputGuardrail delegate;

    public HallucinationOutputGuardrail(DecisionModel decisionModel) {
        this.delegate = DecisionModelOutputGuardrail.builder()
                .decisionModel(decisionModel)
                // nimble 上下文约 8k；检索 tool 结果很长时会超限，截短后再判定
                .maxMessages(6)
                .maxMessageLength(3000)
                .check(
                        "hallucination",
                        "Does the last assistant message invent facts that are not supported by the tool results "
                                + "or retrieved knowledge in the conversation? Answer yes only if it fabricates "
                                + "specific claims. If it correctly says there is no relevant knowledge, answer no.")
                .reprompt("只依据工具返回的资料与对话回答；资料不足就明确说明没有相关内容，不要编造细节。")
                .build();
    }

    @Override
    public OutputGuardrailResult validate(OutputGuardrailRequest request) {
        return delegate.validate(request);
    }
}
