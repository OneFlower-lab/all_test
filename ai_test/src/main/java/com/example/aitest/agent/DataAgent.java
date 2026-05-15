package com.example.aitest.agent;

import com.example.aitest.model.AgentResult;
import dev.langchain4j.model.chat.ChatLanguageModel;
import org.springframework.stereotype.Component;

/**
 * 数据分析Agent - 负责获取股票行情、财务数据，进行技术分析和基本面分析
 * 使用 LangChain4j 实现，与 ResearchAgent(Spring AI) 形成对比
 */
@Component
public class DataAgent {

    private final ChatLanguageModel chatLanguageModel;

    public DataAgent(ChatLanguageModel chatLanguageModel) {
        this.chatLanguageModel = chatLanguageModel;
    }

    public AgentResult analyze(String query) {
        try {
            String prompt = "你是一个专业的金融数据分析师，擅长股票技术分析和基本面分析。请分析以下问题：\n" + query;
            String result = chatLanguageModel.generate(prompt);
            return AgentResult.builder()
                    .agentName("DataAgent")
                    .content(result)
                    .success(true)
                    .build();
        } catch (Exception e) {
            return AgentResult.builder()
                    .agentName("DataAgent")
                    .success(false)
                    .errorMessage(e.getMessage())
                    .build();
        }
    }
}
