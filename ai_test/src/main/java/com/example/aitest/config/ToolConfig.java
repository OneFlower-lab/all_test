package com.example.aitest.config;

import com.example.aitest.tool.NewsTool;
import com.example.aitest.tool.RagTool;
import com.example.aitest.tool.StockTool;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.function.FunctionToolCallback;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * 工具注册配置 - 将所有 Tool 注册为 Spring AI 的 ToolCallback
 * 这样大模型就能通过 Function Calling 自动调用这些工具
 */
@Configuration
public class ToolConfig {

    private final StockTool stockTool;
    private final NewsTool newsTool;
    private final RagTool ragTool;

    public ToolConfig(StockTool stockTool, NewsTool newsTool, RagTool ragTool) {
        this.stockTool = stockTool;
        this.newsTool = newsTool;
        this.ragTool = ragTool;
    }

    /**
     * 注册所有工具函数为 ToolCallback
     * 大模型会根据函数名和描述自动决定何时调用
     */
    @Bean
    public List<ToolCallback> finmindFunctions() {
        return List.of(
                // 股票工具
                FunctionToolCallback.builder("getRealtimePrice", stockTool.getRealtimePrice())
                        .description("获取指定股票的实时行情数据，包括当前价格、涨跌幅、成交量。输入股票代码如 600519（贵州茅台）")
                        .inputType(StockTool.RealtimePriceRequest.class)
                        .build(),

                FunctionToolCallback.builder("getHistoryKline", stockTool.getHistoryKline())
                        .description("获取指定股票的历史K线走势数据。输入股票代码和时间周期（如 '30天'、'3个月'、'1年'）")
                        .inputType(StockTool.HistoryKlineRequest.class)
                        .build(),

                FunctionToolCallback.builder("getFinancialData", stockTool.getFinancialData())
                        .description("获取指定股票的财务数据，包括营收、净利润、ROE、市盈率等指标。输入股票代码")
                        .inputType(StockTool.FinancialDataRequest.class)
                        .build(),

                // 新闻工具
                FunctionToolCallback.builder("searchNews", newsTool.searchNews())
                        .description("搜索与指定关键词相关的最新财经新闻。输入关键词如公司名称、行业名称")
                        .inputType(NewsTool.SearchNewsRequest.class)
                        .build(),

                FunctionToolCallback.builder("getIndustryNews", newsTool.getIndustryNews())
                        .description("获取指定行业的最新动态和趋势。输入行业名称如 '白酒'、'新能源'、'半导体'")
                        .inputType(NewsTool.IndustryNewsRequest.class)
                        .build(),

                // RAG检索工具
                FunctionToolCallback.builder("searchKnowledgeBase", ragTool.search())
                        .description("从知识库中语义检索相关文档片段。当需要查找研报、分析报告等专业文档时使用")
                        .inputType(RagTool.SearchRequest.class)
                        .build(),

                FunctionToolCallback.builder("searchReports", ragTool.searchReports())
                        .description("检索指定股票相关的研究报告摘要。输入股票代码")
                        .inputType(RagTool.SearchReportsRequest.class)
                        .build()
        );
    }
}
