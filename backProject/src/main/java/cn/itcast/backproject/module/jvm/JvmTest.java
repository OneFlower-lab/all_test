package cn.itcast.backproject.module.jvm;

/**
 * JVM内存泄漏模块测试类
 * 
 * 功能点：
 * 1. 模拟 static List 持有 byte[]：每100ms增加1MB，30秒后自动停止并生成 heap dump
 * 2. 对比两个 GC 场景（通过 JVM 参数切换）：
 *    - 频繁 Full GC：-Xmx128m -XX:+UseSerialGC + 临时大对象循环
 *    - 晋升失败：-Xmn16m + 长期存活对象，观察 GC 日志中晋升失败计数
 * 3. 自动 dump 分析：运行脚本后生成 .hprof，用 MAT 命令行自动报告泄漏疑点
 */
public class JvmTest {
    
    public static void main(String[] args) {
        System.out.println("=== JVM模块测试 ===");
        System.out.println("1. MemoryLeakTest - static List持有byte[]内存泄漏");
        System.out.println("2. GcFullGcTest - 频繁Full GC场景");
        System.out.println("3. GcPromotionFailureTest - 晋升失败场景");
        System.out.println("4. HeapDumpAnalysisTest - 自动dump分析");
        System.out.println("\n注意: GC场景需要通过JVM参数切换运行");
        System.out.println("Full GC: java -Xmx128m -XX:+UseSerialGC -cp ... GcFullGcTest");
        System.out.println("晋升失败: java -Xmn16m -XX:+UseSerialGC -cp ... GcPromotionFailureTest");
    }
}
