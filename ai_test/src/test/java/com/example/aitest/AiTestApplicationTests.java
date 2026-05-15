package com.example.aitest;

import com.example.aitest.config.LangChain4jConfig;
import com.example.aitest.controller.LangChain4jController;
import com.example.aitest.controller.SpringAiController;
import dev.langchain4j.model.chat.ChatLanguageModel;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AiTestApplicationTests {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void contextLoads() {
        assertThat(applicationContext).isNotNull();
    }

    @Test
    void springAiControllerBeanExists() {
        assertThat(applicationContext.getBean(SpringAiController.class)).isNotNull();
    }

    @Test
    void langChain4jControllerBeanExists() {
        assertThat(applicationContext.getBean(LangChain4jController.class)).isNotNull();
    }

    @Test
    void chatLanguageModelBeanExists() {
        assertThat(applicationContext.getBean(ChatLanguageModel.class)).isNotNull();
    }

    @Test
    void langChain4jConfigBeanExists() {
        assertThat(applicationContext.getBean(LangChain4jConfig.class)).isNotNull();
    }

    @Test
    void springAiChatEndpointReturnsOk() throws Exception {
        mockMvc.perform(get("/api/spring-ai/chat")
                        .param("message", "hello"))
                .andExpect(status().isOk());
    }

    @Test
    void langChain4jChatEndpointReturnsOk() throws Exception {
        mockMvc.perform(get("/api/langchain4j/chat")
                        .param("message", "hello"))
                .andExpect(status().isOk());
    }

    @Test
    void springAiChatEndpointWithDefaultMessage() throws Exception {
        mockMvc.perform(get("/api/spring-ai/chat"))
                .andExpect(status().isOk());
    }

    @Test
    void langChain4jChatEndpointWithDefaultMessage() throws Exception {
        mockMvc.perform(get("/api/langchain4j/chat"))
                .andExpect(status().isOk());
    }
}
