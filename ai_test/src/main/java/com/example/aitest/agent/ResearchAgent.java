package com.example.aitest.agent;

import com.example.aitest.model.AgentResult;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 研报检索Agent - 负责从知识库中检索研报、新闻，提取关键观点
 * 绑定了 Function Calling 工具，大模型会自动决定是否调用工具获取数据
 */
@Component
public class ResearchAgent {

    private final ChatClient chatClient;

    public ResearchAgent(ChatClient.Builder chatClientBuilder, List<ToolCallback> finmindFunctions) {
        this.chatClient = chatClientBuilder
                .defaultSystem("你是一个专业的投研分析师，擅长从研报和新闻中提取关键信息和观点。" +
                        "你可以使用工具来搜索新闻和检索知识库中的研报。" +
                        "请基于工具返回的真实数据进行分析，不要编造数据。")
                .defaultToolCallbacks(finmindFunctions.stream()
                        .filter(f -> f.getToolDefinition().name().equals("searchNews")
                                || f.getToolDefinition().name().equals("getIndustryNews")
                                || f.getToolDefinition().name().equals("searchKnowledgeBase")
                                || f.getToolDefinition().name().equals("searchReports"))
                        .toArray(ToolCallback[]::new))
                .build();
    }

    /**
     * 分析用户问题 - 大模型会自动判断是否需要调用工具
     */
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
