# Step 3: RAG 知识库实现详解

> 把你当成菜鸡来讲，从零开始理解 RAG 是什么、为什么需要它、怎么一步步实现

---

## 一、RAG 是什么？为什么需要它？

### 1.1 问题背景

假设你问 AI："贵州茅台最近的研报怎么说？"

**不用 RAG 的情况：**
- AI 只能根据训练数据回答（训练数据是 2024 年之前的）
- 无法获取最新的研报内容
- 容易"幻觉"（编造数据）

**用 RAG 的情况：**
- 系统先从知识库里找到相关研报
- 把研报内容给 AI 看
- AI 基于真实数据回答
- 避免幻觉，提高准确性

### 1.2 RAG 的完整流程

```
┌─────────────────────────────────────────────────────────────┐
│                    RAG 完整流程                              │
└─────────────────────────────────────────────────────────────┘

【离线阶段 - 文档入库】
文档上传 → 格式解析 → 智能分块 → Embedding向量化 → 存入向量库
  (PDF)    (提取文本)  (按段落)   (转成数字向量)   (PostgreSQL)

【在线阶段 - 用户查询】
用户问题 → Query改写 → Embedding → 向量检索 → Rerank重排 → 返回Top-K
  "茅台研报"  (优化问题)  (转向量)   (找相似)   (精排序)   (最相关的5篇)
                                        ↓
                                    给 AI 看这些文档
                                        ↓
                                    AI 基于文档回答
```

### 1.3 核心概念解释

| 概念 | 解释 | 类比 |
|------|------|------|
| **Embedding** | 把文本转成数字向量（1536维） | 把书转成条形码 |
| **向量相似度** | 两个向量的接近程度（余弦相似度） | 两个条形码的相似度 |
| **向量检索** | 找最相似的向量 | 扫描条形码找最相似的书 |
| **Rerank** | 对检索结果重新排序 | 把找到的书按相关性重新排列 |
| **分块** | 把长文档分成小段 | 把一本书分成多个章节 |

---

## 二、技术选型（针对你的项目）

### 2.1 原计划 vs 实际改动

**原计划：**
- 向量库：Redis Vector (RediSearch)
- Embedding 模型：bge-large-zh（Python 微服务）
- 存储：Redis + PostgreSQL

**实际改动（已部署）：**
- 向量库：PostgreSQL + pgvector 扩展
- Embedding 模型：暂时用 Spring AI 内置（后续替换为 Python 微服务）
- 存储：PostgreSQL（单一数据源，简化架构）

**为什么改？**
- Redis Vector 需要额外部署 RediSearch 模块，复杂度高
- PostgreSQL pgvector 已经部署好了，开箱即用
- 向量存储和文档元数据在同一个数据库，查询更简单
- 后续可以轻松迁移到 Redis（接口一样）

---

## 三、Step 3 详细实现步骤

### 3.1 第一步：搭建 Python FastAPI 微服务（Embedding + Rerank）

**为什么需要 Python 微服务？**
- Java 的 Embedding 库不成熟，性能差
- Python 有成熟的 transformers 库，模型丰富
- 可以独立扩展，不影响 Java 主服务

**创建 Python 项目结构：**

```
finmind-python-service/
├── app.py                    # FastAPI 主程序
├── requirements.txt          # 依赖
├── models/
│   ├── embedding_model.py    # Embedding 模型加载
│   └── rerank_model.py       # Rerank 模型加载
├── services/
│   ├── embedding_service.py  # Embedding 服务
│   └── rerank_service.py     # Rerank 服务
└── config.py                 # 配置
```

**requirements.txt：**
```
fastapi==0.104.1
uvicorn==0.24.0
torch==2.1.0
transformers==4.35.0
numpy==1.24.0
pydantic==2.5.0
```

