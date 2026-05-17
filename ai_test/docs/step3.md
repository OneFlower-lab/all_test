# Step 3: RAG 知识库实现详细指南

## 📚 什么是 RAG？

**RAG = Retrieval-Augmented Generation（检索增强生成）**

简单来说，RAG 就是：
1. **存储** - 把你的文档存到数据库
2. **检索** - 当用户提问时，从数据库中找出相关的文档
3. **增强** - 把检索到的文档内容给 AI，让 AI 基于这些内容回答问题

**为什么需要 RAG？**
- ✅ AI 可以基于你的私有数据回答问题
- ✅ 避免 AI 幻觉（基于真实数据而不是训练数据）
- ✅ 支持实时更新知识库
- ✅ 降低 API 成本（不需要微调模型）

---

## 🏗️ Step 3 的架构

```
┌─────────────────────────────────────────────────────────────┐
│                    用户上传文档                              │
│                  (PDF/Word/TXT)                             │
└────────────────────┬────────────────────────────────────────┘
                     ↓
┌─────────────────────────────────────────────────────────────┐
│              DocumentController                             │
│              (文档上传接口)                                  │
└────────────────────┬────────────────────────────────────────┘
                     ↓
┌─────────────────────────────────────────────────────────────┐
│              DocumentService                                │
│              (文档管理服务)                                  │
│  - 保存文件到本地                                            │
│  - 创建文档记录                                              │
│  - 启动异步处理                                              │
└────────────────────┬────────────────────────────────────────┘
                     ↓
        ┌────────────┴────────────┐
        ↓                         ↓
┌──────────────────┐    ┌──────────────────────┐
│ ChunkingService  │    │ VectorizationService │
│ (分块服务)       │    │ (向量化服务)         │
│                  │    │                      │
│ 把长文档分成     │    │ 把文本转换成向量     │
│ 小段落           │    │ (1536维)             │
└────────┬─────────┘    └──────────┬───────────┘
         ↓                         ↓
┌─────────────────────────────────────────────────────────────┐
│              PostgreSQL 数据库                              │
│  ┌──────────────────┐  ┌──────────────────────┐            │
│  │ document 表      │  │ document_chunk 表    │            │
│  │ (文档元数据)     │  │ (文档分块+向量)      │            │
│  └──────────────────┘  └──────────────────────┘            │
└─────────────────────────────────────────────────────────────┘
                     ↑
        ┌────────────┴────────────┐
        ↓                         ↓
┌──────────────────┐    ┌──────────────────────┐
│  RagSearchService│    │     RagTool          │
│  (检索服务)      │    │   (AI工具)           │
│                  │    │                      │
│ 向量相似度检索   │    │ AI 自动调用检索      │
│ 返回相关文档     │    │ 获取知识库内容       │
└──────────────────┘    └──────────────────────┘
```

---

## 📁 Step 3 创建的文件

### 1. **实体类** (Entity)

#### DocumentEntity.java
```
文档元数据表
- docId: 文档唯一标识
- fileName: 文件名
- fileType: 文件类型 (pdf/docx/txt)
- fileSize: 文件大小
- filePath: 文件存储路径
- status: 处理状态 (uploading/processing/vectorized/failed)
- chunkCount: 分块数量
```

#### DocumentChunkEntity.java
```
文档分块表
- chunkId: 分块唯一标识
- docId: 所属文档ID
- chunkIndex: 第几块
- content: 文本内容
- embedding: 向量 (1536维)
- vectorized: 是否已向量化
- similarity: 相似度 (查询时使用)
```

### 2. **Mapper 层** (数据库访问)

#### DocumentMapper.java
```
基础 CRUD 操作
```

#### DocumentChunkMapper.java
```
特殊功能：
- searchByVector(): 向量相似度检索
  使用 PostgreSQL pgvector 的 <=> 操作符
  计算余弦相似度，返回最相似的 K 个文档
```

### 3. **Service 层** (业务逻辑)

#### DocumentService.java
```
文档管理服务
- uploadDocument(): 上传文档
  1. 保存文件到本地
  2. 创建文档记录
  3. 启动异步处理
- processDocumentAsync(): 异步处理
  1. 读取文件内容
  2. 调用 ChunkingService 分块
  3. 调用 VectorizationService 向量化
```

