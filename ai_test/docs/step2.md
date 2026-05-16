# Step 2：Function Calling（工具调用）- 详细学习指南

## 一、这一步做了什么？

**核心目标：** 让大模型从"只会聊天"变成"能动手查数据再回答"。

**之前（Step 1）：**
```
用户问："茅台最近怎么样？"
→ 大模型凭记忆瞎编一个回答（可能过时、不准确）
```

**现在（Step 2）：**
```
用户问："茅台最近怎么样？"
→ 大模型思考："我需要查股票数据"
→ 大模型自动调用 getRealtimePrice("600519")
→ 工具返回真实数据
→ 大模型基于真实数据生成回答
```

这就是 **Function Calling（函数调用）** 的核心价值。

---

## 二、Function Calling 是什么？

### 2.1 通俗解释

想象你问一个人："今天天气怎么样？"
- **没有工具的人：** "我猜大概是晴天吧"（瞎猜）
- **有手机的人：** 掏出手机查天气 App，然后告诉你准确结果

Function Calling 就是给大模型一部"手机"，让它能查真实数据。

### 2.2 工作流程

```
┌─────────────────────────────────────────────────────────────┐
│                    Function Calling 流程                      │
├─────────────────────────────────────────────────────────────┤
│                                                              │
│  1. 你告诉大模型："你有这些工具可以用"                          │
│     - getRealtimePrice: 查股票实时价格                        │
│     - searchNews: 搜新闻                                     │
│     - getFinancialData: 查财务数据                            │
│                                                             │
│  2. 用户提问："分析一下茅台"                                    │
│                                                              │
│  3. 大模型思考：                                              │
│     "用户想了解茅台，我需要查它的价格和财务数据"                  │
│     → 决定调用 getRealtimePrice("600519")                    │
│     → 决定调用 getFinancialData("600519")                    │
│                                                              │
│  4. 框架执行工具，把结果返回给大模型                            │
│                                                              │
│  5. 大模型基于工具返回的真实数据，生成最终回答                    │
│                                                              │
└─────────────────────────────────────────────────────────────┘
```

**关键点：** 大模型自己决定要不要调用工具、调用哪个工具、传什么参数。你不需要写 if-else 判断。

---

## 三、两种实现方式对比

我们项目同时展示了两种框架的 Function Calling 实现：

| 对比项 | Spring AI（ResearchAgent） | LangChain4j（DataAgent） |
|--------|---------------------------|--------------------------|
| 工具定义方式 | `Function<Request, Response>` + 配置类注册 | `@Tool` 注解直接标注方法 |
| 工具描述 | 在 ToolConfig 中用 `.withDescription()` | 在 `@Tool("描述")` 注解里 |
| 参数描述 | 通过 Record 字段名自动推断 | 用 `@P("描述")` 注解 |
| 绑定到 Agent | `.defaultFunctions(...)` | `.tools(new XxxTools())` |
| 代码量 | 较多（需要配置类） | 较少（注解即可） |
| 灵活性 | 高（可动态注册/取消） | 中等 |

---

## 四、Spring AI 方式详解（ResearchAgent 使用）

### 4.1 定义工具函数

```java
// StockTool.java

// 第一步：定义请求参数（用 Record，字段名就是参数名）
public record RealtimePriceRequest(String stockCode) {}

// 第二步：返回一个 Function<输入类型, 输出类型>
public Function<RealtimePriceRequest, String> getRealtimePrice() {
    return request -> {
        String stockCode = request.stockCode();
        return String.format("股票 %s 当前价格: 150.25", stockCode);
    };
}
```

**为什么用 Record？**
- Record 是 Java 16+ 的特性，自动生成构造函数、getter、equals、hashCode
- Spring AI 需要知道参数的类型和名称，Record 的字段名会被自动提取为参数描述
- 大模型看到的是：`{"stockCode": "600519"}` 这样的 JSON

### 4.2 注册工具到 Spring AI

```java
// ToolConfig.java

@Bean
public List<FunctionCallback> finmindFunctions() {
    return List.of(
        FunctionCallbackWrapper.builder(stockTool.getRealtimePrice())
                .withName("getRealtimePrice")           // 工具名（大模型看到的）
                .withDescription("获取股票实时行情...")    // 工具描述（大模型据此判断何时调用）
                .withInputType(StockTool.RealtimePriceRequest.class)  // 参数类型
                .build()
    );
}
```

**每个字段的作用：**
| 字段 | 作用 | 大模型怎么用它 |
|------|------|---------------|
| `withName` | 工具的唯一标识 | 大模型说"我要调用 getRealtimePrice" |
| `withDescription` | 工具的功能描述 | 大模型据此判断"这个工具能帮我解决当前问题吗？" |
| `withInputType` | 参数的 Java 类型 | 框架据此生成 JSON Schema 告诉大模型参数格式 |

