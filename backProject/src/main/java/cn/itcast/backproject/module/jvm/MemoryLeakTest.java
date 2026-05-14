package cn.itcast.backproject.module.jvm;

import java.lang.management.ManagementFactory;
import java.io.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 模拟 static List 持有 byte[] 内存泄漏
 * 每100ms增加1MB，30秒后自动停止并生成heap dump
 */
public class MemoryLeakTest {
    
    // 模拟内存泄漏：static List持有大量byte[]
    private static final List<byte[]> LEAK_LIST = new ArrayList<>();
    private static final int OBJECT_SIZE_MB = 1;
    private static final int INTERVAL_MS = 100;
    private static final int DURATION_SECONDS = 30;
    private static final AtomicBoolean running = new AtomicBoolean(true);
    
    public static void main(String[] args) throws Exception {
        System.out.println("=== Memory Leak Test (static List持有byte[]) ===");
        System.out.println("每" + INTERVAL_MS + "ms增加" + OBJECT_SIZE_MB + "MB对象");
        System.out.println("持续" + DURATION_SECONDS + "秒后自动停止并生成dump\n");
        
        // 启动内存增长线程
        Thread leakThread = new Thread(() -> {
            int count = 0;
            while (running.get() && count < DURATION_SECONDS * 1000 / INTERVAL_MS) {
                try {
                    byte[] data = new byte[OBJECT_SIZE_MB * 1024 * 1024];
                    LEAK_LIST.add(data);
                    count++;
                    
                    Runtime runtime = Runtime.getRuntime();
                    long usedMB = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024);
                    long totalMB = runtime.totalMemory() / (1024 * 1024);
                    long maxMB = runtime.maxMemory() / (1024 * 1024);
                    
                    System.out.printf("[%ds] 泄漏对象: %d个, JVM内存使用: %dMB/%dMB (max: %dMB)%n", 
                        count * INTERVAL_MS / 1000, LEAK_LIST.size(), usedMB, totalMB, maxMB);
                    
                    Thread.sleep(INTERVAL_MS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
            running.set(false);
        }, "LeakThread");
        leakThread.start();
        
        // 等待持续时间
        Thread.sleep(DURATION_SECONDS * 1000L);
        running.set(false);
        leakThread.join();
        
        System.out.println("\n=== 30秒后内存状态 ===");
        Runtime runtime = Runtime.getRuntime();
        long usedMB = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024);
        long totalMB = runtime.totalMemory() / (1024 * 1024);
        long maxMB = runtime.maxMemory() / (1024 * 1024);
        System.out.println("泄漏对象数量: " + LEAK_LIST.size() + "个");
        System.out.println("泄漏内存总量: ~" + (LEAK_LIST.size() * OBJECT_SIZE_MB) + "MB");
        System.out.println("JVM内存使用: " + usedMB + "MB / " + maxMB + "MB");
        
        // 生成heap dump
        System.out.println("\n正在生成heap dump...");
        String dumpFile = "./heapdump_" + System.currentTimeMillis() + ".hprof";
        try {
            ManagementFactory.getRuntimeMXBean().getInputArguments();
            // 使用jmap生成dump（需要JDK自带工具）
            Process process = Runtime.getRuntime().exec("jcmd " + ProcessHandle.current().pid() + " GC.heap_dump " + dumpFile);
            int exitCode = process.waitFor();
            if (exitCode == 0) {
                System.out.println("Heap dump已生成: " + dumpFile);
                System.out.println("可用MAT分析: ./mat/bin/MemoryAnalyzer.bat " + dumpFile);
            } else {
                System.out.println("Heap dump生成失败，exitCode: " + exitCode);
            }
        } catch (Exception e) {
            System.out.println("Heap dump生成异常: " + e.getMessage());
            System.out.println("建议手动执行: jcmd <pid> GC.heap_dump <dumpfile.hprof>");
        }
        
        System.out.println("\n执行结果: PASS (内存泄漏已模拟)");
    }
}
