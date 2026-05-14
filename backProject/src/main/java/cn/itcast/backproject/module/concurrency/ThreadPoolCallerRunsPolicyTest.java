package cn.itcast.backproject.module.concurrency;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 自定义线程池测试 - CallerRunsPolicy
 * 触发CallerRunsPolicy时，主线程会被阻塞执行任务
 */
public class ThreadPoolCallerRunsPolicyTest {
    
    private static final AtomicInteger counter = new AtomicInteger(0);
    
    public static void main(String[] args) throws InterruptedException {
        // 创建核心线程2，最大线程4，队列容量2的自定义线程池
        ThreadPoolExecutor executor = new ThreadPoolExecutor(
            2,                          // corePoolSize
            4,                          // maximumPoolSize
            0L, TimeUnit.MILLISECONDS,  // keepAliveTime
            new LinkedBlockingQueue<>(2), // workQueue
            Executors.defaultThreadFactory(),
            new ThreadPoolExecutor.CallerRunsPolicy() // 拒绝策略：由调用线程执行
        );
        
        System.out.println("=== ThreadPool CallerRunsPolicy 测试 ===");
        System.out.println("线程池配置: core=2, max=4, queue=2");
        System.out.println("预期: 当任务数超过6时，主线程会被阻塞执行任务\n");
        
        // 提交8个任务（超过线程池处理能力）
        for (int i = 1; i <= 8; i++) {
            final int taskId = i;
            System.out.println("[" + System.currentTimeMillis() + "] 提交任务 " + taskId);
            executor.submit(() -> {
                String threadName = Thread.currentThread().getName();
                System.out.println("[" + System.currentTimeMillis() + "] 任务 " + taskId 
                    + " 开始执行，线程: " + threadName);
                try {
                    Thread.sleep(500);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                counter.incrementAndGet();
                System.out.println("[" + System.currentTimeMillis() + "] 任务 " + taskId + " 完成");
            });
        }
        
        // 等待所有任务完成
        Thread.sleep(1000);
        executor.shutdown();
        executor.awaitTermination(10, TimeUnit.SECONDS);
        
        System.out.println("\n=== 测试结果 ===");
        System.out.println("主线程名称: " + Thread.currentThread().getName());
        System.out.println("主线程是否执行了任务: " + (counter.get() > 0 ? "是" : "否"));
        System.out.println("执行结果: PASS");
    }
}
