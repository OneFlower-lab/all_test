package com.example.aitest.controller;

import dev.langchain4j.model.chat.ChatLanguageModel;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/langchain4j")
public class LangChain4jController {

    private final ChatLanguageModel chatLanguageModel;

    public LangChain4jController(ChatLanguageModel chatLanguageModel) {
        this.chatLanguageModel = chatLanguageModel;
    }

    @GetMapping("/chat")
    public String chat(@RequestParam(defaultValue = "你好，请介绍一下你自己") String message) {
        return chatLanguageModel.generate(message);
    }
}
