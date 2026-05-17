package com.example.aitest.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.aitest.entity.ChatHistory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 对话历史 Mapper
 */
@Mapper
public interface ChatHistoryMapper extends BaseMapper<ChatHistory> {

    /**
     * 查询会话最近的N条消息
     */
    @Select("SELECT * FROM chat_history WHERE session_id = #{sessionId} AND deleted = 0 ORDER BY created_at DESC LIMIT #{limit}")
    List<ChatHistory> selectRecentBySessionId(@Param("sessionId") String sessionId, @Param("limit") int limit);

    /**
     * 查询会话的所有消息（按时间正序）
     */
    @Select("SELECT * FROM chat_history WHERE session_id = #{sessionId} AND deleted = 0 ORDER BY created_at ASC")
    List<ChatHistory> selectBySessionId(@Param("sessionId") String sessionId);
}
