package com.example.aitest.config;

import com.example.aitest.tool.NewsTool;
import com.example.aitest.tool.RagTool;
import com.example.aitest.tool.StockTool;
import org.springframework.ai.model.function.FunctionCallback;
import org.springframework.ai.model.function.FunctionCallbackWrapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * 工具注册配置 - 将所有 Tool 注册为 Spring AI 的 FunctionCallback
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
     * 注册所有工具函数为 FunctionCallback
     * 大模型会根据函数名和描述自动决定何时调用
     */
    @Bean
    public List<FunctionCallback> finmindFunctions() {
        return List.of(
                // 股票工具
                FunctionCallbackWrapper.builder(stockTool.getRealtimePrice())
                        .withName("getRealtimePrice")
                        .withDescription("获取指定股票的实时行情数据，包括当前价格、涨跌幅、成交量。输入股票代码如 600519（贵州茅台）")
                        .withInputType(StockTool.RealtimePriceRequest.class)
                        .build(),

                FunctionCallbackWrapper.builder(stockTool.getHistoryKline())
                        .withName("getHistoryKline")
                        .withDescription("获取指定股票的历史K线走势数据。输入股票代码和时间周期（如 '30天'、'3个月'、'1年'）")
                        .withInputType(StockTool.HistoryKlineRequest.class)
                        .build(),

                FunctionCallbackWrapper.builder(stockTool.getFinancialData())
                        .withName("getFinancialData")
                        .withDescription("获取指定股票的财务数据，包括营收、净利润、ROE、市盈率等指标。输入股票代码")
                        .withInputType(StockTool.FinancialDataRequest.class)
                        .build(),

                // 新闻工具
                FunctionCallbackWrapper.builder(newsTool.searchNews())
                        .withName("searchNews")
                        .withDescription("搜索与指定关键词相关的最新财经新闻。输入关键词如公司名称、行业名称")
                        .withInputType(NewsTool.SearchNewsRequest.class)
                        .build(),

                FunctionCallbackWrapper.builder(newsTool.getIndustryNews())
                        .withName("getIndustryNews")
                        .withDescription("获取指定行业的最新动态和趋势。输入行业名称如 '白酒'、'新能源'、'半导体'")
                        .withInputType(NewsTool.IndustryNewsRequest.class)
                        .build(),

                // RAG检索工具
                FunctionCallbackWrapper.builder(ragTool.search())
                        .withName("searchKnowledgeBase")
                        .withDescription("从知识库中语义检索相关文档片段。当需要查找研报、分析报告等专业文档时使用")
                        .withInputType(RagTool.SearchRequest.class)
                        .build(),

                FunctionCallbackWrapper.builder(ragTool.searchReports())
                        .withName("searchReports")
                        .withDescription("检索指定股票相关的研究报告摘要。输入股票代码")
                        .withInputType(RagTool.SearchReportsRequest.class)
                        .build()
        );
    }
}
