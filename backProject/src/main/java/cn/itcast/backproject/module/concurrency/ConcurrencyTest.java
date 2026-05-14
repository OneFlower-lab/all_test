package cn.itcast.backproject.module.concurrency;

/**
 * 并发模块测试类
 * 
 * 功能点：
 * 1. 自定义线程池：触发 CallerRunsPolicy，观察主线程被阻塞执行任务
 * 2. CompletableFuture 编排：构建5级异步流水线，设置其中一级超时（2秒），验证 orTimeout + exceptionally 回退生效
 * 3. 生产者-消费者：队列容量10，生产者3线程（50ms/个），消费者2线程（随机慢消费10~200ms），打印队列水位变化及消费者滞后时长
 */
public class ConcurrencyTest {
    
    public static void main(String[] args) {
        System.out.println("=== 并发模块测试 ===");
        System.out.println("1. ThreadPoolCallerRunsPolicyTest - 线程池拒绝策略测试");
        System.out.println("2. CompletableFuturePipelineTest - 异步流水线测试");
        System.out.println("3. ProducerConsumerTest - 生产者消费者测试");
    }
}
