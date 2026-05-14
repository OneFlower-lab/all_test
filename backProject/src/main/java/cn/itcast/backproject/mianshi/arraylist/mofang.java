package cn.itcast.backproject.mianshi.arraylist;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

class MySeconedThread implements Runnable {
    private final List<String> safeList;
    private final AtomicInteger count;

    public MySeconedThread(List<String> safeList, AtomicInteger count) {
        this.safeList = safeList;
        this.count = count;
    }

    @Override
    public void run() {
        try {
            Thread.sleep((long) (Math.random() * 100));
            String data = Thread.currentThread().getName() + " " + System.currentTimeMillis();
            safeList.add(data);
            count.incrementAndGet();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            e.printStackTrace();
        }
    }
}


public class mofang {
    // 使用线程安全的列表
    public static List<String> arrayList = new CopyOnWriteArrayList<>();

    // 使用原子计数器
    public static AtomicInteger atomicInteger = new AtomicInteger(0);

    public static void main(String[] args) {
        ThreadPoolExecutor executor = new ThreadPoolExecutor(
                20,   // 核心线程数
                50,   // 最大线程数
                60L,  // 空闲线程存活时间
                TimeUnit.SECONDS, //单位
                new LinkedBlockingQueue<>(200),  //任务队列
                new ThreadPoolExecutor.CallerRunsPolicy() //拒绝策略
        );
        int taskCount = 1000;
        System.out.println("开始提交 " + taskCount + " 个任务...");
        System.out.println("线程池配置: 核心线程=" + executor.getCorePoolSize() + ", 最大线程=" + executor.getMaximumPoolSize());
        long startTime = System.currentTimeMillis();
        // 提交任务到线程池
        for (int i = 0; i < taskCount; i++) {
            executor.submit(new MySeconedThread(arrayList, atomicInteger));
        }
        // 关闭线程池-， 不再接收新任务
        executor.shutdown();

        try {
            if (executor.awaitTermination(5, TimeUnit.MINUTES)) {
                long endTime = System.currentTimeMillis();
                System.out.println("\n所有任务执行完成！");
                System.out.println("总耗时: " + (endTime - startTime) + " ms");
                System.out.println("实际添加数量: " + atomicInteger.get());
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
            }else {
                System.err.println("任务执行超时！");
                executor.shutdownNow();
            }
        }catch (InterruptedException e){
            Thread.currentThread().interrupt();
            System.err.println("等待被中断！");
            executor.shutdownNow();
        }
    }
}
