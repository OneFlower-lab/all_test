# Step 1：项目基础结构重组 - 详细学习指南

## 一、为什么要做结构重组？

想象你在整理一个房间：
- 衣服放衣柜、书放书架、工具放工具箱
- 如果所有东西堆在一起，找东西很痛苦

代码也一样。**包（package）就是"抽屉"**，每个抽屉放同一类东西。这样：
1. 找代码快（知道去哪个包找）
2. 改代码安全（改一个包不会影响其他包）
3. 团队协作清晰（每人负责不同的包）

---

## 二、每个包（package）详解

### 2.1 model 包 —— "数据模板"

**作用：** 定义数据长什么样子，就像 Excel 表格的表头。

```java
// AgentResult.java - 每个Agent返回结果的统一格式
public class AgentResult {
    private String agentName;     // 哪个Agent产出的
    private String content;       // 具体内容
    private boolean success;      // 是否成功
    private String errorMessage;  // 失败原因
}
```

**类比：** 你去医院看病，每个科室（Agent）给你一张检查报告单（AgentResult），格式统一：科室名、检查结果、是否正常、异常说明。

**用到的注解：**
| 注解 | 来自 | 作用 |
|------|------|------|
| `@Data` | Lombok | 自动生成 getter/setter/toString，省得你手写 |
| `@Builder` | Lombok | 让你用 `AgentResult.builder().agentName("xxx").build()` 的方式创建对象 |
| `@NoArgsConstructor` | Lombok | 自动生成无参构造函数 |
| `@AllArgsConstructor` | Lombok | 自动生成全参构造函数 |

**Lombok 是什么？** 一个帮你少写"样板代码"的工具。没有它你要手写几十行 getter/setter，有了它一个注解搞定。

---

### 2.2 agent 包 —— "专家团队"

**作用：** 每个 Agent 是一个"专家"，有自己的专业领域和思考方式。

我们有 3 个 Agent：

| Agent | 职责 | 类比          |
|-------|------|-------------|
| ResearchAgent | 检索研报、新闻，提取观点 | 研究员，负责收集资料  |
| DataAgent | 分析股票数据、财务指标 | 数据分析师，负责看数字 |
| ReportAgent | 汇总所有分析，写报告 | 主编，负责整合成文   |

**ResearchAgent 代码解读：**

```java
@Component  // 告诉 Spring："请帮我管理这个类的实例"
public class ResearchAgent {

    private final ChatClient chatClient;  // Spring AI 提供的"对话客户端"

    // 构造函数注入：Spring 自动把 ChatClient.Builder 传进来
    public ResearchAgent(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder
                .defaultSystem("你是一个专业的投研分析师...")  // 设定Agent的"人设"
                .build();
    }

    public AgentResult analyze(String query) {
        // 调用大模型，把用户问题发过去，拿回答案
        String result = chatClient.prompt()
                .user(query)        // 用户的问题
                .call()             // 发送请求
                .content();         // 取出文本内容
        // 包装成统一格式返回
        return AgentResult.builder()
                .agentName("ResearchAgent")
                .content(result)
                .success(true)
                .build();
    }
}
```

**关键概念：**
- `@Component`：Spring 的"注册标签"。贴了这个标签，Spring 启动时会自动创建这个类的实例，放到"容器"里，别人需要时直接拿。
- `ChatClient`：Spring AI 提供的工具，帮你跟大模型（DeepSeek）对话。你不用自己写 HTTP 请求。
- `defaultSystem(...)`：设定 Agent 的"角色设定"。就像告诉 ChatGPT "你是一个xxx专家"。

**DataAgent 为什么用 LangChain4j？**
为了展示两种框架的对比：
- ResearchAgent 用 **Spring AI**（Spring 官方的 AI 框架）
- DataAgent 用 **LangChain4j**（社区流行的 AI 框架）

两者都能调用大模型，只是 API 风格不同。

---

### 2.3 tool 包 —— "工具箱"

**作用：** Agent 光靠"思考"不够，还需要"动手"获取真实数据。Tool 就是 Agent 能用的工具。

