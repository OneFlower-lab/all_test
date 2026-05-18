# FinMind - 多 Agent 智能投研分析平台

## 📋 项目概述

**FinMind** 是一个基于 Spring AI + LangGraph4j + LangChain4j + MCP 协议构建的**多 Agent 协作智能投研系统**。

### 核心功能
用户输入一个问题（如"分析贵州茅台近期走势并给出投资建议"），系统自动拆解任务、调度多个专业 Agent 协作完成：
- 📊 研报检索与分析
- 💹 实时行情数据查询
- 📈 技术面与基本面分析
- 📝 结构化投研报告生成
- 💡 投资建议与风险评估

**核心价值：** 替代投研分析师 60% 的重复性工作（读研报、查数据、写摘要）。

---

## 🏗️ 系统架构

```
┌────────────────────────────────────────────────────────────────┐
│                        前端（Vue3）                              │
│              聊天界面 / 报告展示 / 流式输出（SSE）                │
└───────────────────────────┬────────────────────────────────────┘
                            │ HTTP / SSE
                            ▼
┌────────────────────────────────────────────────────────────────┐
│                   Gateway 层（Spring Boot）                      │
│            认证鉴权 / 限流 / 路由 / 会话管理                      │
└───────────────────────────┬────────────────────────────────────┘
                            │
                            ▼
┌────────────────────────────────────────────────────────────────┐
│            Orchestrator（LangGraph4j 状态机编排）                 │
│                                                                  │
│   [意图识别] → [任务拆解] → [Agent调度] → [结果聚合] → [输出]    │
│                                                                  │
│   状态持久化 / Checkpoint / 条件分支 / 人工介入节点               │
└──────┬─────────────────┬─────────────────┬─────────────────────┘
       │                 │                 │
       ▼                 ▼                 ▼
┌────────────┐   ┌────────────┐   ┌────────────────┐
│ Research   │   │ Data       │   │ Report         │
│ Agent      │   │ Agent      │   │ Agent          │
│(Spring AI) │   │(LangChain4j)│  │(Spring AI)     │
│            │   │            │   │                │
│ 研报语义检索│   │ 实时行情查询│   │ 研报生成       │
│ 新闻摘要   │   │ 财务指标   │   │ 风险评估       │
│ 观点提取   │   │ 技术分析   │   │ 投资建议       │
└─────┬──────┘   └─────┬──────┘   └───────┬────────┘
      │                │                   │
      ▼                ▼                   ▼
┌────────────────────────────────────────────────────────────────┐
│                    MCP Tool Layer（MCP Server）                   │
│                                                                  │
│  [RAG知识库]  [股票数据API]  [新闻检索]  [Python推理服务]         │
│  [数据库查询]  [计算工具]    [文件导出]  [外部研报解析]           │
└──────┬─────────────────┬─────────────────┬─────────────────────┘
       │                 │                 │
       ▼                 ▼                 ▼
┌────────────┐   ┌────────────┐   ┌────────────────┐
│ 向量数据库  │   │ 股票API    │   │ Python微服务   │
│(Redis/PG)  │   │(Tushare等) │   │(Embedding/     │
│            │   │            │   │ Rerank/微调模型)│
└────────────┘   └────────────┘   └────────────────┘
```

---

## 🛠️ 技术栈清单

| 层级 | 技术选型 | 说明 |
|------|----------|------|
| **基础框架** | Spring Boot 3.3 + JDK 17 | 主体服务 |
| **AI框架(1)** | Spring AI 1.0 | ChatClient、Tool Calling、MCP Client/Server、Embedding |
| **AI框架(2)** | LangChain4j 0.36 | 对比实现、RAG Pipeline、Memory |
| **Agent编排** | LangGraph4j | 状态机、条件分支、Checkpoint、多Agent协作 |
| **MCP协议** | Spring AI MCP Starter | 工具标准化暴露、动态发现 |
| **向量数据库** | Redis Vector (RediSearch) | 研报/新闻向量存储与检索 |
| **关系数据库** | PostgreSQL + pgvector | 文档存储、向量存储 |
| **对话记忆** | Redis | 短期记忆(滑动窗口) + 长期记忆(摘要) |
| **流式输出** | SSE (WebFlux) | 实时流式返回 |
| **Python服务** | FastAPI | Embedding模型、Rerank模型、微调模型推理 |
| **前端** | Vue3 + TypeScript | 聊天界面、报告展示 |
| **数据源** | Tushare / AKShare | 股票行情、财务数据 |
| **构建工具** | Maven | 依赖管理 |
| **LLM** | DeepSeek API | 大语言模型推理 |