### 4.3 绑定工具到 Agent

```java
// ResearchAgent.java

public ResearchAgent(ChatClient.Builder chatClientBuilder, List<FunctionCallback> finmindFunctions) {
    this.chatClient = chatClientBuilder
            .defaultSystem("你是一个专业的投研分析师...")
            .defaultFunctions(
                // 只给这个 Agent 它需要的工具（不是所有工具都给）
                finmindFunctions.stream()
                    .filter(f -> f.getName().equals("searchNews")
                            || f.getName().equals("searchKnowledgeBase"))
                    .map(FunctionCallback::getName)
                    .toArray(String[]::new)
            )
            .build();
}
```

**为什么要过滤？** 不同 Agent 有不同职责：
- ResearchAgent 只需要：搜新闻、查知识库
- DataAgent 只需要：查行情、查K线、查财务

给太多工具反而会让大模型"选择困难"。

---

## 五、LangChain4j 方式详解（DataAgent 使用）

### 5.1 定义工具（用 @Tool 注解）

```java
static class DataAgentTools {

    @Tool("获取指定股票的实时行情数据，包括当前价格、涨跌幅、成交量")
    public String getRealtimePrice(@P("股票代码，如 600519") String stockCode) {
        return String.format("股票 %s 当前价格: 150.25", stockCode);
    }
}
```

**注解说明：**
| 注解 | 作用 |
|------|------|
| `@Tool("描述")` | 标记这是一个工具，描述告诉大模型这个工具干什么 |
| `@P("描述")` | 描述参数的含义，帮助大模型知道该传什么值 |

### 5.2 创建 AiService 接口

```java
interface DataAnalystAssistant {
    @SystemMessage("你是一个专业的金融数据分析师...")
    String analyze(String query);
}
```

**AiService 是什么？** LangChain4j 的核心概念——你只需要定义一个接口，框架自动帮你：
1. 把用户消息发给大模型
2. 如果大模型要调用工具，自动执行
3. 把工具结果返回给大模型
4. 拿到最终回答返回给你

### 5.3 组装 Agent

```java
this.assistant = AiServices.builder(DataAnalystAssistant.class)
        .chatLanguageModel(chatLanguageModel)                    // 用哪个大模型
        .chatMemory(MessageWindowChatMemory.withMaxMessages(10)) // 记住最近10条消息
        .tools(new DataAgentTools())                             // 绑定工具
        .build();
```

**MessageWindowChatMemory：** 滑动窗口记忆，只保留最近 N 条消息。防止对话太长超出大模型的输入限制。

---

## 六、新增/修改的文件清单

| 文件 | 变化 | 说明 |
|------|------|------|
| `tool/StockTool.java` | 重写 | 改为 Function 方式，定义 Record 请求类 |
| `tool/NewsTool.java` | 重写 | 同上 |
| `tool/RagTool.java` | 重写 | 同上，注入 VectorStoreService |
| `config/ToolConfig.java` | 新增 | 注册所有工具为 FunctionCallback |
| `agent/ResearchAgent.java` | 修改 | 绑定 Spring AI Function Calling |
| `agent/DataAgent.java` | 重写 | 改用 LangChain4j AiServices + @Tool |

---

## 七、关键概念深入

### 7.1 Record（Java 16+）

```java
// 传统写法（需要 20+ 行）
public class RealtimePriceRequest {
    private String stockCode;
    public RealtimePriceRequest(String stockCode) { this.stockCode = stockCode; }
    public String getStockCode() { return stockCode; }
    // 还有 equals, hashCode, toString...
}

// Record 写法（1 行搞定）
public record RealtimePriceRequest(String stockCode) {}
```

Record 自动生成：构造函数、getter（`stockCode()` 而非 `getStockCode()`）、equals、hashCode、toString。

### 7.2 Function<T, R> 函数式接口

```java
// Function<输入类型, 输出类型> 是 Java 8 的函数式接口
Function<RealtimePriceRequest, String> func = request -> {
    return "结果: " + request.stockCode();
};

// 调用
String result = func.apply(new RealtimePriceRequest("600519"));
```

**为什么 Spring AI 要求返回 Function？** 因为框架需要：
1. 知道输入类型（生成 JSON Schema）
2. 知道输出类型（返回给大模型）
3. 能在需要时调用这个函数

### 7.3 @Bean 和依赖注入

```java
@Configuration
public class ToolConfig {
    @Bean
    public List<FunctionCallback> finmindFunctions() {
        return List.of(...);
    }
}
```