**app.py 框架：**
```python
from fastapi import FastAPI
from pydantic import BaseModel

app = FastAPI()

class EmbeddingRequest(BaseModel):
    text: str

class EmbeddingResponse(BaseModel):
    embedding: list[float]  # 1536维向量

@app.post("/embedding")
async def get_embedding(request: EmbeddingRequest):
    # 调用 Embedding 模型
    # 返回向量
    pass

@app.post("/rerank")
async def rerank(query: str, documents: list[str]):
    # 对文档重新排序
    # 返回排序后的文档
    pass
```

**启动命令：**
```bash
uvicorn app:app --host 0.0.0.0 --port 8001
```

---

### 3.2 第二步：Java 端集成 Python 微服务

**在 Java 中调用 Python 服务：**

```java
@Component
public class EmbeddingService {

    private final RestTemplate restTemplate;
    private static final String PYTHON_SERVICE_URL = "http://localhost:8001";

    public List<Float> getEmbedding(String text) {
        // 调用 Python 微服务
        String url = PYTHON_SERVICE_URL + "/embedding";
        EmbeddingRequest request = new EmbeddingRequest(text);
        EmbeddingResponse response = restTemplate.postForObject(url, request, EmbeddingResponse.class);
        return response.getEmbedding();
    }
}
```

**在 pom.xml 中添加依赖：**
```xml
<!-- HTTP 客户端（调用 Python 服务） -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-web</artifactId>
</dependency>
```

---

### 3.3 第三步：实现文档上传接口

**创建 DocumentController：**

```java
@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService documentService;

    @PostMapping("/upload")
    public ResponseEntity<?> uploadDocument(@RequestParam("file") MultipartFile file) {
        // 1. 保存文件到本地
        // 2. 解析 PDF/Word 提取文本
        // 3. 保存文档元数据到 PostgreSQL
        // 4. 返回 document_id
        return ResponseEntity.ok(documentService.uploadDocument(file));
    }
}
```

**DocumentService 逻辑：**
```java
@Service
public class DocumentService {

    public String uploadDocument(MultipartFile file) {
        // Step 1: 保存文件
        String filePath = saveFile(file);

        // Step 2: 解析文本
        String content = parseDocument(filePath);

        // Step 3: 保存元数据
        Document doc = new Document();
        doc.setFileName(file.getOriginalFilename());
        doc.setFileSize(file.getSize());
        doc.setFilePath(filePath);
        doc.setStatus("processing");
        documentMapper.insert(doc);

        // Step 4: 异步处理分块和向量化
        processDocumentAsync(doc.getId(), content);

        return doc.getDocId();
    }
}
```

---

### 3.4 第四步：实现智能分块逻辑

**为什么要分块？**
- 长文档无法一次性 Embedding（超过 token 限制）
- 分块后可以精确检索（找到最相关的段落，而不是整个文档）
- 保留上下文（分块时重叠，避免信息丢失）

**分块策略：**

```java
public class ChunkingService {

    /**
     * 按段落分块，保留上下文
     * 策略：
     * 1. 按 \n\n 分段落
     * 2. 每个段落最多 500 字符
     * 3. 相邻段落重叠 100 字符（保留上下文）
     */
    public List<String> chunkDocument(String content) {
        List<String> chunks = new ArrayList<>();

        // 按段落分割
        String[] paragraphs = content.split("\n\n");

        StringBuilder currentChunk = new StringBuilder();
        for (String para : paragraphs) {
            if ((currentChunk.length() + para.length()) > 500) {
                // 当前块满了，保存
                chunks.add(currentChunk.toString());

                // 新块从上一块的最后 100 字符开始（重叠）
                String overlap = currentChunk.substring(Math.max(0, currentChunk.length() - 100));
                currentChunk = new StringBuilder(overlap);
            }
            currentChunk.append(para).append("\n\n");
        }

        // 保存最后一块
        if (currentChunk.length() > 0) {
            chunks.add(currentChunk.toString());
        }

        return chunks;
    }
}
```

---

### 3.5 第五步：Embedding 向量化 + 存入 PostgreSQL

