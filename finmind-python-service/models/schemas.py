# models/schemas.py - 数据模型定义

from pydantic import BaseModel
from typing import Optional, List

# ===== 请求模型 =====

class StockBasicRequest(BaseModel):
    """股票基础信息查询请求"""
    ts_code: Optional[str] = None
    name: Optional[str] = None
    exchange: Optional[str] = None
    list_status: Optional[str] = "L"  # L=上市 D=退市 P=暂停上市


class DailyKlineRequest(BaseModel):
    """日 K 线数据查询请求"""
    ts_code: str  # 必填，如 '600519.SH'
    start_date: Optional[str] = None  # 格式 '20240101'
    end_date: Optional[str] = None    # 格式 '20240131'
    limit: Optional[int] = 100        # 最近 N 条


class FinancialDataRequest(BaseModel):
    """财务数据查询请求"""
    ts_code: str  # 必填


class RealtimePriceRequest(BaseModel):
    """实时行情查询请求"""
    ts_code: str  # 必填


# ===== 响应模型 =====

class StockBasicResponse(BaseModel):
    """股票基础信息响应"""
    ts_code: str
    symbol: str
    name: str
    area: Optional[str] = None
    industry: Optional[str] = None
    list_date: Optional[str] = None


class DailyKlineResponse(BaseModel):
    """日 K 线数据响应"""
    trade_date: str
    ts_code: str
    open: float
    high: float
    low: float
    close: float
    vol: float
    amount: float


class FinancialDataResponse(BaseModel):
    """财务数据响应"""
    ts_code: str
    ann_date: str
    revenue: Optional[float] = None
    profit: Optional[float] = None
    roe: Optional[float] = None
    pe: Optional[float] = None


class RealtimePriceResponse(BaseModel):
    """实时行情响应"""
    ts_code: str
    trade_date: str
    close: float
    vol: float
    amount: float
