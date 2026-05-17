package com.example.aitest.service;

import com.example.aitest.entity.ChatHistory;
import com.example.aitest.model.ChatMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 对话记忆服务 - 管理用户的多轮对话上下文
 * 使用 Redis + MySQL 双写策略
 */
@Service
@RequiredArgsConstructor
public class MemoryService {

    private final IChatHistoryService chatHistoryService;

    private static final int MAX_HISTORY_SIZE = 20;

    /**
     * 添加一条消息到对话历史
     */
    public void addMessage(String sessionId, String role, String content) {
        chatHistoryService.addMessage(sessionId, role, content);
    }

    /**
     * 获取对话历史（转换为前端需要的格式）
     */
    public List<ChatMessage> getHistory(String sessionId) {
        List<ChatHistory> histories = chatHistoryService.getHistory(sessionId);
        return histories.stream()
                .map(h -> ChatMessage.builder()
                        .role(h.getRole())
                        .content(h.getContent())
                        .timestamp(h.getCreatedAt())
                        .build())
                .collect(Collectors.toList());
    }

    /**
     * 清除对话历史
     */
    public void clearHistory(String sessionId) {
        chatHistoryService.clearHistory(sessionId);
    }
}
