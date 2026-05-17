package com.example.aitest.tool;

import com.example.aitest.service.StockDataService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * 股票数据工具 - 查询实时行情、历史K线、财务数据
 * 通过 Spring AI Function Calling 机制注册，让大模型能自动调用
 * 数据来源：Python FastAPI 微服务 → Tushare API
 */
@Slf4j
@Component
public class StockTool {

    private final StockDataService stockDataService;

    public StockTool(StockDataService stockDataService) {
        this.stockDataService = stockDataService;
    }

    // ===== 请求/响应 Record（Spring AI Function Calling 需要明确的输入输出类型）=====

    public record RealtimePriceRequest(String stockCode) {}
    public record HistoryKlineRequest(String stockCode, String period) {}
    public record FinancialDataRequest(String stockCode) {}

    /**
     * 获取股票实时行情
     * 调用 Python 微服务获取最新的日 K 线数据
     */
    public Function<RealtimePriceRequest, String> getRealtimePrice() {
        return request -> {
            try {
                log.info("╔═══════════════════════════════════════════════════════════════");
                log.info("║ [StockTool] 工具调用: getRealtimePrice");
                log.info("║ 输入参数: stockCode = {}", request.stockCode());
                log.info("╚═══════════════════════════════════════════════════════════════");

                String tsCode = convertStockCode(request.stockCode());
                log.info("  → 转换后的代码: {}", tsCode);
                log.info("  → 调用 StockDataService.getRealtimePrice()");

                Map<String, Object> priceData = stockDataService.getRealtimePrice(tsCode);

                if (priceData == null) {
                    log.warn("  ✗ 返回数据为空");
                    return String.format("无法获取股票 %s 的实时行情", request.stockCode());
                }

                // 格式化返回数据
                double close = ((Number) priceData.get("close")).doubleValue();
                double vol = ((Number) priceData.get("vol")).doubleValue();
                String tradeDate = (String) priceData.get("trade_date");

                log.info("  ✓ 获取实时行情成功");
                log.info("    - 收盘价: {}", close);
                log.info("    - 成交量: {}", vol);
                log.info("    - 交易日期: {}", tradeDate);

                // 计算涨跌幅（需要获取前一天的收盘价）
                log.info("  → 调用 StockDataService.getDailyKline() 计算涨跌幅");
                List<Map<String, Object>> klines = stockDataService.getDailyKline(tsCode, 2);
                double changePercent = 0;
                if (klines != null && klines.size() >= 2) {
                    double prevClose = ((Number) klines.get(1).get("close")).doubleValue();
                    changePercent = ((close - prevClose) / prevClose) * 100;
                    log.info("    - 前一日收盘价: {}", prevClose);
                    log.info("    - 涨跌幅: {}", String.format("%+.2f%%", changePercent));
                }

                String result = String.format(
                    "股票 %s 实时行情 (交易日期: %s):\n" +
                    "  当前价格: %.2f 元\n" +
                    "  涨跌幅: %+.2f%%\n" +
                    "  成交量: %.0f 手",
                    request.stockCode(), tradeDate, close, changePercent, vol
                );

                log.info("╔═══════════════════════════════════════════════════════════════");
                log.info("║ [StockTool] 工具返回结果");
                log.info("║ {}", result.replace("\n", "\n║ "));
                log.info("╚═══════════════════════════════════════════════════════════════");

                return result;
            } catch (Exception e) {
                log.error("╔═══════════════════════════════════════════════════════════════");
                log.error("║ [StockTool] 工具执行失败: getRealtimePrice");
                log.error("║ 错误: {}", e.getMessage());
                log.error("╚═══════════════════════════════════════════════════════════════");
                return String.format("获取股票 %s 的实时行情失败: %s", request.stockCode(), e.getMessage());
            }
        };
    }

