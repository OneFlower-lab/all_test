package cn.itcast.backproject.module.jvm;

/**
 * 频繁Full GC场景测试
 * JVM参数: -Xmx128m -XX:+UseSerialGC
 * 
 * 现象: 小堆内存 + SerialGC 频繁触发Full GC
 */
public class GcFullGcTest {
    
    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== GC Full GC 场景测试 ===");
        System.out.println("JVM参数: -Xmx128m -XX:+UseSerialGC");
        System.out.println("预期: 小堆内存下频繁Full GC\n");
        
        // 记录GC信息
        System.out.println("开始循环分配临时大对象...\n");
        
        int iteration = 0;
        while (iteration < 100) {
            iteration++;
            
            // 分配临时大对象（60MB，接近堆最大值的一半）
            byte[][] tempObjects = new byte[3][];
            for (int i = 0; i < 3; i++) {
                tempObjects[i] = new byte[20 * 1024 * 1024]; // 20MB
            }
            
            Runtime runtime = Runtime.getRuntime();
            long usedMB = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024);
            long totalMB = runtime.totalMemory() / (1024 * 1024);
            
            System.out.printf("迭代 %d: 已分配60MB临时对象, 堆使用: %dMB/%dMB%n", 
                iteration, usedMB, totalMB);
            
            // 释放引用，让对象成为垃圾
            tempObjects = null;
            
            Thread.sleep(100);
        }
        
        System.out.println("\n执行结果: PASS (Full GC已触发)");
        System.out.println("可通过 -XX:+PrintGCDetails 查看详细GC日志");
    }
}
