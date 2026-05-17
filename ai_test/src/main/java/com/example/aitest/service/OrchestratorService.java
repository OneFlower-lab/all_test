package com.example.aitest.service;

import com.example.aitest.agent.DataAgent;
import com.example.aitest.agent.ReportAgent;
import com.example.aitest.agent.ResearchAgent;
import com.example.aitest.model.AgentResult;
import lombok.extern.slf4j.Slf4j;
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
@Slf4j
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
            log.info("╔═══════════════════════════════════════════════════════════════");
            log.info("║ [OrchestratorService] 开始执行投研分析流程");
            log.info("║ 用户问题: {}", query);
            log.info("╚═══════════════════════════════════════════════════════════════");

            // Step 1: 并行调用 ResearchAgent 和 DataAgent
            log.info("  → [Step 1] 并行启动 ResearchAgent 和 DataAgent");
            log.info("    ├─ ResearchAgent: 检索研报和新闻观点");
            log.info("    └─ DataAgent: 进行数据分析");

            long step1Start = System.currentTimeMillis();

            Future<AgentResult> researchFuture = executorService.submit(() -> {
                log.info("    ├─ [ResearchAgent] 开始执行");
                AgentResult result = researchAgent.analyze("请检索与以下问题相关的研报和新闻观点：" + query);
                log.info("    ├─ [ResearchAgent] 执行完成: {}", result.isSuccess() ? "成功" : "失败");
                return result;
            });

            Future<AgentResult> dataFuture = executorService.submit(() -> {
                log.info("    └─ [DataAgent] 开始执行");
                AgentResult result = dataAgent.analyze("请对以下问题进行数据分析：" + query);
                log.info("    └─ [DataAgent] 执行完成: {}", result.isSuccess() ? "成功" : "失败");
                return result;
            });

            // Step 2: 等待两个任务完成（超时时间 120 秒）
            log.info("  → [Step 2] 等待两个 Agent 完成（超时: 120秒）");
            AgentResult researchResult = researchFuture.get(120, TimeUnit.SECONDS);
            AgentResult dataResult = dataFuture.get(120, TimeUnit.SECONDS);

            long step1Duration = System.currentTimeMillis() - step1Start;
            log.info("  ✓ 两个 Agent 并行执行完成，耗时: {} ms", step1Duration);

            List<AgentResult> results = new ArrayList<>();
            results.add(researchResult);
            results.add(dataResult);

            // Step 3: Report Agent 汇总生成报告
            log.info("  → [Step 3] 启动 ReportAgent 汇总生成报告");
            long step3Start = System.currentTimeMillis();

            AgentResult reportResult = reportAgent.generateReport(results);

            long step3Duration = System.currentTimeMillis() - step3Start;
            log.info("  ✓ ReportAgent 执行完成，耗时: {} ms", step3Duration);

            log.info("╔═══════════════════════════════════════════════════════════════");
            log.info("║ [OrchestratorService] 投研分析流程完成");
            log.info("║ 总耗时: {} ms", step1Duration + step3Duration);
            log.info("║ 结果: {}", reportResult.isSuccess() ? "成功" : "失败");
            log.info("╚═══════════════════════════════════════════════════════════════");

            return reportResult;
        } catch (TimeoutException e) {
            log.error("╔═══════════════════════════════════════════════════════════════");
            log.error("║ [OrchestratorService] 执行超时");
            log.error("║ 错误: {}", e.getMessage());
            log.error("╚═══════════════════════════════════════════════════════════════");
            return AgentResult.builder()
                    .agentName("OrchestratorService")
                    .success(false)
                    .errorMessage("执行超时（120秒）: " + e.getMessage())
                    .build();
        } catch (InterruptedException | ExecutionException e) {
            log.error("╔═══════════════════════════════════════════════════════════════");
            log.error("║ [OrchestratorService] 执行异常");
            log.error("║ 错误: {}", e.getMessage());
            log.error("╚═══════════════════════════════════════════════════════════════");
            return AgentResult.builder()
                    .agentName("OrchestratorService")
                    .success(false)
                    .errorMessage("执行异常: " + e.getMessage())
                    .build();
        }
    }
}

