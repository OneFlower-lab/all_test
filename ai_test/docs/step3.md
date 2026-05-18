# Step 3: RAG 知识库实现详细指南

## 📚 什么是 RAG？

**RAG = Retrieval-Augmented Generation（检索增强生成）**

简单来说，RAG 就是：
1. **存储** - 把你的文档存到数据库
2. **分块** - 把长文档分成小段落
3. **向量化** - 把文本转换成向量（数字数组）
4. **检索** - 当用户提问时，从数据库中找出相关的文档
5. **增强** - 把检索到的文档内容给 AI，让 AI 基于这些内容回答问题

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
│ 把长文档分成     │    │ 使用 Spring AI       │
│ 小段落           │    │ EmbeddingModel       │
│ (500字符/块)     │    │ 把文本转换成向量     │
└────────┬─────────┘    │ (1536维)             │
         ↓              └──────────┬───────────┘
         └──────────────┬──────────┘
                        ↓
┌─────────────────────────────────────────────────────────────┐
│              PostgreSQL 数据库                              │
│  ┌──────────────────┐  ┌──────────────────────┐            │
│  │ document 表      │  │ document_chunk 表    │            │
│  │ (文档元数据)     │  │ (文档分块+向量)      │            │
│  └──────────────────┘  └──────────────────────┘            │
│                                                             │
│  使用 pgvector 扩展存储向量                                 │
│  支持向量相似度检索                                         │
└─────────────────────────────────────────────────────────────┘
                     ↑
        ┌────────────┴────────────┐
        ↓                         ↓
┌──────────────────┐    ┌──────────────────────┐
│  RagSearchService│    │     RagTool          │
│  (检索服务)      │    │   (AI工具)           │
│                  │    │                      │
│ 1. 对查询向量化  │    │ AI 自动调用检索      │
│ 2. 向量相似度    │    │ 获取知识库内容       │
│    检索          │    │ 增强 AI 回答         │
│ 3. 返回相关文档  │    │                      │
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
- embedding: 向量 (1536维，pgvector格式)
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

  分块结果（chunkSize=500, overlapSize=100）：
  块1: "这是第一段。这是第二段。这是第三段。"
  块2: "第二段。这是第三段。"

  重叠部分保留上下文，提高检索精度
```

#### VectorizationService.java
```
向量化服务 - 使用 Spring AI EmbeddingModel
- vectorizeChunksAsync(): 异步向量化
  1. 遍历每个分块
  2. 使用 Spring AI EmbeddingModel 生成向量
  3. 保存向量到数据库

  向量格式：[0.123, 0.456, 0.789, ...]
  维度：1536 维（OpenAI 标准）

  ✅ 不需要调用 Python 微服务
  ✅ 直接使用 DeepSeek API（通过 Spring AI）
```

#### RagSearchService.java
```
RAG 检索服务
- search(): 语义检索
  1. 对查询使用 Spring AI EmbeddingModel 生成向量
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

## 🚀 完整操作流程

### 第一步：初始化数据库

```bash
# 1. 连接到 PostgreSQL
psql -U postgres -d finmind

# 2. 执行 SQL 脚本创建表
\i E:\bishe\all_test\ai_test\src\main\resources\db\step3_rag_schema.sql

# 3. 验证表是否创建成功
\dt document*
```

**预期输出：**
```
                List of relations
 Schema |       Name       | Type  | Owner
--------+------------------+-------+-------
 public | document         | table | postgres
 public | document_chunk   | table | postgres
```

### 第二步：启动 Java 项目

```bash
# 1. 进入项目目录
cd E:\bishe\all_test\ai_test

# 2. 启动项目
mvn spring-boot:run

# 或者使用 IDE 直接运行
```

**预期日志：**
```
2026-05-17T21:00:00.000+08:00  INFO ... : Tomcat started on port(s): 9002
2026-05-17T21:00:00.000+08:00  INFO ... : Started AiTestApplication
```

### 第三步：上传文档

```bash
# 创建一个测试文档
cat > test_document.txt << 'EOF'
贵州茅台是中国最著名的白酒品牌。

公司基本信息：
贵州茅台集团有限责任公司是中国白酒行业的龙头企业，成立于1951年。
公司主要生产茅台酒，是中国国酒。

财务数据：
2023年营收同比增长15%，净利润同比增长12%。
ROE达到18.5%，资产负债率仅28%。
市盈率25.3倍，市净率6.8倍。

技术面分析：
近期股价呈现多头排列，5日均线上穿10日均线形成金叉。
MACD指标也确认金叉，显示上涨动能充足。
EOF

# 上传文档
curl -X POST http://localhost:9002/api/documents/upload \
  -F "file=@test_document.txt"
```

**预期返回：**
```json
{
  "id": 1,
  "docId": "550e8400-e29b-41d4-a716-446655440000",
  "fileName": "test_document.txt",
  "fileType": "txt",
  "fileSize": 450,
  "filePath": "./uploads/documents/550e8400-e29b-41d4-a716-446655440000_test_document.txt",
  "status": "processing",
  "chunkCount": 0,
  "createdAt": "2026-05-17T21:00:00"
}
```

