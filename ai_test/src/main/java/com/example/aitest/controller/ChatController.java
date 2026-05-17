package com.example.aitest.controller;

import com.example.aitest.model.AgentResult;
import com.example.aitest.service.MemoryService;
import com.example.aitest.service.OrchestratorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

@Slf4j
@Tag(name = "FinMind 智能投研", description = "多Agent协作投研分析主接口，包含分析、聊天、对话历史管理")
@RestController
@RequestMapping("/api/finmind")
public class ChatController {

    private final OrchestratorService orchestratorService;
    private final MemoryService memoryService;

    public ChatController(OrchestratorService orchestratorService, MemoryService memoryService) {
        this.orchestratorService = orchestratorService;
        this.memoryService = memoryService;
    }

    @Operation(summary = "投研分析", description = "输入问题，系统自动调度 ResearchAgent → DataAgent → ReportAgent 协作生成投研报告。Agent会通过Function Calling自动调用工具获取数据。")
    @GetMapping("/analyze")
    public AgentResult analyze(
            @Parameter(description = "分析问题，如：分析贵州茅台近期走势") @RequestParam String query,
            @Parameter(description = "会话ID，用于对话记忆隔离") @RequestParam(defaultValue = "default") String sessionId) {

        log.info("╔═══════════════════════════════════════════════════════════════");
        log.info("║ [ChatController] 收到投研分析请求");
        log.info("║ 会话ID: {}", sessionId);
        log.info("║ 用户问题: {}", query);
        log.info("╚═══════════════════════════════════════════════════════════════");

        memoryService.addMessage(sessionId, "user", query);
        log.info("  → 已保存用户消息到内存");

        log.info("  → 调用 OrchestratorService.executeAnalysis()");
        AgentResult result = orchestratorService.executeAnalysis(query);

        if (result.isSuccess()) {
            log.info("  ✓ 分析成功");
            memoryService.addMessage(sessionId, "assistant", result.getContent());
            log.info("  → 已保存 AI 回复到内存");
        } else {
            log.error("  ✗ 分析失败: {}", result.getErrorMessage());
        }

        log.info("╔═══════════════════════════════════════════════════════════════");
        log.info("║ [ChatController] 投研分析完成");
        log.info("║ 结果: {}", result.isSuccess() ? "成功" : "失败");
        log.info("╚═══════════════════════════════════════════════════════════════");

        return result;
    }

    @Operation(summary = "简单聊天", description = "不走完整多Agent流程的简单对话接口，当前暂时也走多Agent流程")
    @GetMapping("/chat")
    public AgentResult chat(
            @Parameter(description = "聊天内容") @RequestParam String query,
            @Parameter(description = "会话ID") @RequestParam(defaultValue = "default") String sessionId) {

        log.info("╔═══════════════════════════════════════════════════════════════");
        log.info("║ [ChatController] 收到聊天请求");
        log.info("║ 会话ID: {}", sessionId);
        log.info("║ 用户消息: {}", query);
        log.info("╚═══════════════════════════════════════════════════════════════");

        memoryService.addMessage(sessionId, "user", query);
        log.info("  → 已保存用户消息到内存");

        log.info("  → 调用 OrchestratorService.executeAnalysis()");
        AgentResult result = orchestratorService.executeAnalysis(query);

        if (result.isSuccess()) {
            log.info("  ✓ 聊天成功");
            memoryService.addMessage(sessionId, "assistant", result.getContent());
            log.info("  → 已保存 AI 回复到内存");
        } else {
            log.error("  ✗ 聊天失败: {}", result.getErrorMessage());
        }

        log.info("╔═══════════════════════════════════════════════════════════════");
        log.info("║ [ChatController] 聊天完成");
        log.info("║ 结果: {}", result.isSuccess() ? "成功" : "失败");
        log.info("╚═══════════════════════════════════════════════════════════════");

        return result;
    }

    @Operation(summary = "获取对话历史", description = "根据会话ID获取该会话的所有历史消息记录")
    @GetMapping("/history")
    public Object getHistory(
            @Parameter(description = "会话ID") @RequestParam(defaultValue = "default") String sessionId) {
        log.info("获取对话历史: {}", sessionId);
        return memoryService.getHistory(sessionId);
    }

    @Operation(summary = "清除对话历史", description = "清除指定会话的所有历史消息")
    @DeleteMapping("/history")
    public String clearHistory(
            @Parameter(description = "会话ID") @RequestParam(defaultValue = "default") String sessionId) {
        log.info("清除对话历史: {}", sessionId);
        memoryService.clearHistory(sessionId);
        return "对话历史已清除";
    }
}

