-- ============================================
-- FinMind AI 投研系统 - PostgreSQL + pgvector 版本
-- 数据库: ai_test
-- 扩展: pgvector
-- ============================================

-- 创建数据库
CREATE DATABASE ai_test WITH ENCODING = 'UTF8';

\c ai_test;

-- 启用 pgvector 扩展
CREATE EXTENSION IF NOT EXISTS vector;

-- ============================================
-- 1. 对话历史表 (chat_history)
-- ============================================
CREATE TABLE IF NOT EXISTS chat_history (
    id              BIGSERIAL PRIMARY KEY,
    session_id      VARCHAR(64) NOT NULL,
    user_id         VARCHAR(64) DEFAULT NULL,
    role            VARCHAR(20) NOT NULL,
    content         TEXT NOT NULL,
    agent_name      VARCHAR(50) DEFAULT NULL,
    message_type    VARCHAR(20) DEFAULT 'text',
    tool_name       VARCHAR(100) DEFAULT NULL,
    tokens_used     INT DEFAULT NULL,
    model_name      VARCHAR(50) DEFAULT NULL,
    latency_ms      INT DEFAULT NULL,
    ip_address      VARCHAR(50) DEFAULT NULL,
    user_agent      VARCHAR(500) DEFAULT NULL,
    is_success      SMALLINT DEFAULT 1,
    error_message   TEXT DEFAULT NULL,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted         SMALLINT DEFAULT 0
);

CREATE INDEX idx_chat_session_id ON chat_history(session_id);
CREATE INDEX idx_chat_user_id ON chat_history(user_id);
CREATE INDEX idx_chat_created_at ON chat_history(created_at);
CREATE INDEX idx_chat_session_time ON chat_history(session_id, created_at);

-- ============================================
-- 2. 会话信息表 (chat_session)
-- ============================================
CREATE TABLE IF NOT EXISTS chat_session (
    id              BIGSERIAL PRIMARY KEY,
    session_id      VARCHAR(64) NOT NULL UNIQUE,
    user_id         VARCHAR(64) DEFAULT NULL,
    title           VARCHAR(200) DEFAULT NULL,
    status          VARCHAR(20) DEFAULT 'active',
    message_count   INT DEFAULT 0,
    total_tokens    INT DEFAULT 0,
    last_message_at TIMESTAMP DEFAULT NULL,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted         SMALLINT DEFAULT 0
);

CREATE INDEX idx_session_user_id ON chat_session(user_id);
CREATE INDEX idx_session_status ON chat_session(status);
CREATE INDEX idx_session_last_message ON chat_session(last_message_at);

-- ============================================
-- 3. 文档元数据表 (document)
-- ============================================
CREATE TABLE IF NOT EXISTS document (
    id              BIGSERIAL PRIMARY KEY,
    doc_id          VARCHAR(64) NOT NULL UNIQUE,
    file_name       VARCHAR(255) NOT NULL,
    file_type       VARCHAR(50) NOT NULL,
    file_size       BIGINT NOT NULL,
    file_path       VARCHAR(500) NOT NULL,
    file_hash       VARCHAR(64) DEFAULT NULL,
    title           VARCHAR(500) DEFAULT NULL,
    summary         TEXT DEFAULT NULL,
    source_type     VARCHAR(50) DEFAULT 'upload',
    source_url      VARCHAR(1000) DEFAULT NULL,
    category        VARCHAR(100) DEFAULT NULL,
    tags            VARCHAR(500) DEFAULT NULL,
    chunk_count     INT DEFAULT 0,
    vectorized      SMALLINT DEFAULT 0,
    vector_store_id VARCHAR(100) DEFAULT NULL,
    status          VARCHAR(20) DEFAULT 'processing',
    error_message   TEXT DEFAULT NULL,
    uploaded_by     VARCHAR(64) DEFAULT NULL,
    uploaded_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    processed_at    TIMESTAMP DEFAULT NULL,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted         SMALLINT DEFAULT 0
);

CREATE INDEX idx_doc_doc_id ON document(doc_id);
CREATE INDEX idx_doc_file_hash ON document(file_hash);
CREATE INDEX idx_doc_category ON document(category);
CREATE INDEX idx_doc_status ON document(status);
CREATE INDEX idx_doc_vectorized ON document(vectorized);
CREATE INDEX idx_doc_uploaded_by ON document(uploaded_by);

-- 全文搜索（PostgreSQL原生支持）
CREATE INDEX idx_doc_title_summary ON document USING GIN (to_tsvector('chinese', title || ' ' || COALESCE(summary, '')));

-- ============================================
-- 4. 文档分块表 (document_chunk) - 含向量字段
-- ============================================
CREATE TABLE IF NOT EXISTS document_chunk (
    id              BIGSERIAL PRIMARY KEY,
    chunk_id        VARCHAR(64) NOT NULL UNIQUE,
    doc_id          VARCHAR(64) NOT NULL,
    chunk_index     INT NOT NULL,
    content         TEXT NOT NULL,
    content_length  INT NOT NULL,
    -- pgvector 向量字段，1536维（OpenAI embedding维度）
    embedding       vector(1536) DEFAULT NULL,
    vectorized      SMALLINT DEFAULT 0,
    metadata        JSONB DEFAULT NULL,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted         SMALLINT DEFAULT 0
);

