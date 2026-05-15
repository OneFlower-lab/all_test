Step 1: 项目基础结构重组（包结构、配置）
Step 2: 实现第一个 MCP Tool（股票数据查询）
Step 3: Spring AI Tool Calling（让 LLM 能调用工具）
Step 4: RAG 知识库（文档上传 → 向量检索）
Step 5: 实现 Research Agent + Data Agent
Step 6: LangGraph4j 编排多 Agent 协作
Step 7: 对话记忆（Redis）
Step 8: SSE 流式输出
Step 9: Python 微服务（Embedding/Rerank）
Step 10: 前端界面

# FinMind - 多 Agent 智能投研分析平台

## 一、项目定位

基于 Spring AI + LangGraph4j + LangChain4j + MCP 协议构建的多 Agent 协作智能投研系统。
用户输入一个问题（如"分析贵州茅台近期走势并给出投资建议"），系统自动拆解任务、调度多个专业 Agent 协作完成研报检索、数据分析、风险评估、报告生成，最终输出结构化投研报告。

**核心价值：** 替代投研分析师 60% 的重复性工作（读研报、查数据、写摘要）。

---

## 二、系统架构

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

## 三、技术栈清单

| 层级 | 技术选型 | 说明 |
|------|----------|------|
| 基础框架 | Spring Boot 3.3 + JDK 17 | 主体服务 |
| AI框架(1) | Spring AI 1.0 | ChatClient、Tool Calling、MCP Client/Server、Embedding |
| AI框架(2) | LangChain4j 0.36 | 对比实现、RAG Pipeline、Memory |
| Agent编排 | LangGraph4j | 状态机、条件分支、Checkpoint、多Agent协作 |
| MCP协议 | Spring AI MCP Starter | 工具标准化暴露、动态发现 |
| 向量数据库 | Redis Vector (RediSearch) | 研报/新闻向量存储与检索 |
| 对话记忆 | Redis | 短期记忆(滑动窗口) + 长期记忆(摘要) |
| 流式输出 | SSE (WebFlux) | 实时流式返回 |
| Python服务 | FastAPI | Embedding模型、Rerank模型、微调模型推理 |
| 前端 | Vue3 + TypeScript | 聊天界面、报告展示 |
| 数据源 | Tushare / AKShare | 股票行情、财务数据 |
| 构建工具 | Maven | 依赖管理 |

---

## 四、核心模块详细设计

### 4.1 Orchestrator - 任务编排引擎（LangGraph4j）

**职责：** 接收用户请求，通过状态机编排多个 Agent 协作完成任务。

**状态机流程：**
```
START → 意图识别 → 任务拆解 → 并行调度Agent → 结果校验 → 聚合输出 → END
                                    ↓(失败)
                              重试/人工介入
```

**关键设计：**
- 使用 LangGraph4j 的 `StateGraph` 定义节点和边
- 条件边（Conditional Edge）：根据意图类型路由到不同 Agent 组合
- Checkpoint：任务中间状态持久化，支持断点恢复
- Human-in-the-loop：关键决策节点支持人工确认

**面试考点：** ReAct模式、状态机设计、Agent通信机制、容错重试策略

---

### 4.2 Research Agent - 研报检索与分析（Spring AI）

**职责：** 从知识库中检索相关研报、新闻，提取关键观点。

**实现：**
- 使用 Spring AI ChatClient + RAG
- 通过 MCP Client 调用 RAG 知识库工具
- Prompt 工程：结构化提取观点、评级、目标价

**工具调用（通过MCP）：**
- `search_reports` - 语义检索研报
- `search_news` - 检索相关新闻
- `extract_viewpoints` - 提取分析师观点

---

### 4.3 Data Agent - 数据分析（LangChain4j）

**职责：** 获取实时行情、财务数据，进行技术分析和基本面分析。

**实现：**
- 使用 LangChain4j 的 `AiService` + `@Tool` 注解
- 调用 Python 微服务获取股票数据
- LLM 解读数据并生成分析结论

