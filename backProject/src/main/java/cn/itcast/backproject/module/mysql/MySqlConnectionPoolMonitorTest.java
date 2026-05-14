package cn.itcast.backproject.module.mysql;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * MySQL连接池监控测试
 * 通过HikariCP监控连接池状态
 */
public class MySqlConnectionPoolMonitorTest {
    
    private static final String JDBC_URL = System.getenv("MYSQL_JDBC_URL") != null 
        ? System.getenv("MYSQL_JDBC_URL") : "jdbc:mysql://localhost:3306/test?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai";
    private static final String USERNAME = System.getenv("MYSQL_USERNAME") != null 
        ? System.getenv("MYSQL_USERNAME") : "root";
    private static final String PASSWORD = System.getenv("MYSQL_PASSWORD") != null 
        ? System.getenv("MYSQL_PASSWORD") : "root";
    
    public static void main(String[] args) throws Exception {
        System.out.println("=== MySQL 连接池监控测试 ===");
        System.out.println("JDBC URL: " + JDBC_URL + "\n");
        
        // 创建HikariCP连接池
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(JDBC_URL);
        config.setUsername(USERNAME);
        config.setPassword(PASSWORD);
        config.setMaximumPoolSize(10);
        config.setMinimumIdle(2);
        config.setConnectionTimeout(30000);
        config.setIdleTimeout(600000);
        config.setPoolName("TestHikariPool");
        
        HikariDataSource dataSource = new HikariDataSource(config);
        HikariPoolMXBean poolMXBean = dataSource.getHikariPoolMXBean();
        
        // 打印初始状态
        printPoolStatus(poolMXBean, "初始状态");
        
        // 模拟正常连接使用
        System.out.println("\n=== 模拟正常连接使用 ===");
        for (int i = 0; i < 5; i++) {
            try (Connection conn = dataSource.getConnection();
                 Statement stmt = conn.createStatement()) {
                printPoolStatus(poolMXBean, "第" + (i+1) + "次获取连接");
                Thread.sleep(100);
            }
        }
        
        printPoolStatus(poolMXBean, "释放所有连接后");
        
        // ========== 模拟连接泄漏 ==========
        System.out.println("\n=== 模拟连接泄漏 ===");
        AtomicInteger leakedCount = new AtomicInteger(0);
        CountDownLatch latch = new CountDownLatch(3);
        
        for (int i = 0; i < 3; i++) {
            final int leakId = i;
            new Thread(() -> {
                try {
                    // 手动不关闭连接，模拟泄漏
                    Connection conn = dataSource.getConnection();
                    System.out.println("线程" + leakId + " 获取连接（模拟泄漏，不关闭）");
                    leakedCount.incrementAndGet();
                    printPoolStatus(poolMXBean, "线程" + leakId + " 获取后");
                } catch (Exception e) {
                    System.err.println("线程" + leakId + " 异常: " + e.getMessage());
                } finally {
                    latch.countDown();
                }
            }).start();
        }
        
        latch.await();
        Thread.sleep(500);
        
        printPoolStatus(poolMXBean, "3个连接泄漏后");
        
        // 等待连接泄漏检测
        System.out.println("\n等待HikariCP连接泄漏检测...");
        Thread.sleep(3500);
        printPoolStatus(poolMXBean, "泄漏检测后");
        
        System.out.println("\n=== 测试结果 ===");
        System.out.println("泄漏连接数: " + leakedCount.get());
        System.out.println("执行结果: " + (poolMXBean.getActiveConnections() > 0 ? "PASS (连接泄漏已模拟)" : "FAIL"));
        
        dataSource.close();
    }
    
    private static void printPoolStatus(HikariPoolMXBean poolMXBean, String context) {
        System.out.println("[" + context + "] " +
            "活跃: " + poolMXBean.getActiveConnections() + 
            ", 空闲: " + poolMXBean.getIdleConnections() + 
            ", 总数: " + poolMXBean.getTotalConnections() + 
            ", 等待: " + poolMXBean.getThreadsAwaitingConnection());
    }
}
