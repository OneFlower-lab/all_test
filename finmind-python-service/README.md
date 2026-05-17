# README.md - Python 数据服务使用说明

## FinMind Python 数据服务

这是一个 FastAPI 微服务，用于调用 Tushare API 获取股票数据。

### 项目结构

```
finmind-python-service/
├── app.py                      # FastAPI 主程序
├── config.py                   # 配置文件（Tushare Token）
├── requirements.txt            # Python 依赖
├── models/
│   └── schemas.py              # 数据模型定义
├── services/
│   └── tushare_service.py      # Tushare 数据服务
└── README.md                   # 本文件
```

### 快速开始

#### 1. 安装依赖

```bash
pip install -r requirements.txt
```

#### 2. 启动服务

```bash
python app.py
```

或者使用 uvicorn：

```bash
uvicorn app:app --host 0.0.0.0 --port 8001 --reload
```

服务将在 `http://localhost:8001` 启动

#### 3. 查看 API 文档

启动后访问：
- Swagger UI: `http://localhost:8001/docs`
- ReDoc: `http://localhost:8001/redoc`

---

## API 接口列表

### 1. 健康检查

```
GET /health
```

**响应：**
```json
{
  "status": "ok",
  "message": "FinMind Python 服务运行正常"
}
```

---

### 2. 获取股票列表

```
GET /api/stock/list?exchange=SSE&list_status=L
```

**参数：**
- `exchange` (可选): SSE=上海 SZSE=深圳
- `list_status` (可选): L=上市 D=退市 P=暂停上市，默认 L

**响应：**
```json
[
  {
    "ts_code": "600519.SH",
    "symbol": "600519",
    "name": "贵州茅台",
    "area": "贵州",
    "industry": "白酒",
    "list_date": "20010427"
  }
]
```

---

### 3. 获取单个股票信息

```
GET /api/stock/info/{ts_code}
```

**参数：**
- `ts_code`: 股票代码，如 `600519.SH`

**响应：**
```json
{
  "ts_code": "600519.SH",
  "symbol": "600519",
  "name": "贵州茅台",
  "area": "贵州",
  "industry": "白酒",
  "list_date": "20010427"
}
```

---

### 4. 获取日 K 线数据

```
POST /api/kline/daily
```

**请求体：**
```json
{
  "ts_code": "600519.SH",
  "start_date": "20240101",
  "end_date": "20240131",
  "limit": 100
}
```

**参数说明：**
- `ts_code` (必填): 股票代码
- `start_date` (可选): 开始日期，格式 YYYYMMDD
- `end_date` (可选): 结束日期，格式 YYYYMMDD
- `limit` (可选): 最近 N 条记录，默认 100

**响应：**
```json
[
  {
    "trade_date": "20240131",
    "ts_code": "600519.SH",
    "open": 2150.0,
    "high": 2180.5,
    "low": 2140.0,
    "close": 2175.25,
    "vol": 1234567.0,
    "amount": 2680000.0
  }
]
```

---

### 5. 获取财务数据

```
POST /api/financial/data
```

**请求体：**
```json
{
  "ts_code": "600519.SH"
}
```

**响应：**
```json
[
  {
    "ts_code": "600519.SH",
    "ann_date": "20240430",
    "revenue": 50000000000.0,
    "profit": 15000000000.0,
    "roe": 0.25,
    "pe": 35.5
  }
]
```

---

### 6. 获取实时行情

```
POST /api/price/realtime
```

**请求体：**
```json
{
  "ts_code": "600519.SH"
}
```

**响应：**
```json
{
  "ts_code": "600519.SH",
  "trade_date": "20240131",
  "close": 2175.25,
  "vol": 1234567.0,
  "amount": 2680000.0
}
```

---

### 7. 获取新闻

```
GET /api/news/{ts_code}?limit=10
```

**参数：**
- `ts_code`: 股票代码
- `limit` (可选): 最近 N 条新闻，默认 10

**响应：**
```json
[
  {
    "ts_code": "600519.SH",
    "ann_date": "20240131",
    "title": "贵州茅台发布财报",
    "content": "...",
    "channels": "新浪财经"
  }
]
```

---

### 8. 获取技术指标

```
GET /api/indicators/{ts_code}?limit=100
```

**参数：**
- `ts_code`: 股票代码
- `limit` (可选): 最近 N 条，默认 100

**响应：**
```json
[
  {
    "trade_date": "20240131",
    "ts_code": "600519.SH",
    "close": 2175.25,
    "vol": 1234567.0,
    "ma5": 2165.0,
    "ma10": 2155.5,
    "ma20": 2145.25
  }
]
```

---

## Java 项目调用示例

### 使用 RestTemplate 调用

```java
@Service
public class StockDataService {

    private final RestTemplate restTemplate;
    private static final String PYTHON_SERVICE_URL = "http://localhost:8001";

    public StockDataService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    // 获取实时行情
    public Map<String, Object> getRealtimePrice(String tsCode) {
        String url = PYTHON_SERVICE_URL + "/api/price/realtime";
        Map<String, String> request = Map.of("ts_code", tsCode);
        return restTemplate.postForObject(url, request, Map.class);
    }

    // 获取 K 线数据
    public List<Map<String, Object>> getDailyKline(String tsCode, int limit) {
        String url = PYTHON_SERVICE_URL + "/api/kline/daily";
        Map<String, Object> request = Map.of(
            "ts_code", tsCode,
            "limit", limit
        );
        return restTemplate.postForObject(url, request, List.class);
    }

    // 获取财务数据
    public List<Map<String, Object>> getFinancialData(String tsCode) {
        String url = PYTHON_SERVICE_URL + "/api/financial/data";
        Map<String, String> request = Map.of("ts_code", tsCode);
        return restTemplate.postForObject(url, request, List.class);
    }
}
```

---

## 配置说明

编辑 `config.py` 修改配置：

```python
# Tushare API Token（从个人中心获取）
TUSHARE_TOKEN = "your_token_here"

# FastAPI 服务配置
API_HOST = "0.0.0.0"
API_PORT = 8001

# 日志级别
LOG_LEVEL = "INFO"
```

---

## 常见问题

### Q: 如何获取 Tushare Token？
A: 访问 https://www.tushare.pro，注册后在个人中心获取 Token。

### Q: 股票代码格式是什么？
A: 格式为 `{代码}.{交易所}`，如：
- `600519.SH` - 贵州茅台（上海）
- `000858.SZ` - 五粮液（深圳）

### Q: 如何查询所有股票代码？
A: 调用 `/api/stock/list` 接口获取完整列表。

### Q: 数据更新频率是多少？
A: 取决于 Tushare 的更新频率，通常日 K 线数据每天收盘后更新。

---

## 故障排查

### 连接超时
- 检查网络连接
- 检查 Tushare Token 是否正确
- 检查防火墙设置

### 数据为空
- 确认股票代码格式正确
- 确认股票已上市
- 检查日期范围是否正确

### API 限流
- Tushare 有请求频率限制
- 建议添加缓存机制
- 可升级 Tushare 会员获得更高限额

---

## 许可证

MIT
