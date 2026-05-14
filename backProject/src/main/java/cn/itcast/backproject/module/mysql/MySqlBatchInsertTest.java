package cn.itcast.backproject.module.mysql;

import java.sql.*;

/**
 * MySQL批量插入优化测试
 * 对比单条插入与批量插入（1万条）的耗时差异
 */
public class MySqlBatchInsertTest {
    
    private static final String JDBC_URL = System.getenv("MYSQL_JDBC_URL") != null 
        ? System.getenv("MYSQL_JDBC_URL") : "jdbc:mysql://localhost:3306/test?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai&rewriteBatchedStatements=true";
    private static final String USERNAME = System.getenv("MYSQL_USERNAME") != null 
        ? System.getenv("MYSQL_USERNAME") : "root";
    private static final String PASSWORD = System.getenv("MYSQL_PASSWORD") != null 
        ? System.getenv("MYSQL_PASSWORD") : "root";
    private static final String TABLE_NAME = "batch_test";
    private static final int BATCH_SIZE = 10000;
    
    public static void main(String[] args) throws Exception {
        System.out.println("=== MySQL 批量插入优化测试 ===");
        System.out.println("JDBC URL: " + JDBC_URL);
        System.out.println("rewriteBatchedStatements: true");
        System.out.println("插入数量: " + BATCH_SIZE + "\n");
        
        Connection conn = DriverManager.getConnection(JDBC_URL, USERNAME, PASSWORD);
        
        // 创建测试表
        createTable(conn);
        
        // 清空表数据
        Statement stmt = conn.createStatement();
        stmt.execute("TRUNCATE TABLE " + TABLE_NAME);
        
        // ========== 单条插入测试 ==========
        System.out.println("=== 单条插入测试 ===");
        stmt.execute("TRUNCATE TABLE " + TABLE_NAME);
        
        long singleInsertStart = System.currentTimeMillis();
        for (int i = 0; i < BATCH_SIZE; i++) {
            stmt.execute("INSERT INTO " + TABLE_NAME + " (id, name, value) VALUES (" 
                + i + ", 'name" + i + "', 'value" + i + "')");
        }
        long singleInsertTime = System.currentTimeMillis() - singleInsertStart;
        System.out.println("单条插入耗时: " + singleInsertTime + "ms");
        
        // ========== 批量插入测试 ==========
        System.out.println("\n=== 批量插入测试 ===");
        stmt.execute("TRUNCATE TABLE " + TABLE_NAME);
        
        conn.setAutoCommit(false);
        PreparedStatement pstmt = conn.prepareStatement(
            "INSERT INTO " + TABLE_NAME + " (id, name, value) VALUES (?, ?, ?)");
        
        long batchInsertStart = System.currentTimeMillis();
        for (int i = 0; i < BATCH_SIZE; i++) {
            pstmt.setInt(1, i);
            pstmt.setString(2, "name" + i);
            pstmt.setString(3, "value" + i);
            pstmt.addBatch();
            
            // 每1000条执行一次
            if ((i + 1) % 1000 == 0) {
                pstmt.executeBatch();
            }
        }
        pstmt.executeBatch(); // 执行剩余的
        conn.commit();
        conn.setAutoCommit(true);
        
        long batchInsertTime = System.currentTimeMillis() - batchInsertStart;
        System.out.println("批量插入耗时: " + batchInsertTime + "ms");
        
        // ========== 对比结果 ==========
        System.out.println("\n=== 测试结果 ===");
        System.out.println("单条插入: " + singleInsertTime + "ms");
        System.out.println("批量插入: " + batchInsertTime + "ms");
        System.out.println("性能提升: " + String.format("%.1f%%", (singleInsertTime - batchInsertTime) * 100.0 / singleInsertTime));
        System.out.println("执行结果: " + (batchInsertTime < singleInsertTime ? "PASS" : "FAIL"));
        
        // 验证数据
        ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM " + TABLE_NAME);
        rs.next();
        System.out.println("插入记录数: " + rs.getInt(1));
        
        stmt.close();
        pstmt.close();
        conn.close();
    }
    
    private static void createTable(Connection conn) throws SQLException {
        Statement stmt = conn.createStatement();
        stmt.execute("DROP TABLE IF EXISTS " + TABLE_NAME);
        stmt.execute("CREATE TABLE " + TABLE_NAME + " (" +
            "id INT PRIMARY KEY," +
            "name VARCHAR(100)," +
            "value VARCHAR(200)," +
            "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
            ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
        System.out.println("测试表已创建: " + TABLE_NAME);
        stmt.close();
    }
}
