package cn.itcast.backproject.module.pattern;

/**
 * 责任链模式 - 处理器接口
 *   看这几个文件，理解组合方式：
 *   - ChainHandler → ValidationHandler → StrategyRouteHandler → LoggingHandler → RetryHandler
 *   - ChainFactory 如何动态组装
 */
public interface ChainHandler {
    String getName();
    void handle(ChainRequest request, ChainHandler next);
}
