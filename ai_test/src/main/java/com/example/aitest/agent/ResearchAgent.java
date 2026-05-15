package com.example.aitest.agent;

import com.example.aitest.model.AgentResult;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

/**
 * 研报检索Agent - 负责从知识库中检索研报、新闻，提取关键观点
 */
@Component
public class ResearchAgent {

    private final ChatClient chatClient;

    public ResearchAgent(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder
                .defaultSystem("你是一个专业的投研分析师，擅长从研报和新闻中提取关键信息和观点。")
                .build();
    }

    public AgentResult analyze(String query) {
        try {
            String result = chatClient.prompt()
                    .user(query)
                    .call()
                    .content();
            return AgentResult.builder()
                    .agentName("ResearchAgent")
                    .content(result)
                    .success(true)
                    .build();
        } catch (Exception e) {
            return AgentResult.builder()
                    .agentName("ResearchAgent")
                    .success(false)
                    .errorMessage(e.getMessage())
                    .build();
        }
    }
}
