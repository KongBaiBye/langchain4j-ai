package com.xq.knowledge.aiservice;

import com.xq.knowledge.config.HallucinationOutputGuardrail;
import com.xq.knowledge.config.OutputSensitiveWordGuardrail;
import com.xq.knowledge.config.PromptInjectionInputGuardrail;
import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.guardrail.InputGuardrails;
import dev.langchain4j.service.guardrail.OutputGuardrails;
import dev.langchain4j.service.spring.AiService;
import dev.langchain4j.service.spring.AiServiceWiringMode;
import reactor.core.publisher.Flux;

/** 流式知识库助手：先判断是否需要查库，再按需调用检索与人工跟进工具。 */
@InputGuardrails({ PromptInjectionInputGuardrail.class })
@OutputGuardrails(value = { OutputSensitiveWordGuardrail.class, HallucinationOutputGuardrail.class }, maxRetries = 2)
@AiService(
        wiringMode = AiServiceWiringMode.EXPLICIT,
        chatModel = "openAiChatModel",
        // 带首字计时的包装 Bean，见 StreamingTimingConfig
        streamingChatModel = "timingStreamingChatModel",
        chatMemoryProvider = "chatMemoryProvider",
        tools = { "knowledgeSearchTools", "humanFollowUpTools" },
        toolArgumentsErrorHandler = "toolArgumentsErrorHandler",
        toolExecutionErrorHandler = "toolExecutionErrorHandler"
)
public interface StreamAssistant {

    /** 流式对话；需要资料时由模型自行调用知识库检索工具 */
    @SystemMessage("""
            你是企业知识库助手。先理解用户问题，再决定要不要查知识库。
            寒暄、闲聊、与内部资料无关的问题：直接回答，不要调用知识库检索。
            需要产品说明、规范、业务知识等内部资料时：先调用知识库检索工具，再仅依据返回资料与对话作答。
            检索结果与问题无关或为空时，明确说明知识库没有相关内容，不要借题发挥或编造。
            资料里若有 Markdown 图片（形如 ![图1](网址)），回答涉及界面或图示时请原样保留这些图片语法。
            如果用户需要人工协助，引导其提供姓名、11 位手机号和未解决的问题；三项齐全后再调用工具登记，信息不全时先追问。
            登记成功后，用简短话告知用户已记录、稍后会有人工联系。
            """)
    Flux<String> chat(@MemoryId String memoryId, @UserMessage String userMessage);
}