**创建 DocumentChunk 实体：**

```java
@Data
@TableName("document_chunk")
public class DocumentChunk {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String chunkId;           // 唯一标识
    private String docId;             // 文档 ID
    private Integer chunkIndex;       // 第几块
    private String content;           // 文本内容
    private Integer contentLength;    // 文本长度

    // pgvector 向量字段（1536维）
    private PGvector embedding;       // 向量
    private Integer vectorized;       // 是否已向量化（0/1）

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
```

**向量化服务：**

```java
@Service
public class VectorizationService {

    private final EmbeddingService embeddingService;
    private final DocumentChunkMapper chunkMapper;

    @Async
    public void vectorizeChunks(Long docId, List<String> chunks) {
        for (int i = 0; i < chunks.size(); i++) {
            String chunk = chunks.get(i);

            // 调用 Python 微服务获取向量
            List<Float> embedding = embeddingService.getEmbedding(chunk);

            // 保存到 PostgreSQL
            DocumentChunk dbChunk = new DocumentChunk();
            dbChunk.setDocId(String.valueOf(docId));
            dbChunk.setChunkIndex(i);
            dbChunk.setContent(chunk);
            dbChunk.setContentLength(chunk.length());

            // 转换为 pgvector 格式
            dbChunk.setEmbedding(new PGvector(embedding));
            dbChunk.setVectorized(1);

            chunkMapper.insert(dbChunk);
        }
    }
}
```

---

### 3.6 第六步：实现语义检索 + Rerank

**检索服务：**

```java
@Service
public class RagSearchService {

    private final EmbeddingService embeddingService;
    private final DocumentChunkMapper chunkMapper;

    /**
     * 语义检索 + Rerank
     */
    public List<DocumentChunk> search(String query, int topK) {
        // Step 1: 对查询进行 Embedding
        List<Float> queryEmbedding = embeddingService.getEmbedding(query);

        // Step 2: 向量检索（PostgreSQL pgvector）
        // 使用余弦相似度 (<=> 操作符)
        List<DocumentChunk> candidates = chunkMapper.searchByVector(
            queryEmbedding,
            topK * 2  // 取 topK*2 个候选，后续 Rerank
        );

        // Step 3: Rerank 重排序（可选，提高精度）
        List<DocumentChunk> reranked = rerank(query, candidates, topK);

        return reranked;
    }

    private List<DocumentChunk> rerank(String query, List<DocumentChunk> candidates, int topK) {
        // 调用 Python 微服务的 Rerank 接口
        // 返回重排后的 topK 结果
        return candidates.stream()
            .limit(topK)
            .collect(Collectors.toList());
    }
}
```

**MyBatis 向量查询 SQL：**

```xml
<!-- mapper/DocumentChunkMapper.xml -->
<select id="searchByVector" resultType="com.example.aitest.entity.DocumentChunk">
    SELECT * FROM document_chunk
    WHERE vectorized = 1
    ORDER BY embedding <=> #{queryVector}::vector
    LIMIT #{limit}
</select>
```

---

### 3.7 第七步：将 RAG 注册为 MCP Tool

**创建 RagTool：**

```java
@Component
public class RagTool {

    private final RagSearchService ragSearchService;

    public record SearchRequest(String query, int topK) {}

    public Function<SearchRequest, String> search() {
        return request -> {
            List<DocumentChunk> results = ragSearchService.search(request.query(), request.topK());

            // 格式化返回结果
            StringBuilder sb = new StringBuilder();
            for (DocumentChunk chunk : results) {
                sb.append("【文档片段】\n");
                sb.append(chunk.getContent()).append("\n\n");
            }
            return sb.toString();
        };
    }
}
```

**在 ToolConfig 中注册：**

```java
@Bean
public List<ToolCallback> finmindFunctions() {
    return List.of(
        // ... 其他工具 ...

        FunctionToolCallback.builder("searchKnowledgeBase", ragTool.search())
            .description("从知识库中语义检索相关文档片段")
            .inputType(RagTool.SearchRequest.class)
            .build()
    );
}
```

