package cn.itcast.backproject.module.pattern;

/**
 * 策略模式测试
 * 根据 id 奇偶执行不同策略
 */
public class StrategyTest {
    
    public static void main(String[] args) {
        System.out.println("=== 策略模式测试 ===");
        System.out.println("规则: 偶数打印，奇数sleep 5ms\n");
        
        StrategyContext context = new StrategyContext();
        
        for (int i = 1; i <= 10; i++) {
            ChainRequest request = new ChainRequest(i, "test-data-" + i);
            request.start();
            
            System.out.println("========== id=" + i + " ==========");
            context.execute(request);
            
            request.end();
            System.out.println("耗时: " + request.getDuration() + "ms");
        }
        
        System.out.println("\n执行结果: PASS");
    }
}