    /**
     * 获取股票历史K线数据
     * 根据时间周期获取相应的 K 线数据
     */
    public Function<HistoryKlineRequest, String> getHistoryKline() {
        return request -> {
            try {
                log.info("╔═══════════════════════════════════════════════════════════════");
                log.info("║ [StockTool] 工具调用: getHistoryKline");
                log.info("║ 输入参数: stockCode = {}, period = {}", request.stockCode(), request.period());
                log.info("╚═══════════════════════════════════════════════════════════════");

                String tsCode = convertStockCode(request.stockCode());
                int limit = parsePeriod(request.period());
                log.info("  → 转换后的代码: {}", tsCode);
                log.info("  → 解析周期: {} → {} 天", request.period(), limit);
                log.info("  → 调用 StockDataService.getDailyKline()");

                List<Map<String, Object>> klines = stockDataService.getDailyKline(tsCode, limit);

                if (klines == null || klines.isEmpty()) {
                    log.warn("  ✗ 返回数据为空");
                    return String.format("无法获取股票 %s 的历史 K 线数据", request.stockCode());
                }

                log.info("  ✓ 获取 K 线数据成功，共 {} 条", klines.size());

                // 分析走势
                StringBuilder analysis = new StringBuilder();
                analysis.append(String.format("股票 %s 近 %s 走势分析:\n", request.stockCode(), request.period()));

                // 获取最新和最早的数据
                Map<String, Object> latest = klines.get(0);
                Map<String, Object> earliest = klines.get(klines.size() - 1);

                double latestClose = ((Number) latest.get("close")).doubleValue();
                double earliestClose = ((Number) earliest.get("close")).doubleValue();
                double changePercent = ((latestClose - earliestClose) / earliestClose) * 100;

                log.info("    - 最新收盘价: {}", latestClose);
                log.info("    - 最早收盘价: {}", earliestClose);
                log.info("    - 周期涨跌: {}", String.format("%+.2f%%", changePercent));

                analysis.append(String.format("  周期涨跌: %+.2f%%\n", changePercent));

                // 计算最高价和最低价
                double maxPrice = klines.stream()
                    .mapToDouble(k -> ((Number) k.get("high")).doubleValue())
                    .max()
                    .orElse(0);
                double minPrice = klines.stream()
                    .mapToDouble(k -> ((Number) k.get("low")).doubleValue())
                    .min()
                    .orElse(0);

                log.info("    - 周期最高: {}", maxPrice);
                log.info("    - 周期最低: {}", minPrice);

                analysis.append(String.format("  周期最高: %.2f 元\n", maxPrice));
                analysis.append(String.format("  周期最低: %.2f 元\n", minPrice));

                // 简单趋势判断
                String trend;
                if (changePercent > 5) {
                    trend = "强势上升 📈";
                } else if (changePercent > 0) {
                    trend = "温和上升 ↗";
                } else if (changePercent < -5) {
                    trend = "强势下跌 📉";
                } else if (changePercent < 0) {
                    trend = "温和下跌 ↘";
                } else {
                    trend = "震荡整理 ↔";
                }

                log.info("    - 趋势判断: {}", trend);
                analysis.append("  趋势: ").append(trend);

                String result = analysis.toString();
                log.info("╔═══════════════════════════════════════════════════════════════");
                log.info("║ [StockTool] 工具返回结果");
                log.info("║ {}", result.replace("\n", "\n║ "));
                log.info("╚═══════════════════════════════════════════════════════════════");

                return result;
            } catch (Exception e) {
                log.error("╔═══════════════════════════════════════════════════════════════");
                log.error("║ [StockTool] 工具执行失败: getHistoryKline");
                log.error("║ 错误: {}", e.getMessage());
                log.error("╚═══════════════════════════════════════════════════════════════");
                return String.format("获取股票 %s 的历史 K 线失败: %s", request.stockCode(), e.getMessage());
            }
        };
    }