```java
@Component
public class StockTool {
    // 查实时股价
    public String getRealtimePrice(String stockCode) { ... }
    // 查历史K线
    public String getHistoryKline(String stockCode, String period) { ... }
    // 查财务数据
    public String getFinancialData(String stockCode) { ... }
}
```

**类比：** Agent 是厨师，Tool 是厨具。厨师（Agent）决定做什么菜，但需要用刀（StockTool）切菜、用锅（NewsTool）炒菜。

**当前状态：** 工具里返回的是模拟数据（写死的字符串），后续 Step 2 会对接真实 API。

**三个工具的分工：**
| 工具 | 干什么 | 后续对接 |
|------|--------|----------|
| StockTool | 查股票行情、K线、财务 | Tushare/AKShare API |
| NewsTool | 搜新闻、行业动态 | 新闻API |
| RagTool | 从知识库检索文档 | Redis 向量数据库 |

---

### 2.4 service 包 —— "项目经理"

**作用：** 协调多个 Agent 的工作流程，决定"谁先干、谁后干、结果怎么汇总"。

**OrchestratorService（编排服务）：**

```java
public AgentResult executeAnalysis(String query) {
    // 第1步：研究员收集资料
    AgentResult researchResult = researchAgent.analyze(...);
    
    // 第2步：数据分析师分析数据
    AgentResult dataResult = dataAgent.analyze(...);
    
    // 第3步：主编汇总写报告
    AgentResult reportResult = reportAgent.generateReport(results);
    
    return reportResult;
}
```

**当前是"顺序执行"**：A做完 → B做完 → C做完。后续 Step 6 会用 LangGraph4j 改成更智能的状态机（可以循环、分支、并行）。

**MemoryService（记忆服务）：**

```java
// 用 Map 存储每个用户的对话历史
private final Map<String, List<ChatMessage>> memoryStore = new ConcurrentHashMap<>();
```

**为什么需要记忆？** 没有记忆的话，每次对话大模型都不知道你之前说了什么。有了记忆，它能理解"上下文"。

**ConcurrentHashMap 是什么？** 线程安全的 HashMap。多个用户同时访问时不会出错。

---

### 2.5 rag 包 —— "资料室"

**RAG 是什么？** Retrieval-Augmented Generation（检索增强生成）。

**通俗解释：**
1. 你有一堆研报 PDF（知识库）
2. 用户问"茅台最近怎么样？"
3. 系统先从知识库里**检索**相关段落
4. 把检索到的段落 + 用户问题一起发给大模型
5. 大模型基于**真实资料**回答，而不是瞎编

**三个类的分工：**

```
用户上传PDF → DocumentLoader(解析) → DocumentSplitter(切块) → VectorStoreService(存储)
                                                                        ↓
用户提问 ← 大模型生成回答 ← 检索相关片段 ← VectorStoreService(检索)
```

| 类 | 作用 | 类比 |
|---|---|---|
| DocumentLoader | 把 PDF/Word 变成纯文本 | 把纸质书扫描成电子版 |
| DocumentSplitter | 把长文本切成小块（500字一块） | 把书拆成一页一页的卡片 |
| VectorStoreService | 存储和检索文档块 | 图书馆的索引系统 |

**为什么要切块？** 大模型有输入长度限制，不能把整本书塞进去。切成小块后，只检索最相关的几块发给大模型。

---

### 2.6 controller 包 —— "前台接待"

**作用：** 接收用户的 HTTP 请求，调用后端服务，返回结果。

```java
@RestController                    // 标记为 REST API 控制器
@RequestMapping("/api/finmind")    // 所有接口以 /api/finmind 开头
public class ChatController {

    @GetMapping("/analyze")        // GET /api/finmind/analyze?query=xxx
    public AgentResult analyze(@RequestParam String query, ...) {
        // 1. 记录用户消息
        // 2. 调用编排服务（多Agent协作）
        // 3. 记录AI回复
        // 4. 返回结果
    }
}
```

