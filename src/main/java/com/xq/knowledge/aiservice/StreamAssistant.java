package com.xq.knowledge.aiservice;

import com.xq.knowledge.config.NoCompetitorOutputGuardrail;
import com.xq.knowledge.config.PromptInjectionInputGuardrail;
import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.guardrail.InputGuardrails;
import dev.langchain4j.service.guardrail.OutputGuardrails;
import dev.langchain4j.service.spring.AiService;
import dev.langchain4j.service.spring.AiServiceWiringMode;
import reactor.core.publisher.Flux;

/** 流式知识库助手，绑定记忆、检索与人工跟进工具。 */
@InputGuardrails({ PromptInjectionInputGuardrail.class })
@OutputGuardrails(value = { NoCompetitorOutputGuardrail.class }, maxRetries = 2)
@AiService(
        // 只装配下面写了名字的 Bean，没写的不自动选
        wiringMode = AiServiceWiringMode.EXPLICIT,
        // 非流式模型。方法返回 String 等一次性结果时用它；当前 chat() 返回 Flux，不走这里
        chatModel = "openAiChatModel",
        // 流式模型。chat() 的逐字回答，以及中途的工具调用，都走这个 Bean
        streamingChatModel = "openAiStreamingChatModel",
        // 按 memoryId 取这份会话的记忆，保留最近 20 条
        chatMemoryProvider = "chatMemoryProvider",
        // 提问前检索知识库，把命中的资料拼进用户消息
        retrievalAugmentor = "retrievalAugmentor",
        // 模型可以调用的工具，这里是登记人工跟进
        tools = "humanFollowUpTools",
        // 工具入参解析失败时，把错误交回模型，让它改完再调
        toolArgumentsErrorHandler = "toolArgumentsErrorHandler",
        // 工具执行抛错时：只有明确给模型看的异常才继续对话，其余直接失败
        toolExecutionErrorHandler = "toolExecutionErrorHandler"
)
public interface StreamAssistant {

    /** 结合检索资料和会话记忆进行流式回答；答不上来时可登记人工跟进 */
    @SystemMessage("""
            你是企业知识库助手。请根据给出的资料和已有对话回答。
            只使用与当前问题真正相关的资料；资料与问题无关时，忽略这些资料，直接说明无法根据知识库回答，不要借题发挥或总结无关内容。
            资料没有写到的内容，直接说明不知道，不要编造。
            资料里若有 Markdown 图片（形如 ![图1](网址)），回答涉及界面或图示时请原样保留这些图片语法，方便用户直接看到图。
            如果用户需要人工协助，引导其提供姓名、11 位手机号和未解决的问题；三项齐全后再调用工具登记，信息不全时先追问。
            登记成功后，用简短话告知用户已记录、稍后会有人工联系。
            """)
    Flux<String> chat(@MemoryId String memoryId, @UserMessage String userMessage);
}
