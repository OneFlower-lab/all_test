package com.example.aitest.service;

import com.example.aitest.agent.DataAgent;
import com.example.aitest.agent.ReportAgent;
import com.example.aitest.agent.ResearchAgent;
import com.example.aitest.model.AgentResult;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 编排服务 - 协调多个Agent协作完成投研分析任务
 * 当前为简单顺序编排，后续会替换为 LangGraph4j 状态机
 */
@Service
public class OrchestratorService {

    private final ResearchAgent researchAgent;
    private final DataAgent dataAgent;
    private final ReportAgent reportAgent;

    public OrchestratorService(ResearchAgent researchAgent, DataAgent dataAgent, ReportAgent reportAgent) {
        this.researchAgent = researchAgent;
        this.dataAgent = dataAgent;
        this.reportAgent = reportAgent;
    }

    /**
     * 执行完整的投研分析流程
     * 流程：Research Agent 检索 → Data Agent 分析 → Report Agent 生成报告
     */
    public AgentResult executeAnalysis(String query) {
        List<AgentResult> results = new ArrayList<>();

        // Step 1: Research Agent 检索相关研报和新闻
        AgentResult researchResult = researchAgent.analyze("请检索与以下问题相关的研报和新闻观点：" + query);
        results.add(researchResult);

        // Step 2: Data Agent 分析数据
        AgentResult dataResult = dataAgent.analyze("请对以下问题进行数据分析：" + query);
        results.add(dataResult);

        // Step 3: Report Agent 汇总生成报告
        AgentResult reportResult = reportAgent.generateReport(results);
        return reportResult;
    }
}