**工具调用（通过MCP）：**
- `get_stock_price` - 获取实时/历史行情
- `get_financial_data` - 获取财务报表数据
- `calculate_indicators` - 计算技术指标（MA/MACD/RSI）
- `python_analysis` - 调用Python做复杂计算

---

### 4.4 Report Agent - 报告生成（Spring AI）

**职责：** 汇总其他 Agent 的输出，生成结构化投研报告。

**实现：**
- 接收 Research Agent 和 Data Agent 的结果
- 使用 Spring AI ChatClient 生成结构化报告
- 包含：摘要、基本面分析、技术面分析、风险提示、投资建议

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

### 4.5 MCP Server - 工具服务层

**职责：** 将所有外部工具以 MCP 协议标准化暴露，支持动态发现。

**实现：**
- 使用 `spring-ai-mcp-server-spring-boot-starter`
- 每个工具定义为一个 `@Tool` 方法
- Agent 通过 MCP Client 动态发现并调用工具

**工具清单：**
| 工具名 | 功能 | 数据源 |
|--------|------|--------|
| rag_search | 向量语义检索 | Redis Vector |
| stock_realtime | 实时行情 | Tushare API |
| stock_history | 历史K线 | Tushare API |
| financial_report | 财务报表 | Tushare API |
| news_search | 新闻检索 | 新闻API |
| python_compute | Python计算 | FastAPI服务 |
| report_export | 导出PDF | 本地生成 |

**面试考点：** MCP协议原理、工具注册与发现、JSON-RPC通信、安全性设计

---

### 4.6 RAG 知识库模块

**职责：** 研报/新闻文档的解析、分块、向量化、检索。

**全链路设计：**
```
文档上传 → 格式解析(PDF/Word) → 智能分块 → Embedding向量化 → 存入向量数据库
                                                                      ↓
用户查询 → Query改写 → Embedding → 向量检索 → Rerank重排序 → 返回Top-K
```

**关键技术点：**
- **分块策略：** 按段落 + 滑动窗口，保留上下文
- **Embedding：** 调用 Python 微服务（bge-large-zh 模型）
- **检索：** Redis Vector 做 ANN 近似最近邻检索
- **Rerank：** 调用 Python 微服务（bge-reranker）做精排
- **Query改写：** LLM 将用户问题改写为更适合检索的形式

**面试考点：** 分块策略选择、Embedding模型选型、向量检索原理、Rerank必要性、幻觉控制

---

### 4.7 Python 微服务（FastAPI）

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
- 模型微调：使用 LoRA 微调一个意图识别小模型（展示微调能力）

**面试考点：** 跨语言服务协作、模型部署、LoRA微调原理、推理优化

---

### 4.8 对话记忆管理

**设计：**
- **短期记忆：** 滑动窗口保留最近 N 轮对话（Redis List）
- **长期记忆：** LLM 定期将对话摘要压缩存储（Redis Hash）
- **用户画像记忆：** 记录用户关注的股票、风险偏好等

**面试考点：** 记忆窗口策略、Token 控制、摘要压缩算法

---

## 五、开发步骤（按阶段推进）

### 第一阶段：基础架构搭建（1-2天）

1. 项目结构重构，建立多模块 Maven 工程
   - `finmind-gateway` - 网关层
   - `finmind-orchestrator` - 编排层
   - `finmind-agent` - Agent 实现
   - `finmind-mcp-server` - MCP 工具服务
   - `finmind-common` - 公共模块
2. 引入依赖：Spring AI 1.0、LangGraph4j、LangChain4j、Redis
3. 配置 DeepSeek API 连接
4. 搭建基础 Spring Boot 启动框架

### 第二阶段：MCP Server 工具层（2-3天）

1. 搭建 MCP Server，暴露基础工具
2. 实现 `stock_realtime` 工具（对接 Tushare/AKShare）
3. 实现 `news_search` 工具（对接新闻 API）
4. 实现 `rag_search` 工具（先用内存向量存储，后续替换 Redis）
5. 编写 MCP Client 测试，验证工具发现与调用