CREATE INDEX idx_chunk_doc_id ON document_chunk(doc_id);
CREATE INDEX idx_chunk_vectorized ON document_chunk(vectorized);

-- 向量相似度搜索索引（IVFFlat 或 HNSW）
-- HNSW 更快但占用更多内存，IVFFlat 更省内存
CREATE INDEX idx_chunk_embedding_hnsw ON document_chunk 
    USING hnsw (embedding vector_cosine_ops)
    WITH (m = 16, ef_construction = 64);

-- 备用：IVFFlat 索引（如果内存有限）
-- CREATE INDEX idx_chunk_embedding_ivf ON document_chunk 
--     USING ivfflat (embedding vector_cosine_ops)
--     WITH (lists = 100);

-- 全文搜索索引
CREATE INDEX idx_chunk_content ON document_chunk USING GIN (to_tsvector('chinese', content));

-- ============================================
-- 5. 知识库表 (knowledge_base)
-- ============================================
CREATE TABLE IF NOT EXISTS knowledge_base (
    id              BIGSERIAL PRIMARY KEY,
    kb_id           VARCHAR(64) NOT NULL UNIQUE,
    name            VARCHAR(200) NOT NULL,
    description     TEXT DEFAULT NULL,
    doc_count       INT DEFAULT 0,
    status          VARCHAR(20) DEFAULT 'active',
    created_by      VARCHAR(64) DEFAULT NULL,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted         SMALLINT DEFAULT 0
);

CREATE INDEX idx_kb_kb_id ON knowledge_base(kb_id);
CREATE INDEX idx_kb_status ON knowledge_base(status);

-- ============================================
-- 6. 工具调用日志表 (tool_call_log)
-- ============================================
CREATE TABLE IF NOT EXISTS tool_call_log (
    id              BIGSERIAL PRIMARY KEY,
    session_id      VARCHAR(64) NOT NULL,
    message_id      BIGINT DEFAULT NULL,
    tool_name       VARCHAR(100) NOT NULL,
    tool_input      TEXT DEFAULT NULL,
    tool_output     TEXT DEFAULT NULL,
    latency_ms      INT DEFAULT NULL,
    is_success      SMALLINT DEFAULT 1,
    error_message   TEXT DEFAULT NULL,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted         SMALLINT DEFAULT 0
);

CREATE INDEX idx_tool_session_id ON tool_call_log(session_id);
CREATE INDEX idx_tool_name ON tool_call_log(tool_name);
CREATE INDEX idx_tool_created_at ON tool_call_log(created_at);

-- ============================================
-- 7. 用户反馈表 (user_feedback)
-- ============================================
CREATE TABLE IF NOT EXISTS user_feedback (
    id              BIGSERIAL PRIMARY KEY,
    message_id      BIGINT NOT NULL,
    session_id      VARCHAR(64) NOT NULL,
    feedback_type   VARCHAR(20) NOT NULL,
    reason          VARCHAR(200) DEFAULT NULL,
    user_comment    TEXT DEFAULT NULL,
    created_by      VARCHAR(64) DEFAULT NULL,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted         SMALLINT DEFAULT 0
);

CREATE INDEX idx_feedback_message_id ON user_feedback(message_id);
CREATE INDEX idx_feedback_session_id ON user_feedback(session_id);
CREATE INDEX idx_feedback_type ON user_feedback(feedback_type);

-- ============================================
-- 初始化数据
-- ============================================
INSERT INTO knowledge_base (kb_id, name, description, status, created_by)
VALUES ('default', '默认知识库', '系统默认知识库，存放通用文档', 'active', 'system')
ON CONFLICT (kb_id) DO UPDATE SET updated_at = CURRENT_TIMESTAMP;

-- ============================================
-- 常用向量查询示例
-- ============================================

-- 1. 向量相似度搜索（余弦相似度）
-- SELECT * FROM document_chunk
-- WHERE vectorized = 1
-- ORDER BY embedding <=> '[0.1, 0.2, ...]'::vector
-- LIMIT 5;

-- 2. 向量距离计算
-- SELECT embedding <=> '[0.1, 0.2, ...]'::vector AS distance
-- FROM document_chunk
-- WHERE chunk_id = 'chunk_001';

-- 3. 混合搜索：全文 + 向量（Rerank）
-- WITH text_results AS (
--     SELECT chunk_id, content, 1.0 AS text_score
--     FROM document_chunk
--     WHERE to_tsvector('chinese', content) @@ to_tsquery('关键词')
-- ),
-- vector_results AS (
--     SELECT chunk_id, content, 1 - (embedding <=> '[...]'::vector) AS vector_score
--     FROM document_chunk
--     WHERE vectorized = 1
--     ORDER BY embedding <=> '[...]'::vector
--     LIMIT 20
-- )
-- SELECT * FROM text_results
-- UNION ALL
-- SELECT * FROM vector_results
-- ORDER BY text_score DESC, vector_score DESC
-- LIMIT 10;
