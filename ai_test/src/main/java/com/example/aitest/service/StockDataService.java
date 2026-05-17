package com.example.aitest.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 股票数据服务 - 调用 Python FastAPI 微服务获取 Tushare 数据
 */
@Slf4j
@Service
public class StockDataService {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${python.service.url:http://localhost:8001}")
    private String pythonServiceUrl;

    public StockDataService(RestTemplate restTemplate, ObjectMapper objectMapper) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
    }

    // ===== 股票基础信息 =====

    /**
     * 获取股票列表
     */
    public List<Map<String, Object>> getStockList() {
        try {
            String url = pythonServiceUrl + "/api/stock/list";
            log.info("┌─────────────────────────────────────────────────────────────");
            log.info("│ [StockDataService] 调用 Python 服务");
            log.info("│ 接口: GET /api/stock/list");
            log.info("│ URL: {}", url);
            log.info("└─────────────────────────────────────────────────────────────");

            long startTime = System.currentTimeMillis();
            List<Map<String, Object>> result = restTemplate.getForObject(url, List.class);
            long duration = System.currentTimeMillis() - startTime;

            log.info("┌─────────────────────────────────────────────────────────────");
            log.info("│ [StockDataService] 获取股票列表成功");
            log.info("│ 返回条数: {}", result != null ? result.size() : 0);
            log.info("│ 耗时: {} ms", duration);
            log.info("└─────────────────────────────────────────────────────────────");
            return result;
        } catch (Exception e) {
            log.error("┌─────────────────────────────────────────────────────────────");
            log.error("│ [StockDataService] 获取股票列表失败");
            log.error("│ 错误: {}", e.getMessage());
            log.error("└─────────────────────────────────────────────────────────────");
            throw new RuntimeException("获取股票列表失败: " + e.getMessage());
        }
    }

    /**
     * 获取单个股票信息
     */
    public Map<String, Object> getStockInfo(String tsCode) {
        try {
            String url = pythonServiceUrl + "/api/stock/info/" + tsCode;
            log.info("┌─────────────────────────────────────────────────────────────");
            log.info("│ [StockDataService] 调用 Python 服务");
            log.info("│ 接口: GET /api/stock/info/{ts_code}");
            log.info("│ 股票代码: {}", tsCode);
            log.info("│ URL: {}", url);
            log.info("└─────────────────────────────────────────────────────────────");

            long startTime = System.currentTimeMillis();
            Map<String, Object> result = restTemplate.getForObject(url, Map.class);
            long duration = System.currentTimeMillis() - startTime;

            log.info("┌─────────────────────────────────────────────────────────────");
            log.info("│ [StockDataService] 获取股票信息成功");
            log.info("│ 股票代码: {}", tsCode);
            log.info("│ 股票名称: {}", result != null ? result.get("name") : "N/A");
            log.info("│ 耗时: {} ms", duration);
            log.info("└─────────────────────────────────────────────────────────────");
            return result;
        } catch (Exception e) {
            log.error("┌─────────────────────────────────────────────────────────────");
            log.error("│ [StockDataService] 获取股票信息失败");
            log.error("│ 股票代码: {}", tsCode);
            log.error("│ 错误: {}", e.getMessage());
            log.error("└─────────────────────────────────────────────────────────────");
            throw new RuntimeException("获取股票信息失败: " + e.getMessage());
        }
    }

    // ===== 日 K 线数据 =====

    /**
     * 获取日 K 线数据
     *
     * @param tsCode 股票代码，如 '600519.SH'
     * @param limit  最近 N 条记录
     */
    public List<Map<String, Object>> getDailyKline(String tsCode, int limit) {
        try {
            String url = pythonServiceUrl + "/api/kline/daily";
            log.info("┌─────────────────────────────────────────────────────────────");
            log.info("│ [StockDataService] 调用 Python 服务");
            log.info("│ 接口: POST /api/kline/daily");
            log.info("│ 股票代码: {}", tsCode);
            log.info("│ 记录数: {}", limit);
            log.info("│ URL: {}", url);
            log.info("└─────────────────────────────────────────────────────────────");

            Map<String, Object> request = new HashMap<>();
            request.put("ts_code", tsCode);
            request.put("limit", limit);

            long startTime = System.currentTimeMillis();
            List<Map<String, Object>> result = restTemplate.postForObject(url, request, List.class);
            long duration = System.currentTimeMillis() - startTime;

            log.info("┌─────────────────────────────────────────────────────────────");
            log.info("│ [StockDataService] 获取 K 线数据成功");
            log.info("│ 股票代码: {}", tsCode);
            log.info("│ 返回条数: {}", result != null ? result.size() : 0);
            log.info("│ 耗时: {} ms", duration);
            log.info("└─────────────────────────────────────────────────────────────");
            return result;
        } catch (Exception e) {
            log.error("┌─────────────────────────────────────────────────────────────");
            log.error("│ [StockDataService] 获取 K 线数据失败");
            log.error("│ 股票代码: {}", tsCode);
            log.error("│ 错误: {}", e.getMessage());
            log.error("└─────────────────────────────────────────────────────────────");
            throw new RuntimeException("获取 K 线数据失败: " + e.getMessage());
        }
    }