**注解解释：**
| 注解 | 作用 |
|------|------|
| `@RestController` | 告诉 Spring 这是一个 API 接口类，返回 JSON |
| `@RequestMapping("/api/finmind")` | 设定 URL 前缀 |
| `@GetMapping("/analyze")` | 处理 GET 请求 |
| `@RequestParam` | 从 URL 参数中取值（?query=xxx） |

---

### 2.7 config 包 —— "装修设计图"

**作用：** 告诉 Spring 怎么创建和配置各种组件。

`LangChain4jConfig` 做的事：读取配置文件里的 API Key、URL，创建一个 LangChain4j 的对话模型实例。

---

## 三、pom.xml 新增依赖解释

| 依赖 | 作用 | 什么时候真正用到 |
|------|------|-----------------|
| `spring-boot-starter-data-redis` | 连接 Redis 数据库 | Step 7（对话记忆持久化） |
| `spring-boot-starter-webflux` | 支持响应式编程和 SSE 流式输出 | Step 8（打字机效果） |
| `jackson-databind` | JSON 序列化/反序列化 | 全程都用 |
| `langgraph4j`（已注释） | 多Agent状态机编排 | Step 6 |

---

## 四、application.yml 配置解释

```yaml
server:
  port: 9002                    # 项目启动在 9002 端口

spring:
  profiles:
    active: secret              # 激活 application-secret.yml（存放API Key）
  ai:
    openai:
      api-key: ${deepseek.api-key}   # 从 secret 配置读取
      base-url: https://api.deepseek.com  # DeepSeek 的 API 地址
      chat:
        options:
          model: deepseek-chat   # 使用的模型
          temperature: 0.7       # 创造性（0=死板，1=天马行空）
  data:
    redis:
      host: localhost            # Redis 地址
      port: 6379                 # Redis 端口

langchain4j:                     # LangChain4j 的配置（和 Spring AI 类似）
  open-ai:
    chat-model:
      api-key: ${deepseek.api-key}
      base-url: https://api.deepseek.com/v1
      model-name: deepseek-chat
      temperature: 0.7
```

---

## 五、Spring 核心概念速记

### 5.1 IoC 容器（控制反转）

**没有 Spring 时：**
```java
// 你要自己 new 所有对象，自己管理依赖关系
StockTool stockTool = new StockTool();
DataAgent dataAgent = new DataAgent(chatModel);
OrchestratorService service = new OrchestratorService(researchAgent, dataAgent, reportAgent);
```

**有了 Spring：**
```java
// 贴上 @Component/@Service，Spring 自动帮你创建和注入
@Service
public class OrchestratorService {
    // Spring 自动把 ResearchAgent 实例传进来
    public OrchestratorService(ResearchAgent researchAgent, ...) { }
}
```

### 5.2 常用注解速查

| 注解 | 贴在哪 | 作用 |
|------|--------|------|
| `@Component` | 类上 | "我是一个组件，请 Spring 管理我" |
| `@Service` | 类上 | 同 @Component，语义上表示"业务逻辑层" |
| `@RestController` | 类上 | "我是 API 接口" |
| `@Configuration` | 类上 | "我是配置类" |
| `@Bean` | 方法上 | "这个方法的返回值请 Spring 管理" |
| `@Value("${xxx}")` | 字段上 | "从配置文件读取值注入到这里" |

---

## 六、当前项目能做什么？

启动项目后，访问：
```
GET http://localhost:9002/api/finmind/analyze?query=分析贵州茅台近期走势
```

会发生：
1. ChatController 接收请求
2. OrchestratorService 依次调用 3 个 Agent
3. 每个 Agent 调用 DeepSeek 大模型
4. ReportAgent 汇总生成报告
5. 返回 JSON 格式的 AgentResult

---

## 七、下一步预告（Step 2）

当前 Tool 里都是假数据。Step 2 会：
1. 给 StockTool 加上 `@Tool` 注解（Spring AI 的 Function Calling）
2. 让大模型能**自己决定**什么时候调用工具
3. 对接真实股票数据 API

这样 Agent 就从"只会聊天"变成"能查数据再回答"了。
