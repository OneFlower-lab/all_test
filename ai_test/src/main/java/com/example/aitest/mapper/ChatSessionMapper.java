package com.example.aitest.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.aitest.entity.ChatSession;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 会话信息 Mapper
 */
@Mapper
public interface ChatSessionMapper extends BaseMapper<ChatSession> {

    /**
     * 查询用户的所有活跃会话
     */
    @Select("SELECT * FROM chat_session WHERE user_id = #{userId} AND status = 'active' AND deleted = 0 ORDER BY last_message_at DESC")
    List<ChatSession> selectActiveByUserId(@Param("userId") String userId);
}