`@Bean` 的意思是："这个方法的返回值，请 Spring 帮我管理"。之后任何地方需要 `List<FunctionCallback>`，Spring 会自动把这个 Bean 注入进去。

---

## 八、调用链路图解

```
用户发送: "分析贵州茅台近期走势"
         │
         ▼
┌─ ChatController ─────────────────────────────────────────┐
│  接收请求，调用 OrchestratorService                        │
└──────────────────────────────────────────────────────────┘
         │
         ▼
┌─ OrchestratorService ────────────────────────────────────┐
│  依次调用 ResearchAgent → DataAgent → ReportAgent         │
└──────────────────────────────────────────────────────────┘
         │
         ▼
┌─ ResearchAgent (Spring AI) ──────────────────────────────┐
│  1. 把用户问题 + 工具列表发给 DeepSeek                     │
│  2. DeepSeek 回复: "我要调用 searchNews('贵州茅台')"       │
│  3. 框架自动执行 NewsTool.searchNews()                    │
│  4. 把工具结果返回给 DeepSeek                             │
│  5. DeepSeek 基于新闻数据生成分析                          │
└──────────────────────────────────────────────────────────┘
         │
         ▼
┌─ DataAgent (LangChain4j) ────────────────────────────────┐
│  1. 把用户问题 + 工具列表发给 DeepSeek                     │
│  2. DeepSeek 回复: "我要调用 getRealtimePrice('600519')"  │
│  3. 框架自动执行 DataAgentTools.getRealtimePrice()        │
│  4. DeepSeek 可能继续调用 getFinancialData('600519')      │
│  5. 最终基于所有数据生成技术分析                            │
└──────────────────────────────────────────────────────────┘
         │
         ▼
┌─ ReportAgent ────────────────────────────────────────────┐
│  汇总 ResearchAgent + DataAgent 的结果，生成完整报告       │
└──────────────────────────────────────────────────────────┘
```

---

## 九、大模型是怎么"知道"有哪些工具的？

当你调用大模型 API 时，实际发送的请求大概长这样：

```json
{
  "model": "deepseek-chat",
  "messages": [
    {"role": "system", "content": "你是一个专业的投研分析师..."},
    {"role": "user", "content": "分析贵州茅台"}
  ],
  "tools": [
    {
      "type": "function",
      "function": {
        "name": "searchNews",
        "description": "搜索与指定关键词相关的最新财经新闻",
        "parameters": {
          "type": "object",
          "properties": {
            "keyword": { "type": "string" }
          },
          "required": ["keyword"]
        }
      }
    }
  ]
}
```

大模型的回复可能是：
```json
{
  "choices": [{
    "message": {
      "role": "assistant",
      "tool_calls": [{
        "function": {
          "name": "searchNews",
          "arguments": "{\"keyword\": \"贵州茅台\"}"
        }
      }]
    }
  }]
}
```

**Spring AI / LangChain4j 帮你做的事：**
1. 把你定义的工具转换成上面的 JSON 格式
2. 发送给大模型
3. 解析大模型的 tool_calls 回复
4. 自动执行对应的 Java 方法
5. 把结果再发回给大模型
6. 循环直到大模型不再调用工具，给出最终回答

**你不需要手动处理这些 JSON，框架全部帮你搞定。**

---

## 十、常见问题

### Q1: 大模型会不会乱调用工具？
会有可能。所以工具的 `description` 要写清楚：
- 什么时候该用这个工具
- 输入应该是什么格式
- 能返回什么信息

描述越清晰，大模型调用越准确。

### Q2: 如果工具执行出错怎么办？
错误信息会返回给大模型，大模型通常会：
- 换个参数重试
- 或者告诉用户"暂时无法获取数据"

### Q3: 一次对话中大模型能调用多次工具吗？
可以。大模型可以：
- 先调用 A 工具，看到结果后再调用 B 工具
- 一次性调用多个工具（并行）
- 根据工具结果决定是否需要更多信息

### Q4: 为什么 DataAgent 的工具定义在内部类里？
这是一种设计选择：
- 工具和 Agent 强绑定时，放内部类更内聚
- 工具需要被多个 Agent 共享时，放独立类更好（如 StockTool）

---

## 十一、下一步预告（Step 3）

当前工具返回的都是**模拟数据**（写死的字符串）。Step 3 会：
1. 对接真实股票数据 API（如 AKShare）
2. 让工具返回真实的实时行情和财务数据
3. 可能加入数据缓存，避免频繁调用外部 API

这样系统就从"能调用工具但数据是假的"变成"能查到真实数据"了。
