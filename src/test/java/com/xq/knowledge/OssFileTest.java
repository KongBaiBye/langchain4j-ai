package com.xq.knowledge;

import com.jayway.jsonpath.JsonPath;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** OSS 文件：上传、列表、下载与删除 */
@SpringBootTest
@AutoConfigureMockMvc
class OssFileTest {

    @Autowired
    private MockMvc mockMvc;

    /** 上传后可列表、下载，删除后不可再下 */
    @Test
    void uploadListDownloadAndDelete() throws Exception {
        String token = login();
        byte[] body = "oss-file".getBytes();
        MvcResult uploaded = mockMvc.perform(multipart("/api/system/oss")
                        .file(new MockMultipartFile("file", "note.txt", "text/plain", body))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.originalName").value("note.txt"))
                .andExpect(jsonPath("$.data.fileSuffix").value(".txt"))
                .andExpect(jsonPath("$.data.service").value("minio"))
                .andExpect(jsonPath("$.data.url").value(Matchers.containsString("/langchain4j-ai/")))
                .andReturn();
        String ossId = JsonPath.read(uploaded.getResponse().getContentAsString(), "$.data.ossId");

        mockMvc.perform(get("/api/system/oss").param("originalName", "note").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].ossId").value(ossId));

        mockMvc.perform(get("/api/system/oss/" + ossId + "/download").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(header().exists("Content-Disposition"))
                .andExpect(content().bytes(body));

        mockMvc.perform(delete("/api/system/oss/" + ossId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/system/oss/" + ossId + "/download").header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }

    /** 未登录不能看文件列表 */
    @Test
    void listRequiresLogin() throws Exception {
        mockMvc.perform(get("/api/system/oss"))
                .andExpect(status().isUnauthorized());
    }

    /** 用管理员账号登录并返回 token */
    private String login() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userName\":\"admin\",\"password\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.token");
    }
}
