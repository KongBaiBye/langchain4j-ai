package com.xq.knowledge.config;

import dev.langchain4j.guardrail.OutputGuardrail;
import dev.langchain4j.guardrail.OutputGuardrailRequest;
import dev.langchain4j.guardrail.OutputGuardrailResult;
import dev.langchain4j.guardrails.DecisionModelOutputGuardrail;
import dev.langchain4j.model.decision.DecisionModel;
import org.springframework.stereotype.Component;

/**
 * 输出护栏：用本地 DecisionModel 对照 tool/检索结果，检查回答是否幻觉。
 * 判定约定：yes = 有幻觉 → reprompt；no = 放行。
 */
@Component
public class HallucinationOutputGuardrail implements OutputGuardrail {

    private final DecisionModelOutputGuardrail delegate;

    public HallucinationOutputGuardrail(DecisionModel decisionModel) {
        this.delegate = DecisionModelOutputGuardrail.builder()
                .decisionModel(decisionModel)
                // 本地决策模型上下文偏小（如 nimble ~8k）；检索结果过长会 400，先截断再判
                .maxMessages(6)
                .maxMessageLength(3000)
                // 问题须写成「yes = 坏」；框架还会在前面拼一句固定英文说明
                .check(
                        "hallucination",
                        "最后一条助手回复是否编造了对话中工具结果或检索资料未支持的事实？"
                                + "仅在捏造具体信息时答 yes。"
                                + "若如实说明知识库没有相关内容，答 no。")
                .reprompt("只依据工具返回的资料与对话回答；资料不足就明确说明没有相关内容，不要编造细节。")
                .build();
    }

    @Override
    public OutputGuardrailResult validate(OutputGuardrailRequest request) {
        return delegate.validate(request);
    }
}
