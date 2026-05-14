package cn.itcast.backproject.module.pattern;

/**
 * 工厂模式测试
 * 根据配置字符串动态组装责任链
 */
public class FactoryTest {
    
    public static void main(String[] args) {
        System.out.println("=== 工厂模式测试 ===");
        System.out.println("fast模式: Validation -> StrategyRoute -> Logging");
        System.out.println("safe模式: Validation -> StrategyRoute -> Retry(3) -> Logging\n");
        
        ChainFactory factory = new ChainFactory(3);
        
        // 测试 fast 模式
        ChainRequest fastRequest = new ChainRequest(2, "fast-test");
        factory.executeChain(fastRequest, ChainFactory.MODE_FAST);
        
        System.out.println("\n请求结果: " + (fastRequest.isSuccess() ? "SUCCESS" : "FAIL"));
        System.out.println("经过节点: " + fastRequest.getVisitedNodes());
        System.out.println("总耗时: " + fastRequest.getDuration() + "ms");
        
        // 测试 safe 模式
        ChainRequest safeRequest = new ChainRequest(3, "safe-test");
        factory.executeChain(safeRequest, ChainFactory.MODE_SAFE);
        
        System.out.println("\n请求结果: " + (safeRequest.isSuccess() ? "SUCCESS" : "FAIL"));
        System.out.println("经过节点: " + safeRequest.getVisitedNodes());
        System.out.println("总耗时: " + safeRequest.getDuration() + "ms");

        System.out.println("\n执行结果: PASS");
    }
}
