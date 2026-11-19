package com.xq.knowledge;

import com.jayway.jsonpath.JsonPath;
import com.xq.knowledge.repository.ChatMemoryKeys;
import com.xq.knowledge.repository.RedisChatMemoryStore;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.UserMessage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 会话记忆：登录会话落库与临时会话只存 Redis */
@SpringBootTest
@AutoConfigureMockMvc
class ChatSessionMemoryTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RedisChatMemoryStore chatMemoryStore;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private JdbcTemplate jdbc;

    /** 未登录不能拉会话列表 */
    @Test
    void sessionsRequireLogin() throws Exception {
        mockMvc.perform(get("/api/chat/sessions"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    /** 闲置后记忆进库，再读会重新灌回 Redis */
    @Test
    void idleMemoryMovesToDatabaseAndReloadsIntoRedis() throws Exception {
        String token = login();
        MvcResult created = mockMvc.perform(post("/api/chat/sessions")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("新会话"))
                .andReturn();
        String memoryId = JsonPath.read(created.getResponse().getContentAsString(), "$.data.memoryId");
        try {
            mockMvc.perform(get("/api/chat/sessions").header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data[?(@.memoryId == '" + memoryId + "')].title").value("新会话"));

            chatMemoryStore.updateMessages(memoryId, List.of(UserMessage.from("你好"), AiMessage.from("在的")));
            mockMvc.perform(get("/api/chat/sessions/" + memoryId + "/messages")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data[0].role").value("user"))
                    .andExpect(jsonPath("$.data[0].text").value("你好"))
                    .andExpect(jsonPath("$.data[1].text").value("在的"));

            redisTemplate.delete(ChatMemoryKeys.ttl(memoryId));
            chatMemoryStore.persistIfIdle(memoryId);
            assertNull(redisTemplate.opsForValue().get(ChatMemoryKeys.data(memoryId)));
            assertNotNull(jdbc.queryForObject("select messages_json from chat_memory where memory_id = ?", String.class, memoryId));

            mockMvc.perform(get("/api/chat/sessions/" + memoryId + "/messages")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data[0].text").value("你好"));
            assertEquals("1", redisTemplate.opsForValue().get(ChatMemoryKeys.ttl(memoryId)));
            assertNotNull(redisTemplate.opsForValue().get(ChatMemoryKeys.data(memoryId)));
        } finally {
            redisTemplate.delete(List.of(ChatMemoryKeys.data(memoryId), ChatMemoryKeys.ttl(memoryId)));
            jdbc.update("delete from chat_memory where memory_id = ?", memoryId);
            jdbc.update("delete from chat_session where memory_id = ?", memoryId);
        }
    }

    /** 删除会话时一并清掉记忆 */
    @Test
    void deleteSessionRemovesItsMemory() throws Exception {
        String token = login();
        MvcResult created = mockMvc.perform(post("/api/chat/sessions")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        String memoryId = JsonPath.read(created.getResponse().getContentAsString(), "$.data.memoryId");
        try {
            chatMemoryStore.updateMessages(memoryId, List.of(UserMessage.from("待删除"), AiMessage.from("好")));
            mockMvc.perform(delete("/api/chat/sessions/" + memoryId)
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true));
            mockMvc.perform(get("/api/chat/sessions").header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data[?(@.memoryId == '" + memoryId + "')]").isEmpty());
            assertNull(redisTemplate.opsForValue().get(ChatMemoryKeys.data(memoryId)));
            assertEquals(0L, jdbc.queryForObject("select count(*) from chat_session where memory_id = ?", Long.class, memoryId));
        } finally {
            redisTemplate.delete(List.of(ChatMemoryKeys.data(memoryId), ChatMemoryKeys.ttl(memoryId)));
            jdbc.update("delete from chat_memory where memory_id = ?", memoryId);
            jdbc.update("delete from chat_session where memory_id = ?", memoryId);
        }
    }

    /** 临时会话只存 Redis 一小时，不落库 */
    @Test
    void guestMemoryStaysInRedisForOneHourAndSkipsDatabase() throws Exception {
        String memoryId = "guest-" + UUID.randomUUID();
        try {
            mockMvc.perform(post("/api/chat/guest")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"message\":\"  \",\"memoryId\":\"" + memoryId + "\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false));
            mockMvc.perform(get("/api/chat/guest/not-a-guest/messages"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false));

            chatMemoryStore.updateMessages(memoryId, List.of(UserMessage.from("临时"), AiMessage.from("好")));
            mockMvc.perform(get("/api/chat/guest/" + memoryId + "/messages"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data[0].role").value("user"))
                    .andExpect(jsonPath("$.data[0].text").value("临时"))
                    .andExpect(jsonPath("$.data[1].text").value("好"));

            Long ttl = redisTemplate.getExpire(ChatMemoryKeys.guest(memoryId));
            assertNotNull(ttl);
            assertTrue(ttl > 3500 && ttl <= 3600);
            assertNull(redisTemplate.opsForValue().get(ChatMemoryKeys.data(memoryId)));
            chatMemoryStore.persistIfIdle(memoryId);
            assertEquals(0L, jdbc.queryForObject("select count(*) from chat_memory where memory_id = ?", Long.class, memoryId));
            assertEquals(0L, jdbc.queryForObject("select count(*) from chat_session where memory_id = ?", Long.class, memoryId));
            assertNotNull(redisTemplate.opsForValue().get(ChatMemoryKeys.guest(memoryId)));
        } finally {
            redisTemplate.delete(ChatMemoryKeys.guest(memoryId));
            jdbc.update("delete from chat_memory where memory_id = ?", memoryId);
            jdbc.update("delete from chat_session where memory_id = ?", memoryId);
        }
    }

    /** 用管理员账号登录并返回 token */
    private String login() throws Exception {
        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userName\":\"admin\",\"password\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(login.getResponse().getContentAsString(), "$.data.token");
    }
}
