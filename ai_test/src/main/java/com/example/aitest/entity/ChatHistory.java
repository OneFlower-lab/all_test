package com.example.aitest.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 对话历史实体
 * 对应表: chat_history
 */
@Data
@TableName("chat_history")
public class ChatHistory {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 会话ID */
    private String sessionId;

    /** 用户ID */
    private String userId;

    /** 消息角色: user, assistant, system */
    private String role;

    /** 消息内容 */
    private String content;

    /** 产生消息的Agent名称 */
    private String agentName;

    /** 消息类型: text, tool_call, tool_result */
    private String messageType;

    /** 调用的工具名称 */
    private String toolName;

    /** 消耗的token数 */
    private Integer tokensUsed;

    /** 使用的模型名称 */
    private String modelName;

    /** 响应延迟（毫秒） */
    private Integer latencyMs;

    /** 用户IP */
    private String ipAddress;

    /** 浏览器UA */
    private String userAgent;

    /** 是否成功: 1成功, 0失败 */
    private Integer isSuccess;

    /** 错误信息 */
    private String errorMessage;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;

    /** 逻辑删除 */
    @TableLogic
    private Integer deleted;
}