### 第三阶段：RAG 知识库（2-3天）

1. 搭建 Python FastAPI 服务（Embedding + Rerank）
2. 实现文档上传接口（PDF 解析）
3. 实现智能分块逻辑
4. 对接 Redis Vector 存储
5. 实现语义检索 + Rerank 全链路
6. 将 RAG 注册为 MCP Tool

### 第四阶段：Agent 实现（3-4天）

1. 实现 Research Agent（Spring AI + RAG 工具调用）
2. 实现 Data Agent（LangChain4j + 股票数据工具调用）
3. 实现 Report Agent（Spring AI + 结构化输出）
4. 每个 Agent 独立测试，验证 Tool Calling 正确性

### 第五阶段：LangGraph4j 编排（2-3天）

1. 定义状态图（StateGraph）节点和边
2. 实现意图识别节点
3. 实现任务拆解节点
4. 实现条件路由（根据任务类型分发到不同 Agent 组合）
5. 实现结果聚合节点
6. 添加 Checkpoint 持久化
7. 集成测试：端到端验证多 Agent 协作流程

### 第六阶段：流式输出 + 对话记忆（1-2天）

1. 实现 SSE 流式响应接口
2. 实现短期记忆（滑动窗口）
3. 实现长期记忆（摘要压缩）
4. 对话上下文注入到 Agent Prompt

### 第七阶段：Python 微服务增强（2-3天）

1. 部署 bge-large-zh Embedding 模型
2. 部署 bge-reranker-large 重排序模型
3. 使用 LoRA 微调一个意图识别小模型
4. 模型推理接口优化（batch、缓存）

### 第八阶段：前端 + 联调（2-3天）

1. Vue3 聊天界面（支持 SSE 流式显示）
2. 研报展示页面（结构化报告渲染）
3. 文档上传页面
4. 前后端联调

### 第九阶段：优化与完善（1-2天）

1. Prompt 优化（减少幻觉、提高输出质量）
2. 异常处理与重试机制
3. 性能优化（缓存、并发）
4. 安全性（API Key 管理、输入校验）

---

## 六、面试话术准备

### 必问问题与回答要点

| 问题 | 回答方向 |
|------|----------|
| 为什么用多Agent而不是单Agent？ | 单Agent上下文爆炸、职责不清；多Agent各司其职、可独立迭代 |
| MCP协议解决了什么问题？ | 工具标准化、动态发现、解耦Agent与工具实现 |
| LangGraph4j vs 手写编排？ | 状态持久化、条件分支、可视化、Checkpoint恢复 |
| RAG为什么需要Rerank？ | 向量检索是粗排（语义相似），Rerank是精排（相关性） |
| 为什么Java+Python混合？ | Java做业务编排和服务治理，Python做ML推理，各取所长 |
| 微调的意义？ | 通用大模型做意图识别成本高、延迟大，微调小模型更快更准更省钱 |
| Spring AI vs LangChain4j 怎么选？ | Spring AI生态集成好（MCP/向量库），LangChain4j灵活度高，项目中对比使用 |

---

## 七、项目亮点总结（简历描述）

> 基于 Spring AI + LangGraph4j + LangChain4j 构建多 Agent 智能投研分析平台。采用 LangGraph4j 状态机编排 Research/Data/Report 三个专业 Agent 协作，通过 MCP 协议实现工具标准化暴露与动态发现，集成 RAG 全链路（分块/Embedding/向量检索/Rerank），Java + Python 跨语言协作完成模型推理与 LoRA 微调，支持 SSE 流式输出与多轮对话记忆管理。

---

## 八、风险与注意事项

1. **API 费用控制：** DeepSeek 相对便宜，但多 Agent 调用量大，注意设置 Token 上限
2. **股票数据合规：** 仅用于学习展示，不构成投资建议（免责声明）
3. **模型幻觉：** RAG + 结构化 Prompt + 来源引用，三重控制幻觉
4. **开发优先级：** 先跑通核心链路（单Agent+单工具），再扩展多Agent协作
