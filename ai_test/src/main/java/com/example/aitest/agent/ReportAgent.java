package com.example.aitest.agent;

import com.example.aitest.model.AgentResult;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 报告生成Agent - 汇总其他Agent的分析结果，生成结构化投研报告
 */
@Component
public class ReportAgent {

    private final ChatClient chatClient;

    public ReportAgent(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder
                .defaultSystem("你是一个专业的投研报告撰写专家，擅长将分析结果整合为结构化的投研报告。")
                .build();
    }

    public AgentResult generateReport(List<AgentResult> agentResults) {
        try {
            StringBuilder context = new StringBuilder();
            context.append("请根据以下分析结果，生成一份结构化的投研报告：\n\n");
            for (AgentResult result : agentResults) {
                if (result.isSuccess()) {
                    context.append("【").append(result.getAgentName()).append("的分析】\n");
                    context.append(result.getContent()).append("\n\n");
                }
            }
            context.append("请输出包含以下部分的报告：摘要、基本面分析、技术面分析、风险提示、投资建议。");

            String result = chatClient.prompt()
                    .user(context.toString())
                    .call()
                    .content();

            return AgentResult.builder()
                    .agentName("ReportAgent")
                    .content(result)
                    .success(true)
                    .build();
        } catch (Exception e) {
            return AgentResult.builder()
                    .agentName("ReportAgent")
                    .success(false)
                    .errorMessage(e.getMessage())
                    .build();
        }
    }
}
