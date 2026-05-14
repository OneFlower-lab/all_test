package cn.itcast.backproject.module.concurrency;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 生产者-消费者测试
 * - 队列容量10
 * - 生产者3线程（50ms/个）
 * - 消费者2线程（随机慢消费10~200ms）
 * - 打印队列水位变化及消费者滞后时长
 */
public class ProducerConsumerTest {
    
    private static final int QUEUE_CAPACITY = 10;
    private static final int PRODUCER_COUNT = 3;
    private static final int PRODUCER_DELAY_MS = 50;
    private static final int CONSUMER_COUNT = 2;
    
    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== 生产者-消费者测试 ===");
        System.out.println("队列容量: " + QUEUE_CAPACITY);
        System.out.println("生产者: " + PRODUCER_COUNT + "线程, " + PRODUCER_DELAY_MS + "ms/个");
        System.out.println("消费者: " + CONSUMER_COUNT + "线程, 10~200ms随机\n");
        
        BlockingQueue<String> queue = new LinkedBlockingQueue<>(QUEUE_CAPACITY);
        AtomicInteger producedCount = new AtomicInteger(0);
        AtomicInteger consumedCount = new AtomicInteger(0);
        ConcurrentHashMap<Long, Long> consumerLags = new ConcurrentHashMap<>();
        
        // 生产者线程
        for (int i = 0; i < PRODUCER_COUNT; i++) {
            final int producerId = i;
            new Thread(() -> {
                for (int j = 0; j < 10; j++) {
                    String item = "P" + producerId + "-T" + j;
                    try {
                        queue.put(item);
                        producedCount.incrementAndGet();
                        System.out.println("[" + System.currentTimeMillis() % 100000 + "] "
                            + "生产: " + item + " | 队列水位: " + queue.size() + "/" + QUEUE_CAPACITY);
                        Thread.sleep(PRODUCER_DELAY_MS);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }, "Producer-" + i).start();
        }
        
        // 消费者线程
        for (int i = 0; i < CONSUMER_COUNT; i++) {
            final int consumerId = i;
            new Thread(() -> {
                while (true) {
                    long startTime = System.currentTimeMillis();
                    try {
                        String item = queue.poll(1, TimeUnit.SECONDS);
                        if (item == null) {
                            if (producedCount.get() >= PRODUCER_COUNT * 10) {
                                break; // 生产完成，队列已空
                            }
                            continue;
                        }
                        
                        // 随机消费时间 10~200ms
                        int consumeTime = (int) (10 + Math.random() * 190);
                        Thread.sleep(consumeTime);
                        
                        long lag = System.currentTimeMillis() - startTime;
                        consumerLags.put(Thread.currentThread().getId(), lag);
                        consumedCount.incrementAndGet();
                        
                        System.out.println("[" + System.currentTimeMillis() % 100000 + "] "
                            + "消费: " + item + " | 耗时: " + lag + "ms | 队列水位: " + queue.size());
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }, "Consumer-" + i).start();
        }
        
        // 等待测试完成
        Thread.sleep(8000);
        
        System.out.println("\n=== 测试结果 ===");
        System.out.println("生产数量: " + producedCount.get());
        System.out.println("消费数量: " + consumedCount.get());
        System.out.println("平均消费延迟: " + consumerLags.values().stream()
            .mapToLong(Long::longValue).average().orElse(0) + "ms");
        System.out.println("执行结果: " + (consumedCount.get() == producedCount.get() ? "PASS" : "FAIL"));
    }
}
