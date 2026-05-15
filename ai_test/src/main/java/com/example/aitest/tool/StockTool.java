package com.example.aitest.tool;

import org.springframework.stereotype.Component;

/**
 * 股票数据工具 - 查询实时行情、历史K线、财务数据
 * 后续会注册为 MCP Tool，供 Agent 调用
 */
@Component
public class StockTool {

    /**
     * 获取股票实时行情（模拟数据，后续对接真实API）
     */
    public String getRealtimePrice(String stockCode) {
        // TODO: 对接 Tushare/AKShare API
        return String.format("股票 %s 当前价格: 150.25, 涨跌幅: +2.3%%, 成交量: 5.2万手", stockCode);
    }

    /**
     * 获取股票历史K线数据
     */
    public String getHistoryKline(String stockCode, String period) {
        // TODO: 对接真实数据源
        return String.format("股票 %s 近%s走势: 整体呈上升趋势，均线多头排列", stockCode, period);
    }

    /**
     * 获取财务数据
     */
    public String getFinancialData(String stockCode) {
        // TODO: 对接真实数据源
        return String.format("股票 %s 财务数据: 营收同比+15%%, 净利润同比+12%%, ROE: 18.5%%, 市盈率: 25.3", stockCode);
    }
}
