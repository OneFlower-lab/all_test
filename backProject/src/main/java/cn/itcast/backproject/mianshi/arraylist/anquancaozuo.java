package cn.itcast.backproject.mianshi.arraylist;

import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

class MyThread implements Runnable {
    private final List<String> safeList;
    private final AtomicInteger count;

    public MyThread(List<String> safeList, AtomicInteger count) {
        this.safeList = safeList;
        this.count = count;
    }

    @Override
    public void run() {
        try {
            // 模拟业务处理时间（随机0-100ms，更接近真实场景）
            Thread.sleep((long) (Math.random() * 100));
            String data = Thread.currentThread().getName() + " " + System.currentTimeMillis();
            safeList.add(data);
            count.incrementAndGet(); // 原子计数，确保准确统计
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt(); // 恢复中断状态
            e.printStackTrace();
        }
    }
}

public class anquancaozuo {
    // 使用线程安全的CopyOnWriteArrayList
    public static List<String> arrayList = new CopyOnWriteArrayList<>();
    // 使用原子计数器统计实际添加的数量
    public static AtomicInteger successCount = new AtomicInteger(0);

    public static void main(String[] args) {
        // 创建线程池（核心线程数20，最大线程数50，队列容量200）
        ThreadPoolExecutor executor = new ThreadPoolExecutor(
                20,  // 核心线程数（根据CPU核心数调整）
                50,  // 最大线程数
                60L,
                TimeUnit.SECONDS,  // 空闲线程存活时间
                new LinkedBlockingQueue<>(200),  // 任务队列
                new ThreadPoolExecutor.CallerRunsPolicy()  // 拒绝策略：由调用线程执行
        );

        int taskCount = 1000;
        System.out.println("开始提交 " + taskCount + " 个任务...");
        System.out.println("线程池配置: 核心线程=" + executor.getCorePoolSize() + ", 最大线程=" + executor.getMaximumPoolSize());
        long startTime = System.currentTimeMillis();

        // 提交任务到线程池
        for (int i = 0; i < taskCount; i++) {
            executor.submit(new MyThread(arrayList, successCount));
        }

        // 关闭线程池，不再接受新任务
        executor.shutdown();

        try {
            // 等待所有任务完成（最多等待5分钟）
            if (executor.awaitTermination(5, TimeUnit.MINUTES)) {
                long endTime = System.currentTimeMillis();
                System.out.println("\n所有任务执行完成！");
                System.out.println("总耗时: " + (endTime - startTime) + " ms");
                System.out.println("实际添加数量: " + successCount.get());
                System.out.println("列表大小: " + arrayList.size());
                System.out.println("\n前10条数据:");
                
                // 只打印前10条，避免输出太多
                int printCount = Math.min(10, arrayList.size());
                for (int i = 0; i < printCount; i++) {
                    System.out.println(arrayList.get(i));
                }
                
                if (arrayList.size() > 10) {
                    System.out.println("... 还有 " + (arrayList.size() - 10) + " 条数据");
                }
            } else {
                System.err.println("任务执行超时！");
                executor.shutdownNow(); // 强制关闭
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("等待被中断！");
            executor.shutdownNow();
        }
    }
}
