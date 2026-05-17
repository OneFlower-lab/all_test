package com.example.aitest.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Spring AI 基础对话", description = "基于Spring AI ChatClient的基础对话接口，用于验证Spring AI框架连通性")
@RestController
@RequestMapping("/api/spring-ai")
public class SpringAiController {

    private final ChatClient chatClient;

    public SpringAiController(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }

    @Operation(summary = "Spring AI 聊天", description = "直接调用Spring AI ChatClient与DeepSeek大模型对话，不绑定任何工具，纯LLM问答")
    @GetMapping("/chat")
    public String chat(
            @Parameter(description = "用户消息内容") @RequestParam(defaultValue = "你好，请介绍一下你自己") String message) {
        return chatClient.prompt()
                .user(message)
                .call()
                .content();
    }
}
