package com.example.aitest.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.aitest.entity.ChatHistory;
import com.example.aitest.mapper.ChatHistoryMapper;
import com.example.aitest.service.IChatHistoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 对话历史服务实现
 * 双写策略：Redis（热数据）+ MySQL（持久化）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatHistoryServiceImpl extends ServiceImpl<ChatHistoryMapper, ChatHistory> implements IChatHistoryService {

    private final ChatHistoryMapper chatHistoryMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    private static final String REDIS_KEY_PREFIX = "chat:history:";
    private static final int REDIS_MAX_SIZE = 20;
    private static final Duration REDIS_TTL = Duration.ofDays(7);

    @Override
    public void addMessage(String sessionId, String role, String content) {
        addMessage(sessionId, role, content, null, null);
    }

    @Override
    public void addMessage(String sessionId, String role, String content, String agentName, String modelName) {
        // 1. 构建消息对象
        ChatHistory message = new ChatHistory();
        message.setSessionId(sessionId);
        message.setRole(role);
        message.setContent(content);
        message.setAgentName(agentName);
        message.setModelName(modelName);
        message.setIsSuccess(1);

        // 2. 写入Redis（热数据）
        String redisKey = REDIS_KEY_PREFIX + sessionId;
        redisTemplate.opsForList().rightPush(redisKey, message);
        redisTemplate.opsForList().trim(redisKey, -REDIS_MAX_SIZE, -1);
        redisTemplate.expire(redisKey, REDIS_TTL);

        // 3. 异步写入MySQL（持久化）
        asyncSaveToDb(message);
    }

    @Override
    public List<ChatHistory> getHistory(String sessionId) {
        // 1. 先查Redis
        String redisKey = REDIS_KEY_PREFIX + sessionId;
        List<Object> redisList = redisTemplate.opsForList().range(redisKey, 0, -1);

        if (redisList != null && !redisList.isEmpty()) {
            return redisList.stream()
                    .map(obj -> (ChatHistory) obj)
                    .collect(Collectors.toList());
        }

        // 2. Redis未命中，查MySQL并回填Redis
        List<ChatHistory> dbList = chatHistoryMapper.selectBySessionId(sessionId);
        if (!dbList.isEmpty()) {
            redisTemplate.opsForList().rightPushAll(redisKey, dbList.toArray());
            redisTemplate.expire(redisKey, REDIS_TTL);
        }
        return dbList;
    }

    @Override
    public List<ChatHistory> getRecentHistory(String sessionId, int limit) {
        // 优先从Redis取最近的
        String redisKey = REDIS_KEY_PREFIX + sessionId;
        List<Object> redisList = redisTemplate.opsForList().range(redisKey, -limit, -1);

        if (redisList != null && !redisList.isEmpty()) {
            return redisList.stream()
                    .map(obj -> (ChatHistory) obj)
                    .collect(Collectors.toList());
        }

        return chatHistoryMapper.selectRecentBySessionId(sessionId, limit);
    }

    @Override
    public void clearHistory(String sessionId) {
        // 删除Redis
        String redisKey = REDIS_KEY_PREFIX + sessionId;
        redisTemplate.delete(redisKey);

        // 逻辑删除MySQL（可选：物理删除或归档）
        // 这里选择保留数据，只清Redis缓存
        log.info("Cleared history cache for session: {}", sessionId);
    }

    /**
     * 异步保存到数据库
     */
    @Async("taskExecutor")
    public void asyncSaveToDb(ChatHistory message) {
        try {
            chatHistoryMapper.insert(message);
        } catch (Exception e) {
            log.error("Failed to save chat history to DB: {}", e.getMessage(), e);
        }
    }
}