**日志输出：**
```
╔═══════════════════════════════════════════════════════════════
║ [DocumentController] 收到文档上传请求
║ 文件名: test_document.txt
║ 文件大小: 450 字节
╚═══════════════════════════════════════════════════════════════
  → [Step 1] 保存文件到本地
  ✓ 文件保存成功
  → [Step 2] 创建文档记录
  ✓ 文档记录创建成功
  → [Step 3] 启动异步处理（分块 + 向量化）

╔═══════════════════════════════════════════════════════════════
║ [ChunkingService] 开始分块
║ 文档ID: 550e8400-e29b-41d4-a716-446655440000
║ 内容长度: 450 字符
║ 分块大小: 500, 重叠大小: 100
╚═══════════════════════════════════════════════════════════════
  → 按段落分割，共 5 个段落
    - 块 0: 150 字符
    - 块 1: 180 字符
    - 块 2: 120 字符

╔═══════════════════════════════════════════════════════════════
║ [VectorizationService] 开始异步向量化
║ 文档ID: 550e8400-e29b-41d4-a716-446655440000
║ 分块数: 3
╚═══════════════════════════════════════════════════════════════
  → 向量化分块 1/3
    ✓ 分块 1 向量化成功 (维度: 1536)
  → 向量化分块 2/3
    ✓ 分块 2 向量化成功 (维度: 1536)
  → 向量化分块 3/3
    ✓ 分块 3 向量化成功 (维度: 1536)
```

### 第四步：查询文档状态

```bash
# 查询文档是否处理完成
curl http://localhost:9002/api/documents/550e8400-e29b-41d4-a716-446655440000
```

**预期返回（处理中）：**
```json
{
  "status": "vectorizing",
  "chunkCount": 3,
  "updatedAt": "2026-05-17T21:00:05"
}
```

**预期返回（处理完成）：**
```json
{
  "status": "vectorized",
  "chunkCount": 3,
  "updatedAt": "2026-05-17T21:00:10"
}
```

### 第五步：AI 自动调用 RAG 工具

```bash
# 提问时，AI 会自动调用知识库检索
curl "http://localhost:9002/api/finmind/analyze?query=根据上传的文档，分析贵州茅台的财务状况&sessionId=test001"
```

**AI 自动调用流程：**
```
用户问题：
"根据上传的文档，分析贵州茅台的财务状况"

AI 分析需要调用 searchKnowledgeBase 工具
  ↓
RagTool.searchKnowledgeBase(query="贵州茅台财务", topK=5)
  ↓
RagSearchService.search()
  1. 对查询 "贵州茅台财务" 进行向量化
  2. 计算与所有文档分块的相似度
  3. 返回最相似的 5 个分块
  ↓
返回结果：
【知识库检索结果】
共找到 3 个相关文档片段：

【文档片段 1】
文档ID: 550e8400-e29b-41d4-a716-446655440000
相似度: 0.9234
内容: 财务数据：
2023年营收同比增长15%，净利润同比增长12%。
ROE达到18.5%，资产负债率仅28%。
市盈率25.3倍，市净率6.8倍。

【文档片段 2】
...

AI 基于这些文档内容回答用户问题
```

**预期 AI 回答：**
```
根据知识库中的文档，贵州茅台的财务状况如下：

1. 营收增长：2023年营收同比增长15%
2. 利润增长：净利润同比增长12%
3. 盈利能力：ROE达到18.5%，远超行业平均水平
4. 财务健康：资产负债率仅28%，财务结构非常稳健
5. 估值水平：市盈率25.3倍，市净率6.8倍

总体来看，贵州茅台财务状况良好，盈利能力强劲，财务结构稳健。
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

分块大小：500 字符
重叠大小：100 字符

结果：
块1: "第一段内容。第二段内容。第三段内容。"
块2: "第二段内容。第三段内容。"
块3: "第三段内容。"

重叠部分（100字符）保留上下文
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

### 4. Spring AI EmbeddingModel

**什么是 EmbeddingModel？**
- Spring AI 提供的向量化接口
- 自动调用 DeepSeek API（通过配置）
- 返回 1536 维向量

**使用方式：**
```java
@Autowired
private EmbeddingModel embeddingModel;

// 生成向量
List<Double> embedding = embeddingModel.embed("文本内容");
```

---

## 📊 数据流示例

### 场景：用户上传一份投研报告

```
1. 用户上传文件
   POST /api/documents/upload
   ↓
2. DocumentService 接收
   - 保存文件：./uploads/documents/xxx_report.txt
   - 创建记录：document 表
   - 启动异步处理
   ↓
3. ChunkingService 分块
   - 读取文件内容
   - 按段落分割
   - 创建 10 个分块
   - 保存到 document_chunk 表
   ↓
4. VectorizationService 向量化
   - 遍历 10 个分块
   - 使用 Spring AI EmbeddingModel 生成向量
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

## 🐛 常见问题

### Q1: 为什么向量化这么慢？
A: 因为要调用 DeepSeek API 生成向量，网络延迟 + 计算时间。
解决方案：
- 使用异步处理（已实现）✅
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

### Q5: 为什么不需要 Python 微服务？
A: 因为 Spring AI 已经集成了 DeepSeek API，可以直接调用生成向量。
- ✅ 简化架构
- ✅ 减少依赖
- ✅ 提高性能

---

## ✅ 检查清单

- [ ] 执行 SQL 脚本创建数据库表
- [ ] 启动 Java 项目
- [ ] 上传测试文档
- [ ] 查询文档状态（等待向量化完成）
- [ ] 提问测试 AI 自动调用知识库
- [ ] 查看日志验证完整流程

---

## 📚 参考资源

- PostgreSQL pgvector: https://github.com/pgvector/pgvector
- Spring AI: https://spring.io/projects/spring-ai
- DeepSeek API: https://platform.deepseek.com
- RAG 最佳实践: https://docs.llamaindex.ai/en/stable/