    /**
     * 获取日 K 线数据（指定日期范围）
     */
    public List<Map<String, Object>> getDailyKline(String tsCode, String startDate, String endDate) {
        try {
            String url = pythonServiceUrl + "/api/kline/daily";
            log.info("调用 Python 服务获取 K 线数据: {} ({} - {})", tsCode, startDate, endDate);

            Map<String, Object> request = new HashMap<>();
            request.put("ts_code", tsCode);
            request.put("start_date", startDate);
            request.put("end_date", endDate);

            List<Map<String, Object>> result = restTemplate.postForObject(url, request, List.class);
            log.info("获取 K 线数据成功，共 {} 条", result != null ? result.size() : 0);
            return result;
        } catch (Exception e) {
            log.error("获取 K 线数据失败: {}", tsCode, e);
            throw new RuntimeException("获取 K 线数据失败: " + e.getMessage());
        }
    }

    // ===== 财务数据 =====

    /**
     * 获取财务数据
     */
    public List<Map<String, Object>> getFinancialData(String tsCode) {
        try {
            String url = pythonServiceUrl + "/api/financial/data";
            log.info("┌─────────────────────────────────────────────────────────────");
            log.info("│ [StockDataService] 调用 Python 服务");
            log.info("│ 接口: POST /api/financial/data");
            log.info("│ 股票代码: {}", tsCode);
            log.info("│ URL: {}", url);
            log.info("└─────────────────────────────────────────────────────────────");

            Map<String, String> request = new HashMap<>();
            request.put("ts_code", tsCode);

            long startTime = System.currentTimeMillis();
            List<Map<String, Object>> result = restTemplate.postForObject(url, request, List.class);
            long duration = System.currentTimeMillis() - startTime;

            log.info("┌─────────────────────────────────────────────────────────────");
            log.info("│ [StockDataService] 获取财务数据成功");
            log.info("│ 股票代码: {}", tsCode);
            log.info("│ 返回条数: {}", result != null ? result.size() : 0);
            log.info("│ 耗时: {} ms", duration);
            log.info("└─────────────────────────────────────────────────────────────");
            return result;
        } catch (Exception e) {
            log.error("┌─────────────────────────────────────────────────────────────");
            log.error("│ [StockDataService] 获取财务数据失败");
            log.error("│ 股票代码: {}", tsCode);
            log.error("│ 错误: {}", e.getMessage());
            log.error("└─────────────────────────────────────────────────────────────");
            throw new RuntimeException("获取财务数据失败: " + e.getMessage());
        }
    }

    // ===== 实时行情 =====

    /**
     * 获取实时行情（最新一条日 K 线）
     */
    public Map<String, Object> getRealtimePrice(String tsCode) {
        try {
            String url = pythonServiceUrl + "/api/price/realtime";
            log.info("┌─────────────────────────────────────────────────────────────");
            log.info("│ [StockDataService] 调用 Python 服务");
            log.info("│ 接口: POST /api/price/realtime");
            log.info("│ 股票代码: {}", tsCode);
            log.info("│ URL: {}", url);
            log.info("└─────────────────────────────────────────────────────────────");

            Map<String, String> request = new HashMap<>();
            request.put("ts_code", tsCode);

            long startTime = System.currentTimeMillis();
            Map<String, Object> result = restTemplate.postForObject(url, request, Map.class);
            long duration = System.currentTimeMillis() - startTime;

            log.info("┌─────────────────────────────────────────────────────────────");
            log.info("│ [StockDataService] 获取实时行情成功");
            log.info("│ 股票代码: {}", tsCode);
            log.info("│ 收盘价: {}", result != null ? result.get("close") : "N/A");
            log.info("│ 成交量: {}", result != null ? result.get("vol") : "N/A");
            log.info("│ 耗时: {} ms", duration);
            log.info("└─────────────────────────────────────────────────────────────");
            return result;
        } catch (Exception e) {
            log.error("┌─────────────────────────────────────────────────────────────");
            log.error("│ [StockDataService] 获取实时行情失败");
            log.error("│ 股票代码: {}", tsCode);
            log.error("│ 错误: {}", e.getMessage());
            log.error("└─────────────────────────────────────────────────────────────");
            throw new RuntimeException("获取实时行情失败: " + e.getMessage());
        }
    }

    // ===== 新闻数据 =====

    /**
     * 获取股票相关新闻
     */
    public List<Map<String, Object>> getNews(String tsCode, int limit) {
        try {
            String url = pythonServiceUrl + "/api/news/" + tsCode + "?limit=" + limit;
            log.info("调用 Python 服务获取新闻: {}", tsCode);

            List<Map<String, Object>> result = restTemplate.getForObject(url, List.class);
            log.info("获取新闻成功，共 {} 条", result != null ? result.size() : 0);
            return result;
        } catch (Exception e) {
            log.error("获取新闻失败: {}", tsCode, e);
            throw new RuntimeException("获取新闻失败: " + e.getMessage());
        }
    }

    // ===== 技术指标 =====

    /**
     * 获取技术指标
     */
    public List<Map<String, Object>> getTechnicalIndicators(String tsCode, int limit) {
        try {
            String url = pythonServiceUrl + "/api/indicators/" + tsCode + "?limit=" + limit;
            log.info("调用 Python 服务获取技术指标: {}", tsCode);

            List<Map<String, Object>> result = restTemplate.getForObject(url, List.class);
            log.info("获取技术指标成功，共 {} 条", result != null ? result.size() : 0);
            return result;
        } catch (Exception e) {
            log.error("获取技术指标失败: {}", tsCode, e);
            throw new RuntimeException("获取技术指标失败: " + e.getMessage());
        }
    }
}
