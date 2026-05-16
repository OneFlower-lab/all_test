package com.example.aitest.tool;

import org.springframework.stereotype.Component;

import java.util.function.Function;

/**
 * 股票数据工具 - 查询实时行情、历史K线、财务数据
 * 通过 Spring AI Function Calling 机制注册，让大模型能自动调用
 */
@Component
public class StockTool {

    // ===== 请求/响应 Record（Spring AI Function Calling 需要明确的输入输出类型）=====

    public record RealtimePriceRequest(String stockCode) {}
    public record HistoryKlineRequest(String stockCode, String period) {}
    public record FinancialDataRequest(String stockCode) {}

    /**
     * 获取股票实时行情
     */
    public Function<RealtimePriceRequest, String> getRealtimePrice() {
        return request -> {
            String stockCode = request.stockCode();
            // TODO: 对接 Tushare/AKShare API
            return String.format("股票 %s 当前价格: 150.25, 涨跌幅: +2.3%%, 成交量: 5.2万手", stockCode);
        };
    }

    /**
     * 获取股票历史K线数据
     */
    public Function<HistoryKlineRequest, String> getHistoryKline() {
        return request -> {
            String stockCode = request.stockCode();
            String period = request.period();
            // TODO: 对接真实数据源
            return String.format("股票 %s 近%s走势: 整体呈上升趋势，均线多头排列，5日均线上穿10日均线形成金叉", stockCode, period);
        };
    }

    /**
     * 获取财务数据
     */
    public Function<FinancialDataRequest, String> getFinancialData() {
        return request -> {
            String stockCode = request.stockCode();
            // TODO: 对接真实数据源
            return String.format("股票 %s 财务数据: 营收同比+15%%, 净利润同比+12%%, ROE: 18.5%%, 市盈率: 25.3, 市净率: 6.8", stockCode);
        };
    }
}
