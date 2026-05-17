# app.py - FastAPI 主程序

from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware
import logging
from typing import List, Optional

from config import API_HOST, API_PORT, LOG_LEVEL
from services.tushare_service import TushareService
from models.schemas import (
    StockBasicRequest, StockBasicResponse,
    DailyKlineRequest, DailyKlineResponse,
    FinancialDataRequest, FinancialDataResponse,
    RealtimePriceRequest, RealtimePriceResponse
)

# ===== 日志配置 =====
logging.basicConfig(
    level=LOG_LEVEL,
    format='%(asctime)s - %(name)s - %(levelname)s - %(message)s'
)
logger = logging.getLogger(__name__)

# ===== FastAPI 应用 =====
app = FastAPI(
    title="FinMind Python 数据服务",
    description="提供 Tushare 股票数据接口",
    version="1.0.0"
)

# ===== CORS 配置（允许 Java 项目跨域调用） =====
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# ===== 初始化 Tushare 服务 =====
try:
    tushare_service = TushareService()
    logger.info("Tushare 服务初始化成功")
except Exception as e:
    logger.error(f"Tushare 服务初始化失败: {e}")
    raise


# ===== 健康检查 =====
@app.get("/health")
async def health_check():
    """健康检查接口"""
    return {"status": "ok", "message": "FinMind Python 服务运行正常"}


# ===== 股票基础信息接口 =====

@app.get("/api/stock/list", response_model=List[StockBasicResponse])
async def get_stock_list(exchange: Optional[str] = None, list_status: str = "L"):
    """
    获取股票列表

    Args:
        exchange: 交易所 (SSE=上海 SZSE=深圳)
        list_status: 上市状态 (L=上市 D=退市 P=暂停上市)

    Returns:
        股票列表
    """
    try:
        stocks = tushare_service.get_stock_list(exchange=exchange, list_status=list_status)
        return stocks
    except Exception as e:
        logger.error(f"获取股票列表异常: {e}")
        raise HTTPException(status_code=500, detail=str(e))


@app.get("/api/stock/info/{ts_code}", response_model=StockBasicResponse)
async def get_stock_info(ts_code: str):
    """
    获取单个股票信息

    Args:
        ts_code: 股票代码，如 '600519.SH'（贵州茅台）

    Returns:
        股票信息
    """
    try:
        stock = tushare_service.get_stock_info(ts_code)
        if stock is None:
            raise HTTPException(status_code=404, detail=f"股票不存在: {ts_code}")
        return stock
    except HTTPException:
        raise
    except Exception as e:
        logger.error(f"获取股票信息异常: {e}")
        raise HTTPException(status_code=500, detail=str(e))


# ===== 日 K 线数据接口 =====

@app.post("/api/kline/daily", response_model=List[DailyKlineResponse])
async def get_daily_kline(request: DailyKlineRequest):
    """
    获取日 K 线数据

    Args:
        request: 查询请求
            - ts_code: 股票代码，如 '600519.SH'
            - start_date: 开始日期，格式 '20240101'
            - end_date: 结束日期，格式 '20240131'
            - limit: 最近 N 条记录

    Returns:
        K 线数据列表
    """
    try:
        klines = tushare_service.get_daily_kline(
            ts_code=request.ts_code,
            start_date=request.start_date,
            end_date=request.end_date,
            limit=request.limit
        )
        return klines
    except Exception as e:
        logger.error(f"获取 K 线数据异常: {e}")
        raise HTTPException(status_code=500, detail=str(e))


# ===== 财务数据接口 =====

@app.post("/api/financial/data", response_model=List[FinancialDataResponse])
async def get_financial_data(request: FinancialDataRequest):
    """
    获取财务数据

    Args:
        request: 查询请求
            - ts_code: 股票代码，如 '600519.SH'

    Returns:
        财务数据列表
    """
    try:
        financial = tushare_service.get_financial_data(ts_code=request.ts_code)
        return financial
    except Exception as e:
        logger.error(f"获取财务数据异常: {e}")
        raise HTTPException(status_code=500, detail=str(e))


# ===== 实时行情接口 =====

@app.post("/api/price/realtime", response_model=RealtimePriceResponse)
async def get_realtime_price(request: RealtimePriceRequest):
    """
    获取实时行情（最新一条日 K 线）

    Args:
        request: 查询请求
            - ts_code: 股票代码，如 '600519.SH'

    Returns:
        实时行情数据
    """
    try:
        price = tushare_service.get_realtime_price(ts_code=request.ts_code)
        if price is None:
            raise HTTPException(status_code=404, detail=f"无实时行情数据: {request.ts_code}")
        return price
    except HTTPException:
        raise
    except Exception as e:
        logger.error(f"获取实时行情异常: {e}")
        raise HTTPException(status_code=500, detail=str(e))


# ===== 新闻接口 =====

@app.get("/api/news/{ts_code}")
async def get_news(ts_code: str, limit: int = 10):
    """
    获取股票相关新闻

    Args:
        ts_code: 股票代码，如 '600519.SH'
        limit: 最近 N 条新闻

    Returns:
        新闻列表
    """
    try:
        news = tushare_service.get_news(ts_code=ts_code, limit=limit)
        return news
    except Exception as e:
        logger.error(f"获取新闻异常: {e}")
        raise HTTPException(status_code=500, detail=str(e))


# ===== 技术指标接口 =====

@app.get("/api/indicators/{ts_code}")
async def get_technical_indicators(ts_code: str, limit: int = 100):
    """
    获取技术指标（MA、MACD、RSI 等）

    Args:
        ts_code: 股票代码
        limit: 最近 N 条

    Returns:
        技术指标数据
    """
    try:
        indicators = tushare_service.get_technical_indicators(ts_code=ts_code, limit=limit)
        return indicators
    except Exception as e:
        logger.error(f"获取技术指标异常: {e}")
        raise HTTPException(status_code=500, detail=str(e))


# ===== 启动脚本 =====
if __name__ == "__main__":
    import uvicorn
    logger.info(f"启动 FastAPI 服务: {API_HOST}:{API_PORT}")
    uvicorn.run(app, host=API_HOST, port=API_PORT)