---

## 📦 核心模块详解

### 1. Orchestrator - 任务编排引擎（LangGraph4j）

**职责：** 接收用户请求，通过状态机编排多个 Agent 协作完成任务。

**状态机流程：**
```
START → 意图识别 → 任务拆解 → 并行调度Agent → 结果校验 → 聚合输出 → END
                                    ↓(失败)
                              重试/人工介入
```

**关键特性：**
- 使用 LangGraph4j 的 `StateGraph` 定义节点和边
- 条件边（Conditional Edge）：根据意图类型路由到不同 Agent 组合
- Checkpoint：任务中间状态持久化，支持断点恢复
- Human-in-the-loop：关键决策节点支持人工确认

---

### 2. Research Agent - 研报检索与分析（Spring AI）

**职责：** 从知识库中检索相关研报、新闻，提取关键观点。

**实现方式：**
- 使用 Spring AI ChatClient + RAG
- 通过 MCP Client 调用 RAG 知识库工具
- Prompt 工程：结构化提取观点、评级、目标价

**工具调用（通过MCP）：**
- `search_reports` - 语义检索研报
- `search_news` - 检索相关新闻
- `extract_viewpoints` - 提取分析师观点

---

### 3. Data Agent - 数据分析（LangChain4j）

**职责：** 获取实时行情、财务数据，进行技术分析和基本面分析。

**实现方式：**
- 使用 LangChain4j 的 `AiService` + `@Tool` 注解
- 调用 Python 微服务获取股票数据
- LLM 解读数据并生成分析结论

**工具调用（通过MCP）：**
- `get_stock_price` - 获取实时/历史行情
- `get_financial_data` - 获取财务报表数据
- `calculate_indicators` - 计算技术指标（MA/MACD/RSI）
- `python_analysis` - 调用Python做复杂计算

---

### 4. Report Agent - 报告生成（Spring AI）

**职责：** 汇总其他 Agent 的输出，生成结构化投研报告。

**输出格式：**
```json
{
  "summary": "一句话结论",
  "basic_analysis": "基本面分析...",
  "technical_analysis": "技术面分析...",
  "risk_warning": "风险提示...",
  "recommendation": "投资建议...",
  "confidence": 0.75,
  "sources": ["研报1", "新闻2"]
}
```

---

### 5. RAG 知识库模块

**职责：** 研报/新闻文档的解析、分块、向量化、检索。

**全链路设计：**
```
文档上传 → 格式解析(PDF/Word) → 智能分块 → Embedding向量化 → 存入向量数据库
                                                                      ↓
用户查询 → Query改写 → Embedding → 向量检索 → Rerank重排序 → 返回Top-K
```

**关键技术点：**
- **分块策略：** 按段落 + 滑动窗口，保留上下文
- **Embedding：** 调用 Spring AI EmbeddingModel（DeepSeek API）
- **检索：** PostgreSQL pgvector 做 ANN 近似最近邻检索
- **Rerank：** 调用 Python 微服务（bge-reranker）做精排
- **Query改写：** LLM 将用户问题改写为更适合检索的形式

