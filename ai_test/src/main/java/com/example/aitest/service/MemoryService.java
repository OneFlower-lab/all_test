package com.example.aitest.service;

import com.example.aitest.model.ChatMessage;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 对话记忆服务 - 管理用户的多轮对话上下文
 * 当前使用内存存储，后续会替换为 Redis
 */
@Service
public class MemoryService {

    private static final int MAX_HISTORY_SIZE = 20;

    // sessionId -> 对话历史
    private final Map<String, List<ChatMessage>> memoryStore = new ConcurrentHashMap<>();

    /**
     * 添加一条消息到对话历史
     */
    public void addMessage(String sessionId, String role, String content) {
        List<ChatMessage> history = memoryStore.computeIfAbsent(sessionId, k -> new ArrayList<>());
        history.add(ChatMessage.builder()
                .role(role)
                .content(content)
                .timestamp(LocalDateTime.now())
                .build());
        // 滑动窗口：保留最近N条
        if (history.size() > MAX_HISTORY_SIZE) {
            history.remove(0);
        }
    }

    /**
     * 获取对话历史
     */
    public List<ChatMessage> getHistory(String sessionId) {
        return memoryStore.getOrDefault(sessionId, new ArrayList<>());
    }

    /**
     * 清除对话历史
     */
    public void clearHistory(String sessionId) {
        memoryStore.remove(sessionId);
    }
}
