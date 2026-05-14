package cn.itcast.backproject.module.pattern;

import java.util.ArrayList;
import java.util.List;

/**
 * 工厂模式 - 根据配置动态组装责任链
 * fast: Validation -> StrategyRoute -> Logging
 * safe: Validation -> StrategyRoute -> Retry(3) -> Logging
 */
public class ChainFactory {
    
    public static final String MODE_FAST = "fast";
    public static final String MODE_SAFE = "safe";
    
    private final int safeRetryCount;
    
    public ChainFactory(int safeRetryCount) {
        this.safeRetryCount = safeRetryCount;
    }
    
    public List<ChainHandler> createChain(String mode) {
        List<ChainHandler> chain = new ArrayList<>();
        
        // 第一个节点：校验
        chain.add(new ValidationHandler());
        
        // 第二个节点：策略路由
        chain.add(new StrategyRouteHandler());
        
        // safe模式额外增加重试节点
        if (MODE_SAFE.equalsIgnoreCase(mode)) {
            chain.add(new RetryHandler(safeRetryCount));
        }
        
        // 最后一个节点：日志
        chain.add(new LoggingHandler());
        
        return chain;
    }
    
    public void executeChain(ChainRequest request, String mode) {
        List<ChainHandler> chain = createChain(mode);
        System.out.println("\n=== 执行 " + mode.toUpperCase() + " 模式责任链 ===");
        System.out.println("链节点: " + String.join(" -> ", 
            chain.stream().map(ChainHandler::getName).toArray(String[]::new)));
        
        request.start();
        
        ChainHandler current = chain.get(0);
        for (int i = 0; i < chain.size(); i++) {
            ChainHandler next = i < chain.size() - 1 ? chain.get(i + 1) : null;
            current.handle(request, next);
            
            if (!request.isSuccess()) {
                System.out.println("  [Chain] 请求失败，中断执行");
                break;
            }
            current = next;
        }
        
        request.end();
    }
}
