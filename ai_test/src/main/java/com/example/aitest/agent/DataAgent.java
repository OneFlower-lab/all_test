package com.example.aitest.agent;

import com.example.aitest.model.AgentResult;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.service.AiServices;
import org.springframework.stereotype.Component;

/**
 * 数据分析Agent - 负责获取股票行情、财务数据，进行技术分析和基本面分析
 * 使用 LangChain4j 的 @Tool 注解方式实现 Function Calling
 */
@Component
public class DataAgent {

    private final DataAnalystAssistant assistant;

    public DataAgent(ChatLanguageModel chatLanguageModel) {
        this.assistant = AiServices.builder(DataAnalystAssistant.class)
                .chatLanguageModel(chatLanguageModel)
                .chatMemory(MessageWindowChatMemory.withMaxMessages(10))
                .tools(new DataAgentTools())
                .build();
    }

    /**
     * 分析用户问题 - LangChain4j 会自动判断是否需要调用工具
     */
    public AgentResult analyze(String query) {
        try {
            String result = assistant.analyze(query);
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

    /**
     * LangChain4j AiService 接口 - 定义 Agent 的对话能力
     */
    interface DataAnalystAssistant {
        @dev.langchain4j.service.SystemMessage("你是一个专业的金融数据分析师，擅长股票技术分析和基本面分析。" +
                "你可以使用工具获取实时行情、历史K线和财务数据。" +
                "请基于工具返回的真实数据进行分析，不要编造数据。")
        String analyze(String query);
    }

    /**
     * DataAgent 专属工具集 - 使用 LangChain4j @Tool 注解
     */
    static class DataAgentTools {

        @Tool("获取指定股票的实时行情数据，包括当前价格、涨跌幅、成交量。输入股票代码如 600519")
        public String getRealtimePrice(@P("股票代码，如 600519") String stockCode) {
            // TODO: 对接 Tushare/AKShare API
            return String.format("股票 %s 当前价格: 150.25, 涨跌幅: +2.3%%, 成交量: 5.2万手", stockCode);
        }

        @Tool("获取指定股票的历史K线走势数据，用于技术分析。输入股票代码和时间周期")
        public String getHistoryKline(
                @P("股票代码，如 600519") String stockCode,
                @P("时间周期，如 '30天'、'3个月'、'1年'") String period) {
            // TODO: 对接真实数据源
            return String.format("股票 %s 近%s走势: 整体呈上升趋势，均线多头排列，5日均线上穿10日均线形成金叉，MACD金叉确认", stockCode, period);
        }

        @Tool("获取指定股票的财务数据，包括营收、净利润、ROE、市盈率等指标")
        public String getFinancialData(@P("股票代码，如 600519") String stockCode) {
            // TODO: 对接真实数据源
            return String.format("股票 %s 财务数据: 营收同比+15%%, 净利润同比+12%%, ROE: 18.5%%, 市盈率: 25.3, 市净率: 6.8, 资产负债率: 28%%", stockCode);
        }
    }
}