    /**
     * 获取财务数据
     */
    public Function<FinancialDataRequest, String> getFinancialData() {
        return request -> {
            try {
                log.info("╔═══════════════════════════════════════════════════════════════");
                log.info("║ [StockTool] 工具调用: getFinancialData");
                log.info("║ 输入参数: stockCode = {}", request.stockCode());
                log.info("╚═══════════════════════════════════════════════════════════════");

                String tsCode = convertStockCode(request.stockCode());
                log.info("  → 转换后的代码: {}", tsCode);
                log.info("  → 调用 StockDataService.getFinancialData()");

                List<Map<String, Object>> financialData = stockDataService.getFinancialData(tsCode);

                if (financialData == null || financialData.isEmpty()) {
                    log.warn("  ✗ 返回数据为空");
                    return String.format("无法获取股票 %s 的财务数据", request.stockCode());
                }

                log.info("  ✓ 获取财务数据成功");

                Map<String, Object> latest = financialData.get(0);

                StringBuilder result = new StringBuilder();
                result.append(String.format("股票 %s 财务数据 (公告日期: %s):\n",
                    request.stockCode(), latest.get("ann_date")));

                if (latest.get("revenue") != null) {
                    double revenue = ((Number) latest.get("revenue")).doubleValue();
                    log.info("    - 营收: {} 亿元", revenue / 100000000);
                    result.append(String.format("  营收: %.2f 亿元\n", revenue / 100000000));
                }

                if (latest.get("profit") != null) {
                    double profit = ((Number) latest.get("profit")).doubleValue();
                    log.info("    - 净利润: {} 亿元", profit / 100000000);
                    result.append(String.format("  净利润: %.2f 亿元\n", profit / 100000000));
                }

                if (latest.get("roe") != null) {
                    double roe = ((Number) latest.get("roe")).doubleValue();
                    log.info("    - ROE: {}%", roe * 100);
                    result.append(String.format("  ROE: %.2f%%\n", roe * 100));
                }

                if (latest.get("pe") != null) {
                    double pe = ((Number) latest.get("pe")).doubleValue();
                    log.info("    - 市盈率: {}", pe);
                    result.append(String.format("  市盈率: %.2f\n", pe));
                }

                String resultStr = result.toString();
                log.info("╔═══════════════════════════════════════════════════════════════");
                log.info("║ [StockTool] 工具返回结果");
                log.info("║ {}", resultStr.replace("\n", "\n║ "));
                log.info("╚═══════════════════════════════════════════════════════════════");

                return resultStr;
            } catch (Exception e) {
                log.error("╔═══════════════════════════════════════════════════════════════");
                log.error("║ [StockTool] 工具执行失败: getFinancialData");
                log.error("║ 错误: {}", e.getMessage());
                log.error("╚═══════════════════════════════════════════════════════════════");
                return String.format("获取股票 %s 的财务数据失败: %s", request.stockCode(), e.getMessage());
            }
        };
    }

    // ===== 辅助方法 =====

    /**
     * 将股票代码转换为 Tushare 格式
     * 输入: 600519 或 600519.SH
     * 输出: 600519.SH
     */
    private String convertStockCode(String stockCode) {
        if (stockCode.contains(".")) {
            return stockCode;
        }

        // 根据代码前缀判断交易所
        if (stockCode.startsWith("6")) {
            return stockCode + ".SH";  // 上海交易所
        } else if (stockCode.startsWith("0") || stockCode.startsWith("3")) {
            return stockCode + ".SZ";  // 深圳交易所
        } else {
            return stockCode + ".SH";  // 默认上海
        }
    }

    /**
     * 解析时间周期为天数
     * 例如: "30天" → 30, "3个月" → 90, "1年" → 365
     */
    private int parsePeriod(String period) {
        if (period.contains("天")) {
            return Integer.parseInt(period.replaceAll("[^0-9]", ""));
        } else if (period.contains("周")) {
            int weeks = Integer.parseInt(period.replaceAll("[^0-9]", ""));
            return weeks * 7;
        } else if (period.contains("月")) {
            int months = Integer.parseInt(period.replaceAll("[^0-9]", ""));
            return months * 30;
        } else if (period.contains("年")) {
            int years = Integer.parseInt(period.replaceAll("[^0-9]", ""));
            return years * 365;
        }
        return 30;  // 默认 30 天
    }
}
