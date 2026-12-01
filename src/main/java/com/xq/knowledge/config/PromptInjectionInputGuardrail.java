package com.xq.knowledge.config;

import com.xq.knowledge.domain.vo.DictDataVo;
import com.xq.knowledge.service.DictService;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.guardrail.InputGuardrail;
import dev.langchain4j.guardrail.InputGuardrailResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** 按字典 sensitive_word 校验用户输入。 */
@Component
@RequiredArgsConstructor
public class PromptInjectionInputGuardrail implements InputGuardrail {

    private static final String DICT_TYPE = "sensitive_word";

    private final DictService dictService;

    @Override
    public InputGuardrailResult validate(UserMessage userMessage) {
        String text = userMessage.singleText();
        if (text == null || text.isBlank()) {
            return success();
        }
        for (DictDataVo item : dictService.listData(DICT_TYPE, 1L, 100L).records()) {
            if (!"0".equals(item.status())) {
                continue;
            }
            String word = item.dictValue();
            if (word != null && !word.isBlank() && text.contains(word)) {
                return fatal("包含敏感内容");
            }
        }
        return success();
    }
}
