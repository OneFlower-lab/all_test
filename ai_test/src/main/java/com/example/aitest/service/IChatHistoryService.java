package com.example.aitest.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.aitest.entity.ChatHistory;

import java.util.List;

/**
 * 对话历史服务接口
 */
public interface IChatHistoryService extends IService<ChatHistory> {

    /**
     * 添加一条消息
     */
    void addMessage(String sessionId, String role, String content);

    /**
     * 添加一条消息（带扩展信息）
     */
    void addMessage(String sessionId, String role, String content, String agentName, String modelName);

    /**
     * 获取会话完整历史
     */
    List<ChatHistory> getHistory(String sessionId);

    /**
     * 获取最近N条消息
     */
    List<ChatHistory> getRecentHistory(String sessionId, int limit);

    /**
     * 清除会话历史（仅清缓存，保留数据库）
     */
    void clearHistory(String sessionId);
}
