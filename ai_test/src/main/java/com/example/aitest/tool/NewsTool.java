package com.example.aitest.tool;

import org.springframework.stereotype.Component;

import java.util.function.Function;

/**
 * 新闻检索工具 - 检索与股票/行业相关的新闻
 * 通过 Spring AI Function Calling 机制注册，让大模型能自动调用
 */
@Component
public class NewsTool {

    public record SearchNewsRequest(String keyword) {}
    public record IndustryNewsRequest(String industry) {}

    /**
     * 搜索相关新闻
     */
    public Function<SearchNewsRequest, String> searchNews() {
        return request -> {
            String keyword = request.keyword();
            // TODO: 对接新闻API
            return String.format(
                    "关于【%s】的最新新闻：\n" +
                    "1. %s行业政策利好，市场预期向好，多项扶持政策落地\n" +
                    "2. 机构调研密集，多家券商给予买入评级\n" +
                    "3. 公司发布最新业绩预告，净利润同比增长超预期",
                    keyword, keyword);
        };
    }

    /**
     * 获取行业动态
     */
    public Function<IndustryNewsRequest, String> getIndustryNews() {
        return request -> {
            String industry = request.industry();
            // TODO: 对接新闻API
            return String.format(
                    "【%s】行业动态：\n" +
                    "1. 行业景气度持续上升，头部企业业绩超预期\n" +
                    "2. 政策面持续利好，行业集中度进一步提升\n" +
                    "3. 下游需求旺盛，产能利用率维持高位",
                    industry);
        };
    }
}
