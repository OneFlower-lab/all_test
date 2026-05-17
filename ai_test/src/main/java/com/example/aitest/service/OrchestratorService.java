package com.example.aitest.service;

import com.example.aitest.agent.DataAgent;
import com.example.aitest.agent.ReportAgent;
import com.example.aitest.agent.ResearchAgent;
import com.example.aitest.model.AgentResult;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * 编排服务 - 协调多个Agent协作完成投研分析任务
 * 当前为简单顺序编排，后续会替换为 LangGraph4j 状态机
 */
@Service
public class OrchestratorService {

    private final ResearchAgent researchAgent;
    private final DataAgent dataAgent;
    private final ReportAgent reportAgent;
    private final ExecutorService executorService = Executors.newFixedThreadPool(2);

    public OrchestratorService(ResearchAgent researchAgent, DataAgent dataAgent, ReportAgent reportAgent) {
        this.researchAgent = researchAgent;
        this.dataAgent = dataAgent;
        this.reportAgent = reportAgent;
    }

    /**
     * 执行完整的投研分析流程
     * 流程：Research Agent 和 Data Agent 并行执行 → Report Agent 生成报告
     * 优化：ResearchAgent 和 DataAgent 并行调用，减少总耗时
     */
    public AgentResult executeAnalysis(String query) {
        try {
            // 并行调用 ResearchAgent 和 DataAgent
            Future<AgentResult> researchFuture = executorService.submit(() ->
                researchAgent.analyze("请检索与以下问题相关的研报和新闻观点：" + query)
            );
            Future<AgentResult> dataFuture = executorService.submit(() ->
                dataAgent.analyze("请对以下问题进行数据分析：" + query)
            );

            // 等待两个任务完成（超时时间 120 秒）
            AgentResult researchResult = researchFuture.get(120, TimeUnit.SECONDS);
            AgentResult dataResult = dataFuture.get(120, TimeUnit.SECONDS);

            List<AgentResult> results = new ArrayList<>();
            results.add(researchResult);
            results.add(dataResult);

            // Step 3: Report Agent 汇总生成报告
            AgentResult reportResult = reportAgent.generateReport(results);
            return reportResult;
        } catch (TimeoutException e) {
            return AgentResult.builder()
                    .agentName("OrchestratorService")
                    .success(false)
                    .errorMessage("执行超时（120秒）: " + e.getMessage())
                    .build();
        } catch (InterruptedException | ExecutionException e) {
            return AgentResult.builder()
                    .agentName("OrchestratorService")
                    .success(false)
                    .errorMessage("执行异常: " + e.getMessage())
                    .build();
        }
    }
}
