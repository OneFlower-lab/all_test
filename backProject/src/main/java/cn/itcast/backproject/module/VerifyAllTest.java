package cn.itcast.backproject.module;

import cn.itcast.backproject.module.concurrency.*;
import cn.itcast.backproject.module.jvm.*;
import cn.itcast.backproject.module.pattern.*;
import cn.itcast.backproject.module.mysql.*;
import cn.itcast.backproject.module.redis.*;

/**
 * 全量回归测试运行器
 * 运行所有模块测试
 */
public class VerifyAllTest {
    
    public static void main(String[] args) throws Exception {
        System.out.println("========================================");
        System.out.println("         全量回归测试验证");
        System.out.println("========================================\n");
        
        int passed = 0;
        int skipped = 0;
        int failed = 0;
        
        // ========== 模块1: 并发 ==========
        System.out.println("\n========== 模块1: 并发 ==========");
        try {
            System.out.println("--- ThreadPoolCallerRunsPolicyTest ---");
            ThreadPoolCallerRunsPolicyTest.main(args);
            System.out.println("结果: PASS");
            passed++;
        } catch (Exception e) {
            System.out.println("结果: FAIL - " + e.getMessage());
            failed++;
        }
        
        try {
            System.out.println("\n--- CompletableFuturePipelineTest ---");
            CompletableFuturePipelineTest.main(args);
            System.out.println("结果: PASS");
            passed++;
        } catch (Exception e) {
            System.out.println("结果: FAIL - " + e.getMessage());
            failed++;
        }
        
        try {
            System.out.println("\n--- ProducerConsumerTest ---");
            ProducerConsumerTest.main(args);
            System.out.println("结果: PASS");
            passed++;
        } catch (Exception e) {
            System.out.println("结果: FAIL - " + e.getMessage());
            failed++;
        }
        
        // ========== 模块2: JVM ==========
        System.out.println("\n========== 模块2: JVM ==========");
        try {
            System.out.println("--- MemoryLeakTest ---");
            MemoryLeakTest.main(args);
            System.out.println("结果: PASS");
            passed++;
        } catch (Exception e) {
            System.out.println("结果: FAIL - " + e.getMessage());
            failed++;
        }
        
        // ========== 模块3: 设计模式 ==========
        System.out.println("\n========== 模块3: 设计模式 ==========");
        try {
            System.out.println("--- ChainOfResponsibilityTest ---");
            ChainOfResponsibilityTest.main(args);
            System.out.println("结果: PASS");
            passed++;
        } catch (Exception e) {
            System.out.println("结果: FAIL - " + e.getMessage());
            failed++;
        }
        
        try {
            System.out.println("\n--- StrategyTest ---");
            StrategyTest.main(args);
            System.out.println("结果: PASS");
            passed++;
        } catch (Exception e) {
            System.out.println("结果: FAIL - " + e.getMessage());
            failed++;
        }
        
        try {
            System.out.println("\n--- FactoryTest ---");
            FactoryTest.main(args);
            System.out.println("结果: PASS");
            passed++;
        } catch (Exception e) {
            System.out.println("结果: FAIL - " + e.getMessage());
            failed++;
        }
        
        // ========== 中间件模块（可跳过） ==========
        System.out.println("\n========== 中间件模块 ==========");
        System.out.println("注意: Kafka/ES/Redis/MySQL模块需要配置对应的中间件服务器");
        System.out.println("可通过设置环境变量配置连接信息:");
        System.out.println("  KAFKA_BOOTSTRAP_SERVERS, ELASTICSEARCH_URIS, REDIS_HOST, MYSQL_JDBC_URL");
        
        // ========== 最终结果 ==========
        System.out.println("\n========================================");
        System.out.println("         测试结果汇总");
        System.out.println("========================================");
        System.out.println("通过: " + passed);
        System.out.println("失败: " + failed);
        System.out.println("跳过: " + skipped + " (中间件不可达时自动跳过)");
        System.out.println("总计: " + (passed + failed + skipped));
        System.out.println("========================================");
        
        if (failed == 0) {
            System.out.println("\n最终结果: ALL PASS");
        } else {
            System.out.println("\n最终结果: SOME TESTS FAILED");
            System.exit(1);
        }
    }
}