**数据库表设计：**
```sql
-- 文档元数据表
CREATE TABLE document (
    id BIGINT PRIMARY KEY,
    doc_id VARCHAR(36) UNIQUE,
    file_name VARCHAR(255),
    file_type VARCHAR(10),
    file_size BIGINT,
    file_path VARCHAR(500),
    status VARCHAR(20),  -- uploading/processing/vectorized/failed
    chunk_count INT,
    created_at TIMESTAMP,
    updated_at TIMESTAMP
);

-- 文档分块表（带向量）
CREATE TABLE document_chunk (
    id BIGINT PRIMARY KEY,
    chunk_id VARCHAR(36) UNIQUE,
    doc_id VARCHAR(36),
    chunk_index INT,
    content TEXT,
    embedding vector(1536),  -- pgvector 1536维向量
    vectorized BOOLEAN,
    created_at TIMESTAMP
);

-- 创建向量索引加快检索
CREATE INDEX ON document_chunk USING ivfflat (embedding vector_cosine_ops);
```

---

### 6. MCP Server - 工具服务层

**职责：** 将所有外部工具以 MCP 协议标准化暴露，支持动态发现。

**工具清单：**
| 工具名 | 功能 | 数据源 |
|--------|------|--------|
| rag_search | 向量语义检索 | PostgreSQL Vector |
| stock_realtime | 实时行情 | Tushare API |
| stock_history | 历史K线 | Tushare API |
| financial_report | 财务报表 | Tushare API |
| news_search | 新闻检索 | 新闻API |
| python_compute | Python计算 | FastAPI服务 |
| report_export | 导出PDF | 本地生成 |

---

### 7. Python 微服务（FastAPI）

**职责：** 承载 Java 生态不擅长的 ML 推理任务。

**接口设计：**
```python
POST /embedding      # 文本向量化（bge-large-zh）
POST /rerank         # 重排序（bge-reranker-large）
POST /intent         # 意图分类（微调的小模型）
POST /stock_data     # 股票数据获取与预处理
```

**与Java的协作：**
- Java 通过 HTTP 调用 Python 服务
- Python 服务作为 MCP Tool 被注册
- 模型微调：使用 LoRA 微调一个意图识别小模型

---

### 8. 对话记忆管理

**设计：**
- **短期记忆：** 滑动窗口保留最近 N 轮对话（Redis List）
- **长期记忆：** LLM 定期将对话摘要压缩存储（Redis Hash）
- **用户画像记忆：** 记录用户关注的股票、风险偏好等

---

## 📊 API 接口清单

### 文档管理接口

#### 1. 上传文档
```
POST /api/documents/upload
Content-Type: multipart/form-data

参数：
- file: 要上传的文件（TXT/MD/PDF/Word）

返回：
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

#### 2. 查询文档状态
```
GET /api/documents/{docId}

返回：
{
  "status": "vectorized",
  "chunkCount": 3,
  "updatedAt": "2026-05-17T21:00:10"
}
```

### 分析接口

#### 3. 投研分析
```
GET /api/finmind/analyze?query=分析贵州茅台&sessionId=test001

返回：
{
  "summary": "贵州茅台近期走势向好...",
  "basic_analysis": "基本面分析...",
  "technical_analysis": "技术面分析...",
  "risk_warning": "风险提示...",
  "recommendation": "投资建议...",
  "confidence": 0.85,
  "sources": ["研报1", "新闻2"]
}
```

---

## 🚀 开发进度

### ✅ 已完成阶段

**Step 1: 项目基础结构重组**
- 多模块 Maven 工程搭建
- Spring Boot 3.3 + JDK 17 配置
- DeepSeek API 集成

**Step 2: MCP Server 工具层**
- 基础工具暴露
- 股票数据工具实现
- 新闻检索工具实现

**Step 3: RAG 知识库**
- ✅ 文档上传接口 (`POST /api/documents/upload`)
- ✅ 文档状态查询接口 (`GET /api/documents/{docId}`)
- ✅ 智能分块服务 (ChunkingService)
- ✅ 向量化服务 (VectorizationService)
- ✅ 语义检索服务 (RagSearchService)
- ✅ PostgreSQL + pgvector 数据库
- ✅ 异步处理流程

**Step 4: 多Agent并行执行**
- MyBatis-Plus 集成
- PostgreSQL 数据库配置
- 多Agent 并行调度框架

### 🔄 进行中

**Step 5: Research Agent + Data Agent 实现**
- Research Agent 研报检索
- Data Agent 数据分析
- Tool Calling 验证

### ⏳ 待完成

**Step 6:** LangGraph4j 编排多 Agent 协作
**Step 7:** 对话记忆（Redis）
**Step 8:** SSE 流式输出
**Step 9:** Python 微服务增强
**Step 10:** 前端界面（Vue3）

---

## 🧪 测试指南

### 环境准备

```bash
# 1. 启动 PostgreSQL
# 2. 创建数据库
createdb finmind

