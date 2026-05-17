package com.example.aitest.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 会话信息实体
 * 对应表: chat_session
 */
@Data
@TableName("chat_session")
public class ChatSession {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 会话ID */
    private String sessionId;

    /** 用户ID */
    private String userId;

    /** 会话标题 */
    private String title;

    /** 状态: active, archived, deleted */
    private String status;

    /** 消息总数 */
    private Integer messageCount;

    /** 总消耗token数 */
    private Integer totalTokens;

    /** 最后一条消息时间 */
    private LocalDateTime lastMessageAt;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;

    /** 逻辑删除 */
    @TableLogic
    private Integer deleted;
}
