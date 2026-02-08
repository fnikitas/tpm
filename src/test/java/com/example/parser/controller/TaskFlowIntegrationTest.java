package com.example.parser.controller;

// заметка потом причешу и сделаю аккуратнее
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.fail;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class TaskFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @LocalServerPort
    private int port;

    @Test
    void shouldCreateTaskAndReturnSnapshotsInAnswer() throws Exception {
        String url1 = "http://localhost:" + port + "/test-pages/1";
        String url2 = "http://localhost:" + port + "/test-pages/2";

        Map<String, Object> requestBody = Map.of(
                "urls", List.of(url1, url2),
                "force", false
        );

        MvcResult taskResult = mockMvc.perform(post("/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestBody)))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.jobId").exists())
                .andReturn();

        JsonNode taskJson = objectMapper.readTree(taskResult.getResponse().getContentAsString());
        UUID jobId = UUID.fromString(taskJson.get("jobId").asText());
        waitForCompletion(jobId);

        mockMvc.perform(get("/answer").param("size", "50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)));
    }

    private void waitForCompletion(UUID jobId) throws Exception {
        for (int i = 0; i < 60; i++) {
            MvcResult statusResult = mockMvc.perform(get("/tasks/{jobId}", jobId))
                    .andExpect(status().isOk())
                    .andReturn();

            JsonNode json = objectMapper.readTree(statusResult.getResponse().getContentAsString());
            String status = json.get("status").asText();
            if ("COMPLETED".equals(status)) {
                assertThat(json.get("success").asInt() + json.get("fail").asInt())
                        .isEqualTo(json.get("total").asInt());
                return;
            }
            Thread.sleep(250L);
        }
        fail("Задача не завершилась за ожидаемое время: " + jobId);
    }
}
