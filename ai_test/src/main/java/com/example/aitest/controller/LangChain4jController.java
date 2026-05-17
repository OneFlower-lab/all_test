package com.example.aitest.controller;

import dev.langchain4j.model.chat.ChatLanguageModel;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

@Tag(name = "LangChain4j 基础对话", description = "基于LangChain4j ChatLanguageModel的基础对话接口，用于验证LangChain4j框架连通性")
@RestController
@RequestMapping("/api/langchain4j")
public class LangChain4jController {

    private final ChatLanguageModel chatLanguageModel;

    public LangChain4jController(ChatLanguageModel chatLanguageModel) {
        this.chatLanguageModel = chatLanguageModel;
    }

    @Operation(summary = "LangChain4j 聊天", description = "直接调用LangChain4j ChatLanguageModel与DeepSeek大模型对话，不绑定任何工具，纯LLM问答")
    @GetMapping("/chat")
    public String chat(
            @Parameter(description = "用户消息内容") @RequestParam(defaultValue = "你好，请介绍一下你自己") String message) {
        return chatLanguageModel.generate(message);
    }
}