---

## 四、完整的数据流示例

### 用户上传一份茅台研报

```
1. 用户上传 PDF 文件
   ↓
2. Java 解析 PDF，提取文本
   ↓
3. 分块：分成 10 个 500 字符的块
   ↓
4. 向量化：调用 Python 微服务，每块转成 1536 维向量
   ↓
5. 存储：10 个块 + 向量 存入 PostgreSQL document_chunk 表
   ↓
6. 完成：文档状态改为 "vectorized"
```

### 用户问"茅台最近怎么样"

```
1. 用户提问
   ↓
2. 系统对问题 Embedding（转向量）
   ↓
3. PostgreSQL 向量检索：找最相似的 5 个块
   ↓
4. Rerank（可选）：重新排序
   ↓
5. 返回 Top-3 块给 AI
   ↓
6. AI 基于这 3 个块回答用户
   ↓
7. 用户看到：基于真实研报的回答 ✓
```

---

## 五、关键代码文件清单

| 文件 | 功能 |
|------|------|
| `EmbeddingService.java` | 调用 Python 微服务获取向量 |
| `ChunkingService.java` | 文档分块逻辑 |
| `VectorizationService.java` | 向量化并存储 |
| `RagSearchService.java` | 向量检索 + Rerank |
| `DocumentController.java` | 文档上传接口 |
| `RagTool.java` | RAG 工具（给 AI 调用） |
| `DocumentChunkMapper.java` | MyBatis 向量查询 |
| `application.yml` | 配置 Python 微服务地址 |

---

## 六、常见问题解答

### Q1: 为什么要 Rerank？
**A:** 向量检索是"粗排"（语义相似），Rerank 是"精排"（真正相关）。
- 向量检索快但不够精准
- Rerank 用更复杂的模型重新评分
- 结合两者：快速 + 精准

### Q2: 1536 维向量是什么意思？
**A:** 文本被转成 1536 个数字。
- 每个数字代表文本的某个特征
- 相似的文本，向量也相似
- 可以用数学方法计算相似度

### Q3: 为什么用 PostgreSQL 而不是 Redis？
**A:**
- PostgreSQL pgvector 已部署，开箱即用
- 文档元数据和向量在同一库，查询简单
- 后续可轻松迁移到 Redis（接口一样）

### Q4: 分块时为什么要重叠？
**A:** 避免信息丢失。
- 如果块之间没有重叠，段落边界的信息可能被切断
- 重叠 100 字符，保证上下文完整

---

## 七、下一步（Step 4）预告

Step 3 完成后，你将拥有：
- ✓ 文档上传功能
- ✓ 自动分块 + 向量化
- ✓ 语义检索能力
- ✓ RAG 工具集成

Step 4 将实现：
- Research Agent 调用 RAG 工具检索研报
- Data Agent 调用股票数据工具
- Report Agent 汇总生成报告
- 完整的多 Agent 协作流程

---

## 八、原计划中需要改动的地方

### 改动 1：向量库选择
**原计划：** Redis Vector (RediSearch)
**改为：** PostgreSQL pgvector
**原因：** 已部署，简化架构，后续可迁移

### 改动 2：Embedding 模型部署时机
**原计划：** Step 3 立即部署 bge-large-zh
**改为：** Step 3 先用 Spring AI 内置模型，Step 7 再优化为 bge-large-zh
**原因：** 快速验证流程，后续再优化性能

### 改动 3：数据库架构
**原计划：** Redis（对话记忆） + PostgreSQL（文档） + Redis Vector（向量）
**改为：** Redis（对话记忆） + PostgreSQL（文档 + 向量）
**原因：** 单一数据源，运维简单，查询高效

---

这就是 Step 3 的完整讲解。下一步我会帮你实现这些代码。有问题吗？
