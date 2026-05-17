-- Step 3: RAG 知识库数据库表结构

-- 1. 文档表 - 存储上传的文档元数据
CREATE TABLE IF NOT EXISTS document (
    id BIGSERIAL PRIMARY KEY,
    doc_id VARCHAR(255) UNIQUE NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    file_type VARCHAR(50),
    file_size BIGINT,
    file_path VARCHAR(500),
    status VARCHAR(50) DEFAULT 'uploading',  -- uploading, processing, vectorized, failed
    chunk_count INT DEFAULT 0,
    error_message TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 2. 文档分块表 - 存储文档分块和向量
-- 需要先启用 pgvector 扩展
CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE IF NOT EXISTS document_chunk (
    id BIGSERIAL PRIMARY KEY,
    chunk_id VARCHAR(255) UNIQUE NOT NULL,
    doc_id VARCHAR(255) NOT NULL,
    chunk_index INT,
    content TEXT NOT NULL,
    content_length INT,
    embedding vector(1536),  -- 1536 维向量
    vectorized INT DEFAULT 0,  -- 0: 未向量化, 1: 已向量化
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (doc_id) REFERENCES document(doc_id)
);

-- 3. 创建索引以加快查询
CREATE INDEX IF NOT EXISTS idx_document_doc_id ON document(doc_id);
CREATE INDEX IF NOT EXISTS idx_document_chunk_doc_id ON document_chunk(doc_id);
CREATE INDEX IF NOT EXISTS idx_document_chunk_vectorized ON document_chunk(vectorized);

-- 4. 创建向量相似度索引（用于加快向量检索）
CREATE INDEX IF NOT EXISTS idx_document_chunk_embedding ON document_chunk USING ivfflat (embedding vector_cosine_ops)
    WITH (lists = 100);