# 3. 执行 SQL 脚本
psql -U postgres -d finmind -f src/main/resources/db/step3_rag_schema.sql

# 4. 启动 Java 项目
mvn spring-boot:run
```

### 测试 RAG 上传接口

```bash
# 创建测试文档
cat > test_doc.md << 'EOF'
# 贵州茅台投研报告

## 公司概况
贵州茅台集团有限责任公司是中国白酒行业的龙头企业，成立于1951年。

## 财务数据
- 2023年营收同比增长15%
- 净利润同比增长12%
- ROE达到18.5%
- 资产负债率仅28%

## 技术面分析
近期股价呈现多头排列，5日均线上穿10日均线形成金叉。

## 投资建议
基于基本面和技术面分析，建议关注。
EOF

# 上传文档
curl -X POST http://localhost:9002/api/documents/upload \
  -F "file=@test_doc.md"

# 查询状态
curl http://localhost:9002/api/documents/{docId}
```

---

## 🎯 项目亮点

1. **多 Agent 协作架构** - 使用 LangGraph4j 实现状态机编排，支持条件分支和 Checkpoint
2. **MCP 协议标准化** - 工具标准化暴露与动态发现，解耦 Agent 与工具实现
3. **完整 RAG 链路** - 从文档上传到向量检索的全流程实现
4. **Java + Python 混合** - 各取所长，Java 做业务编排，Python 做 ML 推理
5. **模型微调能力** - 使用 LoRA 微调意图识别小模型
6. **流式输出支持** - SSE 实时流式返回分析结果
7. **对话记忆管理** - 短期 + 长期记忆，支持多轮对话

---

## 📚 参考资源

- [Spring AI 官方文档](https://spring.io/projects/spring-ai)
- [LangGraph4j GitHub](https://github.com/langchain4j/langgraph4j)
- [PostgreSQL pgvector](https://github.com/pgvector/pgvector)
- [DeepSeek API](https://platform.deepseek.com)
- [MCP 协议规范](https://modelcontextprotocol.io)

---

## 🔐 安全性考虑

1. **API Key 管理** - 使用环境变量存储敏感信息
2. **输入校验** - 所有用户输入都需要验证
3. **速率限制** - 防止 API 滥用
4. **数据加密** - 敏感数据加密存储
5. **访问控制** - 基于角色的权限管理

---

## 📝 开发规范

### 代码结构
```
src/main/java/com/example/aitest/
├── controller/          # API 接口层
├── service/            # 业务逻辑层
├── mapper/             # 数据访问层
├── entity/             # 数据实体
├── config/             # 配置类
├── tool/               # MCP 工具
└── util/               # 工具类
```

### 命名规范
- 类名：PascalCase（如 DocumentService）
- 方法名：camelCase（如 uploadDocument）
- 常量：UPPER_SNAKE_CASE（如 CHUNK_SIZE）
- 数据库表：snake_case（如 document_chunk）

### 日志规范
- 使用 Slf4j 注解 `@Slf4j`
- 关键操作使用 INFO 级别
- 错误使用 ERROR 级别
- 调试使用 DEBUG 级别

---

## 🤝 贡献指南

1. Fork 项目
2. 创建特性分支 (`git checkout -b feature/AmazingFeature`)
3. 提交更改 (`git commit -m 'Add some AmazingFeature'`)
4. 推送到分支 (`git push origin feature/AmazingFeature`)
5. 开启 Pull Request

---

## 📄 许可证

本项目采用 MIT 许可证。详见 LICENSE 文件。

---

**最后更新：** 2026-05-18
**项目状态：** 开发中 🚀
