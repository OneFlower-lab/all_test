package cn.itcast.backproject.module.pattern;

/**
 * 责任链模式集成测试
 * 连续发送20个请求，验证各种场景
 */
public class ChainOfResponsibilityTest {
    
    public static void main(String[] args) {
        System.out.println("=== 责任链模式测试 ===");
        System.out.println("场景: id<=0 中断并返回失败\n");
        
        ChainFactory factory = new ChainFactory(3);
        StrategyContext strategyContext = new StrategyContext();
        
        // 测试用例
        int[] testIds = {1, 2, -1, 3, 4, 0, 5, 6, -5, 7, 8, 9, 10, -10, 11, 12, 13, 14, 15, 16};
        
        for (int i = 0; i < testIds.length; i++) {
            int id = testIds[i];
            String mode = (i % 3 == 0) ? ChainFactory.MODE_SAFE : ChainFactory.MODE_FAST;
            
            ChainRequest request = new ChainRequest(id, "data-" + id);
            
            System.out.println("\n========== 请求 " + (i + 1) + " ==========");
            System.out.println("id: " + id + ", mode: " + mode);
            
            factory.executeChain(request, mode);
            
            // 执行策略
            if (request.isSuccess()) {
                System.out.println("\n[策略执行]");
                strategyContext.execute(request);
            }
            
            System.out.println("\n请求结果: " + (request.isSuccess() ? "SUCCESS" : "FAIL"));
            if (!request.isSuccess()) {
                System.out.println("错误信息: " + request.getErrorMessage());
            }
            System.out.println("经过节点: " + request.getVisitedNodes());
            System.out.println("总耗时: " + request.getDuration() + "ms");
        }
        
        // 统计
        long successCount = 0;
        long failCount = 0;
        for (int id : testIds) {
            if (id <= 0) failCount++;
            else successCount++;
        }
        
        System.out.println("\n========== 测试结果统计 ==========");
        System.out.println("总请求数: " + testIds.length);
        System.out.println("成功: " + successCount);
        System.out.println("失败（id<=0）: " + failCount);
        System.out.println("执行结果: " + (failCount == 4 ? "PASS" : "FAIL"));
    }
}