#### ChunkingService.java
```
分块服务
- chunkDocument(): 对文档进行分块
  策略：按段落分割 + 重叠保留上下文

  例如：
  原文本：
  "这是第一段。这是第二段。这是第三段。"

  分块结果（chunkSize=10, overlapSize=5）：
  块1: "这是第一段。这是"
  块2: "是第二段。这是第三"
  块3: "第三段。"

  重叠部分保留上下文，提高检索精度
```

#### VectorizationService.java
```
向量化服务
- vectorizeChunksAsync(): 异步向量化
  1. 遍历每个分块
  2. 调用 Python 微服务获取 Embedding
  3. 保存向量到数据库

  向量格式：[0.123, 0.456, 0.789, ...]
  维度：1536 维（OpenAI 标准）
```

#### RagSearchService.java
```
RAG 检索服务
- search(): 语义检索
  1. 对查询进行 Embedding
  2. 向量相似度检索（PostgreSQL pgvector）
  3. Rerank 重排序（可选）
  4. 返回最相关的 K 个文档片段
```

### 4. **Controller 层** (API 接口)

#### DocumentController.java
```
POST /api/documents/upload
- 上传文档
- 返回文档ID和处理状态

GET /api/documents/{docId}
- 查询文档状态
- 返回文档详情
```

### 5. **Tool 层** (AI 工具)

#### RagTool.java
```
RAG 工具 - 给 AI 调用
- searchKnowledgeBase(query, topK)
  AI 可以自动调用这个工具
  从知识库中检索相关文档
```

### 6. **数据库** (SQL)

#### step3_rag_schema.sql
```
创建两个表：
1. document - 文档元数据
2. document_chunk - 文档分块 + 向量

需要启用 pgvector 扩展：
CREATE EXTENSION IF NOT EXISTS vector;

创建向量索引加快检索：
CREATE INDEX ON document_chunk USING ivfflat (embedding vector_cosine_ops)
```

---

## 🚀 使用流程

### 第一步：初始化数据库

```bash
# 连接到 PostgreSQL
psql -U postgres -d finmind

# 执行 SQL 脚本
\i E:\bishe\all_test\ai_test\src\main\resources\db\step3_rag_schema.sql
```

### 第二步：上传文档

```bash
# 使用 curl 上传文档
curl -X POST http://localhost:9002/api/documents/upload \
  -F "file=@/path/to/document.txt"

# 返回：
{
  "id": 1,
  "docId": "550e8400-e29b-41d4-a716-446655440000",
  "fileName": "document.txt",
  "fileType": "txt",
  "fileSize": 5000,
  "filePath": "./uploads/documents/550e8400-e29b-41d4-a716-446655440000_document.txt",
  "status": "processing",
  "chunkCount": 0,
  "createdAt": "2026-05-17T21:00:00"
}
```

### 第三步：查询文档状态

```bash
# 查询文档是否处理完成
curl http://localhost:9002/api/documents/550e8400-e29b-41d4-a716-446655440000

# 返回：
{
  "status": "vectorized",  # 已完成
  "chunkCount": 10,        # 分成了 10 块
  "updatedAt": "2026-05-17T21:05:00"
}
```

### 第四步：AI 自动调用 RAG 工具

当用户提问时，AI 会自动调用 `searchKnowledgeBase` 工具：

```
用户问题：
"根据我上传的文档，分析一下主要内容"

AI 自动调用：
searchKnowledgeBase(query="主要内容", topK=5)

返回：
【知识库检索结果】
共找到 5 个相关文档片段：

【文档片段 1】
文档ID: 550e8400-e29b-41d4-a716-446655440000
相似度: 0.9234
内容: 这是文档的第一段...

【文档片段 2】
...

AI 基于这些文档内容回答用户问题
```

---

## 🔑 核心概念详解

### 1. 分块 (Chunking)

**为什么要分块？**
- 文档太长，无法一次性处理
- 分块后可以精确检索相关部分
- 减少 Token 消耗

**分块策略：**
```
原文本：
"第一段内容。第二段内容。第三段内容。"

分块大小：10 字符
重叠大小：5 字符

结果：
块1: "第一段内容。第二段"
块2: "段内容。第三段内容"
块3: "内容。"

重叠部分（5字符）保留上下文
```

### 2. 向量化 (Vectorization)

**什么是向量？**
- 文本转换成数字数组
- 例如："贵州茅台" → [0.123, 0.456, 0.789, ...]
- 维度：1536 维（OpenAI 标准）

