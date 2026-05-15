package com.example.aitest.tool;

import org.springframework.stereotype.Component;

/**
 * 新闻检索工具 - 检索与股票/行业相关的新闻
 * 后续会注册为 MCP Tool，供 Agent 调用
 */
@Component
public class NewsTool {

    /**
     * 搜索相关新闻
     */
    public String searchNews(String keyword) {
        // TODO: 对接新闻API
        return String.format("关于【%s】的最新新闻：\n1. %s行业政策利好，市场预期向好\n2. 机构调研密集，多家券商给予买入评级", keyword, keyword);
    }

    /**
     * 获取行业动态
     */
    public String getIndustryNews(String industry) {
        // TODO: 对接新闻API
        return String.format("【%s】行业动态：行业景气度持续上升，头部企业业绩超预期", industry);
    }
}
