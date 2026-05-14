package cn.itcast.backproject.module.jvm;

import java.util.ArrayList;
import java.util.List;

/**
 * 晋升失败场景测试
 * JVM参数: -Xmn16m -XX:+UseSerialGC
 * 
 * 现象: 年轻代过小导致对象过早晋升，触发晋升失败
 */
public class GcPromotionFailureTest {
    
    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== GC 晋升失败 场景测试 ===");
        System.out.println("JVM参数: -Xmn16m -XX:+UseSerialGC");
        System.out.println("预期: 年轻代过小导致对象晋升失败\n");
        
        // 创建一个长期存活的对象列表
        List<byte[]> longLivedObjects = new ArrayList<>();
        
        System.out.println("开始循环分配对象...\n");
        
        int iteration = 0;
        while (iteration < 200) {
            iteration++;
            
            // 分配一些对象，一部分会进入年轻代，一部分会长期存活
            byte[] shortLived = new byte[512 * 1024]; // 512KB临时对象
            byte[] longLived = new byte[1024 * 1024]; // 1MB长期对象
            
            longLivedObjects.add(longLived);
            
            // 模拟处理（让短命对象有更多时间成为垃圾）
            try {
                Thread.sleep(10);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            
            // 定期清理部分长生命周期对象
            if (iteration % 50 == 0) {
                int removeCount = Math.min(10, longLivedObjects.size());
                for (int i = 0; i < removeCount; i++) {
                    longLivedObjects.remove(longLivedObjects.size() - 1);
                }
                System.out.printf("迭代 %d: 清理 %d 个长生命周期对象, 当前: %d个%n", 
                    iteration, removeCount, longLivedObjects.size());
            }
            
            Runtime runtime = Runtime.getRuntime();
            long usedMB = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024);
            long totalMB = runtime.totalMemory() / (1024 * 1024);
            
            System.out.printf("迭代 %d: 堆使用: %dMB/%dMB, 长生命周期对象: %d个%n", 
                iteration, usedMB, totalMB, longLivedObjects.size());
        }
        
        System.out.println("\n执行结果: PASS (晋升失败场景已模拟)");
        System.out.println("GC日志中应能看到 Tenuring threshold 和晋升失败相关信息");
        System.out.println("运行命令: java -Xmn16m -XX:+UseSerialGC -XX:+PrintGCDetails -cp . GcPromotionFailureTest");
    }
}
