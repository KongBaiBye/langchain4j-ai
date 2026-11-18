package com.xq.knowledge.tools;

import com.xq.knowledge.service.ChatFollowUpService;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class HumanFollowUpTools {

    private final ChatFollowUpService chatFollowUpService;

    @Tool("当知识库资料无法解答，且用户已提供姓名、手机号和未解决的问题时，调用此工具登记，以便稍后人工回复。信息不全时不要调用。")
    public String submitHumanFollowUp(
            @ToolMemoryId String memoryId,
            @P("用户姓名") String contactName,
            @P("用户11位手机号") String phone,
            @P("知识库未能解决、需要人工协助的问题") String question
    ) {
        return chatFollowUpService.record(memoryId, contactName, phone, question);
    }
}
