package com.xq.knowledge;

import com.xq.knowledge.common.TokenEstimate;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessageSerializer;
import dev.langchain4j.data.message.UserMessage;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Token 估算：中英文字符与会话 JSON 计数 */
class TokenEstimateTest {

    /** 中文按字计，英文按组计，空白不计 */
    @Test
    void countsCjkAsOneTokenAndGroupsOtherCharacters() {
        assertEquals(2, TokenEstimate.ofText("你好"));
        assertEquals(1, TokenEstimate.ofText("test"));
        assertEquals(0, TokenEstimate.ofText("  \n"));
    }

    /** 已存问答只计用户原话与回答，不计检索资料 */
    @Test
    void countsSavedQuestionAndAnswerWithoutRetrievedContext() {
        String json = ChatMessageSerializer.messagesToJson(List.of(
                UserMessage.from("价格\n\n请根据以下资料回答：这段检索资料不计入"),
                AiMessage.from("不知道")
        ));

        TokenEstimate.Result result = TokenEstimate.ofJson(json);

        assertEquals(1, result.questions());
        assertEquals(TokenEstimate.ofText("价格") + TokenEstimate.ofText("不知道"), result.tokens());
    }

    /** 空串或坏 JSON 计为 0 */
    @Test
    void blankOrBrokenJsonCountsAsZero() {
        assertEquals(0, TokenEstimate.ofJson(null).tokens());
        assertEquals(0, TokenEstimate.ofJson("not-json").questions());
    }
}
