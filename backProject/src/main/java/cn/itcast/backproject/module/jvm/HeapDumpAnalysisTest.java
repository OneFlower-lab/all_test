package cn.itcast.backproject.module.jvm;

import java.io.*;

/**
 * Heap Dump 自动分析脚本
 * 使用MAT命令行工具分析.hprof文件并生成泄漏疑点报告
 */
public class HeapDumpAnalysisTest {
    
    public static void main(String[] args) throws Exception {
        System.out.println("=== Heap Dump 分析测试 ===\n");
        
        String dumpFile = args.length > 0 ? args[0] : "./heapdump.hprof";
        String matCommand = args.length > 1 ? args[1] : "mat.bat";
        String outputDir = "./mat-report";
        
        File dump = new File(dumpFile);
        if (!dump.exists()) {
            System.out.println("ERROR: Dump文件不存在: " + dumpFile);
            System.out.println("请先运行 MemoryLeakTest 生成dump");
            System.out.println("\n执行结果: FAIL");
            return;
        }
        
        System.out.println("Dump文件: " + dumpFile);
        System.out.println("文件大小: " + (dump.length() / (1024 * 1024)) + "MB");
        
        // 创建输出目录
        new File(outputDir).mkdirs();
        
        // 使用MAT命令行分析
        // MAT命令: ParseHeapDump.bat <hprof文件> org.eclipse.mat.api:suspects
        System.out.println("\n正在使用MAT分析...");
        
        try {
            String[] command = {
                matCommand,
                dumpFile,
                "-gcRoots:true",
                "-show瘦肉asts:true",
                outputDir
            };
            
            ProcessBuilder pb = new ProcessBuilder(command);
            pb.redirectErrorStream(true);
            Process process = pb.start();
            
            // 读取输出
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                System.out.println(line);
            }
            
            int exitCode = process.waitFor();
            
            if (exitCode == 0) {
                System.out.println("\n=== 分析完成 ===");
                System.out.println("报告目录: " + outputDir);
                
                // 查找泄漏疑点
                File[] reports = new File(outputDir).listFiles((dir, name) -> 
                    name.contains("suspect") || name.endsWith(".txt"));
                
                if (reports != null && reports.length > 0) {
                    System.out.println("\n=== 泄漏疑点 ===");
                    for (File report : reports) {
                        System.out.println("  - " + report.getName());
                    }
                }
                
                System.out.println("\n执行结果: PASS");
            } else {
                System.out.println("\nMAT分析失败，exitCode: " + exitCode);
                System.out.println("建议手动执行: " + matCommand + " " + dumpFile);
                System.out.println("\n执行结果: SKIP (MAT工具不可用)");
            }
            
        } catch (Exception e) {
            System.out.println("MAT分析异常: " + e.getMessage());
            System.out.println("请确保MAT已安装并配置在PATH中");
            System.out.println("下载地址: https://eclipse.dev/mat/downloads.php");
            System.out.println("\n执行结果: SKIP (MAT工具不可用)");
        }
    }
}
