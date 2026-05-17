# services/tushare_service.py - Tushare 数据服务

import tushare as ts
import pandas as pd
from config import TUSHARE_TOKEN
from typing import List, Dict, Optional
import logging

logger = logging.getLogger(__name__)


class TushareService:
    """Tushare 数据服务类"""

    def __init__(self):
        """初始化 Tushare API"""
        try:
            self.pro = ts.pro_api(TUSHARE_TOKEN)
            logger.info("Tushare API 初始化成功")
        except Exception as e:
            logger.error(f"Tushare API 初始化失败: {e}")
            raise

    # ===== 股票基础信息 =====

    def get_stock_list(self, exchange: Optional[str] = None, list_status: str = "L") -> List[Dict]:
        """
        获取所有股票列表

        Args:
            exchange: 交易所 (SSE=上海 SZSE=深圳)
            list_status: 上市状态 (L=上市 D=退市 P=暂停上市)

        Returns:
            股票列表
        """
        try:
            df = self.pro.stock_basic(
                exchange=exchange if exchange else "",
                list_status=list_status,
                fields=['ts_code', 'symbol', 'name', 'area', 'industry', 'list_date']
            )
            logger.info(f"获取股票列表成功，共 {len(df)} 条")
            return df.to_dict('records')
        except Exception as e:
            logger.error(f"获取股票列表失败: {e}")
            raise

    def get_stock_info(self, ts_code: str) -> Optional[Dict]:
        """
        获取单个股票信息

        Args:
            ts_code: 股票代码，如 '600519.SH'（贵州茅台）

        Returns:
            股票信息
        """
        try:
            df = self.pro.stock_basic(
                ts_code=ts_code,
                fields=['ts_code', 'symbol', 'name', 'area', 'industry', 'list_date']
            )
            if len(df) > 0:
                logger.info(f"获取股票信息成功: {ts_code}")
                return df.to_dict('records')[0]
            else:
                logger.warning(f"股票不存在: {ts_code}")
                return None
        except Exception as e:
            logger.error(f"获取股票信息失败: {e}")
            raise

    # ===== 日 K 线数据 =====

    def get_daily_kline(
        self,
        ts_code: str,
        start_date: Optional[str] = None,
        end_date: Optional[str] = None,
        limit: int = 100
    ) -> List[Dict]:
        """
        获取日 K 线数据

        Args:
            ts_code: 股票代码，如 '600519.SH'
            start_date: 开始日期，格式 '20240101'
            end_date: 结束日期，格式 '20240131'
            limit: 最近 N 条记录（如果不指定 start_date/end_date）

        Returns:
            K 线数据列表
        """
        try:
            df = self.pro.daily(
                ts_code=ts_code,
                start_date=start_date if start_date else "",
                end_date=end_date if end_date else "",
                limit=limit,
                fields=['trade_date', 'ts_code', 'open', 'high', 'low', 'close', 'vol', 'amount']
            )
            logger.info(f"获取 K 线数据成功: {ts_code}，共 {len(df)} 条")
            return df.to_dict('records')
        except Exception as e:
            logger.error(f"获取 K 线数据失败: {e}")
            raise

    # ===== 财务数据 =====

    def get_financial_data(self, ts_code: str) -> List[Dict]:
        """
        获取财务数据（主营业务数据）

        Args:
            ts_code: 股票代码，如 '600519.SH'

        Returns:
            财务数据列表
        """
        try:
            df = self.pro.fina_mainbz(
                ts_code=ts_code,
                fields=['ts_code', 'ann_date', 'revenue', 'profit', 'roe', 'pe']
            )
            logger.info(f"获取财务数据成功: {ts_code}，共 {len(df)} 条")
            return df.to_dict('records')
        except Exception as e:
            logger.error(f"获取财务数据失败: {e}")
            raise

    # ===== 实时行情 =====

    def get_realtime_price(self, ts_code: str) -> Optional[Dict]:
        """
        获取实时行情（最新一条日 K 线）

        Args:
            ts_code: 股票代码，如 '600519.SH'

        Returns:
            实时行情数据
        """
        try:
            df = self.pro.daily(
                ts_code=ts_code,
                limit=1,
                fields=['trade_date', 'ts_code', 'open', 'high', 'low', 'close', 'vol', 'amount']
            )
            if len(df) > 0:
                logger.info(f"获取实时行情成功: {ts_code}")
                return df.to_dict('records')[0]
            else:
                logger.warning(f"无实时行情数据: {ts_code}")
                return None
        except Exception as e:
            logger.error(f"获取实时行情失败: {e}")
            raise

    # ===== 新闻数据 =====

    def get_news(self, ts_code: str, limit: int = 10) -> List[Dict]:
        """
        获取股票相关新闻

        Args:
            ts_code: 股票代码，如 '600519.SH'
            limit: 最近 N 条新闻

        Returns:
            新闻列表
        """
        try:
            df = self.pro.news(
                ts_code=ts_code,
                limit=limit,
                fields=['ts_code', 'ann_date', 'title', 'content', 'channels']
            )
            logger.info(f"获取新闻成功: {ts_code}，共 {len(df)} 条")
            return df.to_dict('records')
        except Exception as e:
            logger.error(f"获取新闻失败: {e}")
            raise

    # ===== 技术指标 =====

    def get_technical_indicators(self, ts_code: str, limit: int = 100) -> List[Dict]:
        """
        获取技术指标（MA、MACD、RSI 等）

        Args:
            ts_code: 股票代码
            limit: 最近 N 条

        Returns:
            技术指标数据
        """
        try:
            df = self.pro.daily(
                ts_code=ts_code,
                limit=limit,
                fields=['trade_date', 'ts_code', 'close', 'vol']
            )

            # 计算简单移动平均线 (SMA)
            df['ma5'] = df['close'].rolling(window=5).mean()
            df['ma10'] = df['close'].rolling(window=10).mean()
            df['ma20'] = df['close'].rolling(window=20).mean()

            logger.info(f"获取技术指标成功: {ts_code}")
            return df.to_dict('records')
        except Exception as e:
            logger.error(f"获取技术指标失败: {e}")
            raise
