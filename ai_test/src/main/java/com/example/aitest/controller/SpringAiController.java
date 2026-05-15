package com.example.aitest.controller;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/spring-ai")
public class SpringAiController {

    private final ChatClient chatClient;

    public SpringAiController(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }

    @GetMapping("/chat")
    public String chat(@RequestParam(defaultValue = "你好，请介绍一下你自己,你现在的知识截至到什么时间呢？并且我想知道我现在使用的是你的哪个模型 是4V吗，你上网搜索一下 怎么使用你的最新模型？我是调用的你的api 是不是要让我去在配置文件中修改你的模型就行了") String message) {
        return chatClient.prompt()
                .user(message)
                .call()
                .content();
    }
}