**为什么要向量化？**
- 可以计算文本之间的相似度
- 相似的文本向量距离近
- 支持快速检索

**向量相似度计算：**
```
查询："茅台股票分析"
向量：[0.1, 0.2, 0.3, ...]

文档1："贵州茅台财务数据"
向量：[0.11, 0.21, 0.31, ...]
相似度：0.95 ✓ 很相似

文档2："苹果公司新闻"
向量：[0.5, 0.6, 0.7, ...]
相似度：0.12 ✗ 不相似
```

### 3. 向量检索 (Vector Search)

**PostgreSQL pgvector 扩展**
```sql
-- 创建向量列
embedding vector(1536)

-- 向量相似度查询
SELECT * FROM document_chunk
WHERE embedding <=> query_vector < 0.5
ORDER BY embedding <=> query_vector
LIMIT 5;

-- <=> 表示余弦距离
-- 距离越小，相似度越高
```

### 4. Rerank 重排序

**为什么需要 Rerank？**
- 向量检索可能不够精确
- 用更复杂的模型重新排序
- 提高检索精度

**简单实现：**
```
向量检索返回 10 个候选
↓
用 LLM 重新评分
↓
返回前 5 个最相关的
```

---

## 📊 数据流示例

### 场景：用户上传一份投研报告

```
1. 用户上传文件
   POST /api/documents/upload
   ↓
2. DocumentService 接收
   - 保存文件：./uploads/documents/xxx_report.pdf
   - 创建记录：document 表
   - 启动异步处理
   ↓
3. ChunkingService 分块
   - 读取 PDF 内容
   - 按段落分割
   - 创建 10 个分块
   - 保存到 document_chunk 表
   ↓
4. VectorizationService 向量化
   - 遍历 10 个分块
   - 调用 Python 微服务获取向量
   - 保存向量到 document_chunk 表
   ↓
5. 更新文档状态
   - status: "vectorized"
   - chunkCount: 10
   ↓
6. 用户查询文档
   GET /api/documents/xxx
   返回：status="vectorized", chunkCount=10
   ↓
7. AI 提问时自动调用 RAG 工具
   searchKnowledgeBase("投研报告的主要观点")
   ↓
8. RagSearchService 检索
   - 对查询进行向量化
   - 向量相似度检索
   - 返回最相关的 5 个分块
   ↓
9. AI 基于这些分块回答用户
```

---

## 🔧 配置说明

### application.yml

```yaml
# 文件上传配置
file:
  upload:
    path: ./uploads/documents/

# 分块配置
chunking:
  chunk_size: 500      # 每块 500 字符
  overlap_size: 100    # 重叠 100 字符

# 向量检索配置
rag:
  top_k: 5             # 返回前 5 个结果
  similarity_threshold: 0.5  # 相似度阈值
```

---

## 🐛 常见问题

### Q1: 为什么向量化这么慢？
A: 因为要调用 Python 微服务获取向量，网络延迟 + 计算时间。
解决方案：
- 使用异步处理（已实现）
- 批量向量化
- 使用更快的模型

### Q2: 向量维度为什么是 1536？
A: OpenAI 的标准维度。
- text-embedding-3-small: 512 维
- text-embedding-3-large: 3072 维
- 1536 是平衡点

### Q3: 如何更新已上传的文档？
A: 当前实现不支持更新，需要：
1. 删除旧文档
2. 上传新文档

### Q4: 如何删除文档？
A: 需要实现 DELETE 接口：
```java
@DeleteMapping("/{docId}")
public void deleteDocument(@PathVariable String docId) {
    // 删除 document_chunk 表的记录
    // 删除 document 表的记录
    // 删除本地文件
}
```

---

## ✅ 下一步

1. **执行 SQL 脚本** - 创建数据库表
2. **启动 Java 项目** - 加载新的 Service 和 Controller
3. **测试上传接口** - 上传一份文档
4. **查询文档状态** - 等待向量化完成
5. **测试 RAG 检索** - 提问时自动调用知识库

---

## 📚 参考资源

- PostgreSQL pgvector: https://github.com/pgvector/pgvector
- OpenAI Embedding: https://platform.openai.com/docs/guides/embeddings
- RAG 最佳实践: https://docs.llamaindex.ai/en/stable/

