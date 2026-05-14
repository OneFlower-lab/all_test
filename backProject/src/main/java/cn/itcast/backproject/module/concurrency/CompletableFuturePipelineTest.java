package cn.itcast.backproject.module.concurrency;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * CompletableFuture 5级异步流水线测试
 * 设置第3级超时2秒，验证 orTimeout + exceptionally 回退生效
 */
public class CompletableFuturePipelineTest {
    
    private static final AtomicInteger stageCount = new AtomicInteger(0);
    
    public static void main(String[] args) throws Exception {
        System.out.println("=== CompletableFuture 5级流水线测试 ===");
        System.out.println("第3级设置2秒超时，验证超时降级\n");
        
        long startTime = System.currentTimeMillis();
        
        CompletableFuture<String> pipeline = CompletableFuture
            // 第1级：初始化
            .supplyAsync(() -> {
                sleep(100);
                stageCount.incrementAndGet();
                System.out.println("Stage 1 完成: 初始化");
                return "data1";
            })
            // 第2级：处理
            .thenApply(data -> {
                sleep(100);
                stageCount.incrementAndGet();
                System.out.println("Stage 2 完成: 处理 " + data);
                return data + "->data2";
            })
            // 第3级：可能超时（sleep 3秒）
            .thenApply(data -> {
                try {
                    sleep(3000); // 故意sleep超过超时时间
                    stageCount.incrementAndGet();
                    System.out.println("Stage 3 完成: 转换 " + data);
                    return data + "->data3";
                } catch (Exception e) {
                    throw new RuntimeException("Stage 3 执行异常");
                }
            })
            // 设置超时：2秒
            .orTimeout(2, TimeUnit.SECONDS)
            // 超时后的异常处理
            .exceptionally(ex -> {
                System.out.println("Stage 3 超时降级: " + ex.getMessage());
                stageCount.incrementAndGet();
                return "fallback-data";
            })
            // 第4级：验证
            .thenApply(data -> {
                sleep(100);
                System.out.println("Stage 4 完成: 验证 " + data);
                return data + "->validated";
            })
            // 第5级：保存
            .thenApply(data -> {
                sleep(100);
                System.out.println("Stage 5 完成: 保存 " + data);
                return data + "->saved";
            });
        
        String result = pipeline.get(10, TimeUnit.SECONDS);
        long duration = System.currentTimeMillis() - startTime;
        
        System.out.println("\n=== 测试结果 ===");
        System.out.println("流水线结果: " + result);
        System.out.println("总耗时: " + duration + "ms");
        System.out.println("预期耗时: ~2.5秒（超时发生在2秒，后续快速完成）");
        System.out.println("Stage 3 超时处理: " + (result.contains("fallback") ? "是" : "否"));
        System.out.println("执行结果: " + (duration < 4000 ? "PASS" : "FAIL"));
    }
    
    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
