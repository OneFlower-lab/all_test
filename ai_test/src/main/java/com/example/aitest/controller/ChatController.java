package com.example.aitest.controller;

import com.example.aitest.model.AgentResult;
import com.example.aitest.service.MemoryService;
import com.example.aitest.service.OrchestratorService;
import org.springframework.web.bind.annotation.*;

/**
 * 统一聊天入口 - FinMind 智能投研分析的主接口
 */
@RestController
@RequestMapping("/api/finmind")
public class ChatController {

    private final OrchestratorService orchestratorService;
    private final MemoryService memoryService;

    public ChatController(OrchestratorService orchestratorService, MemoryService memoryService) {
        this.orchestratorService = orchestratorService;
        this.memoryService = memoryService;
    }

    /**
     * 投研分析接口 - 输入问题，多Agent协作生成投研报告
     * 示例：/api/finmind/analyze?query=分析贵州茅台近期走势
     */
    @GetMapping("/analyze")
    public AgentResult analyze(@RequestParam String query,
                               @RequestParam(defaultValue = "default") String sessionId) {
        // 记录用户消息
        memoryService.addMessage(sessionId, "user", query);

        // 执行多Agent协作分析
        AgentResult result = orchestratorService.executeAnalysis(query);

        // 记录AI回复
        if (result.isSuccess()) {
            memoryService.addMessage(sessionId, "assistant", result.getContent());
        }

        return result;
    }

    /**
     * 简单聊天接口 - 不走多Agent流程，直接对话
     */
    @GetMapping("/chat")
    public AgentResult chat(@RequestParam String query,
                            @RequestParam(defaultValue = "default") String sessionId) {
        memoryService.addMessage(sessionId, "user", query);

        // 暂时直接用 ResearchAgent 回答
        AgentResult result = orchestratorService.executeAnalysis(query);

        if (result.isSuccess()) {
            memoryService.addMessage(sessionId, "assistant", result.getContent());
        }
        return result;
    }

    /**
     * 获取对话历史
     */
    @GetMapping("/history")
    public Object getHistory(@RequestParam(defaultValue = "default") String sessionId) {
        return memoryService.getHistory(sessionId);
    }

    /**
     * 清除对话历史
     */
    @DeleteMapping("/history")
    public String clearHistory(@RequestParam(defaultValue = "default") String sessionId) {
        memoryService.clearHistory(sessionId);
        return "对话历史已清除";
    }
}
