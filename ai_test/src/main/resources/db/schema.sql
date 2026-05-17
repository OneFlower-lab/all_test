-- ============================================
-- FinMind AI 投研系统数据库设计
-- 数据库: ai_test
-- 字符集: utf8mb4
-- ============================================

CREATE DATABASE IF NOT EXISTS ai_test
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE ai_test;

-- ============================================
-- 1. 对话历史表 (chat_history)
-- 用途: 持久化存储用户与AI的对话记录
-- ============================================
CREATE TABLE IF NOT EXISTS chat_history (
    id              BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    session_id      VARCHAR(64) NOT NULL COMMENT '会话ID，用于隔离不同用户的对话',
    user_id         VARCHAR(64) DEFAULT NULL COMMENT '用户ID（可选，用于关联注册用户）',
    role            VARCHAR(20) NOT NULL COMMENT '消息角色: user(用户), assistant(AI), system(系统)',
    content         TEXT NOT NULL COMMENT '消息内容',
    agent_name      VARCHAR(50) DEFAULT NULL COMMENT '产生该消息的Agent名称（如ResearchAgent, DataAgent）',
    message_type    VARCHAR(20) DEFAULT 'text' COMMENT '消息类型: text(文本), tool_call(工具调用), tool_result(工具结果)',
    tool_name       VARCHAR(100) DEFAULT NULL COMMENT '调用的工具名称（如果是工具调用消息）',
    tokens_used     INT DEFAULT NULL COMMENT '该消息消耗的token数',
    model_name      VARCHAR(50) DEFAULT NULL COMMENT '使用的模型名称',
    latency_ms      INT DEFAULT NULL COMMENT '响应延迟（毫秒）',
    ip_address      VARCHAR(50) DEFAULT NULL COMMENT '用户IP地址',
    user_agent      VARCHAR(500) DEFAULT NULL COMMENT '用户浏览器UA',
    is_success      TINYINT DEFAULT 1 COMMENT '是否成功: 1成功, 0失败',
    error_message   TEXT DEFAULT NULL COMMENT '错误信息（如果失败）',
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted         TINYINT DEFAULT 0 COMMENT '逻辑删除: 0未删除, 1已删除',

    INDEX idx_session_id (session_id),
    INDEX idx_user_id (user_id),
    INDEX idx_created_at (created_at),
    INDEX idx_session_time (session_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='对话历史表';


-- ============================================
-- 2. 会话信息表 (chat_session)
-- 用途: 管理对话会话的元数据
-- ============================================
CREATE TABLE IF NOT EXISTS chat_session (
    id              BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    session_id      VARCHAR(64) NOT NULL UNIQUE COMMENT '会话ID',
    user_id         VARCHAR(64) DEFAULT NULL COMMENT '用户ID',
    title           VARCHAR(200) DEFAULT NULL COMMENT '会话标题（可由AI自动生成）',
    status          VARCHAR(20) DEFAULT 'active' COMMENT '状态: active(活跃), archived(归档), deleted(删除)',
    message_count   INT DEFAULT 0 COMMENT '消息总数',
    total_tokens    INT DEFAULT 0 COMMENT '总消耗token数',
    last_message_at DATETIME DEFAULT NULL COMMENT '最后一条消息时间',
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted         TINYINT DEFAULT 0 COMMENT '逻辑删除标记',

    INDEX idx_user_id (user_id),
    INDEX idx_status (status),
    INDEX idx_last_message (last_message_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='会话信息表';


-- ============================================
-- 3. 文档元数据表 (document)
-- 用途: 存储上传文档的元信息
-- ============================================
CREATE TABLE IF NOT EXISTS document (
    id              BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    doc_id          VARCHAR(64) NOT NULL UNIQUE COMMENT '文档唯一ID',
    file_name       VARCHAR(255) NOT NULL COMMENT '原始文件名',
    file_type       VARCHAR(50) NOT NULL COMMENT '文件类型: pdf, word, txt, md',
    file_size       BIGINT NOT NULL COMMENT '文件大小（字节）',
    file_path       VARCHAR(500) NOT NULL COMMENT '文件存储路径',
    file_hash       VARCHAR(64) DEFAULT NULL COMMENT '文件MD5哈希（用于去重）',
    title           VARCHAR(500) DEFAULT NULL COMMENT '文档标题',
    summary         TEXT DEFAULT NULL COMMENT '文档摘要（可由AI自动生成）',
    source_type     VARCHAR(50) DEFAULT 'upload' COMMENT '来源: upload(用户上传), crawl(爬虫抓取), api(API导入)',
    source_url      VARCHAR(1000) DEFAULT NULL COMMENT '来源URL（如果是爬取或API导入）',
    category        VARCHAR(100) DEFAULT NULL COMMENT '文档分类',
    tags            VARCHAR(500) DEFAULT NULL COMMENT '标签（逗号分隔）',
    chunk_count     INT DEFAULT 0 COMMENT '分块数量',
    vectorized      TINYINT DEFAULT 0 COMMENT '是否已向量化: 0否, 1是',
    vector_store_id VARCHAR(100) DEFAULT NULL COMMENT '向量存储中的ID',
    status          VARCHAR(20) DEFAULT 'processing' COMMENT '状态: processing(处理中), completed(完成), failed(失败)',
    error_message   TEXT DEFAULT NULL COMMENT '处理错误信息',
    uploaded_by     VARCHAR(64) DEFAULT NULL COMMENT '上传者ID',
    uploaded_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
    processed_at    DATETIME DEFAULT NULL COMMENT '处理完成时间',
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted         TINYINT DEFAULT 0 COMMENT '逻辑删除标记',

    INDEX idx_doc_id (doc_id),
    INDEX idx_file_hash (file_hash),
    INDEX idx_category (category),
    INDEX idx_status (status),
    INDEX idx_vectorized (vectorized),
    INDEX idx_uploaded_by (uploaded_by),
    FULLTEXT INDEX ft_title_summary (title, summary)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文档元数据表';


-- ============================================
-- 4. 文档分块表 (document_chunk)
-- 用途: 存储文档分块后的文本片段
-- ============================================
CREATE TABLE IF NOT EXISTS document_chunk (
    id              BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    chunk_id        VARCHAR(64) NOT NULL UNIQUE COMMENT '分块唯一ID',
    doc_id          VARCHAR(64) NOT NULL COMMENT '所属文档ID',
    chunk_index     INT NOT NULL COMMENT '分块序号',
    content         TEXT NOT NULL COMMENT '分块文本内容',
    content_length  INT NOT NULL COMMENT '内容长度（字符数）',
    vector_id       VARCHAR(100) DEFAULT NULL COMMENT '向量存储中的ID',
    vectorized      TINYINT DEFAULT 0 COMMENT '是否已向量化',
    metadata        JSON DEFAULT NULL COMMENT '额外元数据（如页码、章节等）',
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted         TINYINT DEFAULT 0 COMMENT '逻辑删除标记',

    INDEX idx_doc_id (doc_id),
    INDEX idx_chunk_index (doc_id, chunk_index),
    INDEX idx_vectorized (vectorized),
    FULLTEXT INDEX ft_content (content)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文档分块表';


-- ============================================
-- 5. 知识库表 (knowledge_base)
-- 用途: 管理知识库分类
-- ============================================
CREATE TABLE IF NOT EXISTS knowledge_base (
    id              BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    kb_id           VARCHAR(64) NOT NULL UNIQUE COMMENT '知识库ID',
    name            VARCHAR(200) NOT NULL COMMENT '知识库名称',
    description     TEXT DEFAULT NULL COMMENT '描述',
    doc_count       INT DEFAULT 0 COMMENT '文档数量',
    status          VARCHAR(20) DEFAULT 'active' COMMENT '状态',
    created_by      VARCHAR(64) DEFAULT NULL COMMENT '创建者',
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted         TINYINT DEFAULT 0 COMMENT '逻辑删除标记',

    INDEX idx_kb_id (kb_id),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='知识库表';


-- ============================================
-- 6. 工具调用日志表 (tool_call_log)
-- 用途: 记录AI工具调用的审计日志
-- ============================================
CREATE TABLE IF NOT EXISTS tool_call_log (
    id              BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    session_id      VARCHAR(64) NOT NULL COMMENT '会话ID',
    message_id      BIGINT DEFAULT NULL COMMENT '关联的消息ID',
    tool_name       VARCHAR(100) NOT NULL COMMENT '工具名称',
    tool_input      TEXT DEFAULT NULL COMMENT '工具输入参数（JSON）',
    tool_output     TEXT DEFAULT NULL COMMENT '工具输出结果',
    latency_ms      INT DEFAULT NULL COMMENT '调用耗时（毫秒）',
    is_success      TINYINT DEFAULT 1 COMMENT '是否成功',
    error_message   TEXT DEFAULT NULL COMMENT '错误信息',
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    deleted         TINYINT DEFAULT 0 COMMENT '逻辑删除标记',

    INDEX idx_session_id (session_id),
    INDEX idx_tool_name (tool_name),
    INDEX idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='工具调用日志表';


-- ============================================
-- 7. 用户反馈表 (user_feedback)
-- 用途: 收集用户对AI回答的反馈（点赞/点踩）
-- ============================================
CREATE TABLE IF NOT EXISTS user_feedback (
    id              BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    message_id      BIGINT NOT NULL COMMENT '关联的消息ID',
    session_id      VARCHAR(64) NOT NULL COMMENT '会话ID',
    feedback_type   VARCHAR(20) NOT NULL COMMENT '反馈类型: like(点赞), dislike(点踩), report(举报)',
    reason          VARCHAR(200) DEFAULT NULL COMMENT '反馈原因/备注',
    user_comment    TEXT DEFAULT NULL COMMENT '用户补充评论',
    created_by      VARCHAR(64) DEFAULT NULL COMMENT '反馈用户ID',
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    deleted         TINYINT DEFAULT 0 COMMENT '逻辑删除标记',

    INDEX idx_message_id (message_id),
    INDEX idx_session_id (session_id),
    INDEX idx_feedback_type (feedback_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户反馈表';


-- ============================================
-- 初始化数据
-- ============================================

-- 插入默认知识库
INSERT INTO knowledge_base (kb_id, name, description, status, created_by)
VALUES ('default', '默认知识库', '系统默认知识库，存放通用文档', 'active', 'system')
ON DUPLICATE KEY UPDATE updated_at = CURRENT_TIMESTAMP;

-- 插入示例文档（可选）
-- INSERT INTO document (doc_id, file_name, file_type, file_size, file_path, title, category, status, vectorized)
-- VALUES ('doc_001', 'example.pdf', 'pdf', 1024000, '/uploads/example.pdf', '示例文档', '研报', 'completed', 1)
-- ON DUPLICATE KEY UPDATE updated_at = CURRENT_TIMESTAMP;
