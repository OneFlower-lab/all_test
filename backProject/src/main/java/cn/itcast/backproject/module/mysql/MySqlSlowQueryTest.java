package cn.itcast.backproject.module.mysql;

import java.sql.*;

/**
 * MySQL慢查询模拟测试
 * 在无索引字段上执行WHERE条件查询，打印EXPLAIN结果（type=ALL）
 */
public class MySqlSlowQueryTest {
    
    private static final String JDBC_URL = System.getenv("MYSQL_JDBC_URL") != null 
        ? System.getenv("MYSQL_JDBC_URL") : "jdbc:mysql://localhost:3306/test?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai";
    private static final String USERNAME = System.getenv("MYSQL_USERNAME") != null 
        ? System.getenv("MYSQL_USERNAME") : "root";
    private static final String PASSWORD = System.getenv("MYSQL_PASSWORD") != null 
        ? System.getenv("MYSQL_PASSWORD") : "root";
    private static final String TABLE_NAME = "slow_query_test";
    
    public static void main(String[] args) throws Exception {
        System.out.println("=== MySQL 慢查询模拟测试 ===");
        System.out.println("JDBC URL: " + JDBC_URL + "\n");
        
        Connection conn = DriverManager.getConnection(JDBC_URL, USERNAME, PASSWORD);
        
        // 创建测试表（无索引）
        createTable(conn);
        
        // 插入测试数据
        insertTestData(conn, 10000);
        
        // 执行慢查询（无索引字段查询）
        System.out.println("\n=== 执行慢查询（无索引字段） ===");
        String query = "SELECT * FROM " + TABLE_NAME + " WHERE unindexed_field = 'value5000'";
        
        // 查看EXPLAIN
        System.out.println("EXPLAIN结果:");
        Statement stmt = conn.createStatement();
        ResultSet explainRs = stmt.executeQuery("EXPLAIN " + query);
        printExplainResult(explainRs);
        
        // 执行查询并计时
        System.out.println("\n执行查询...");
        long startTime = System.currentTimeMillis();
        ResultSet rs = stmt.executeQuery(query);
        int rowCount = 0;
        while (rs.next()) {
            rowCount++;
        }
        long queryTime = System.currentTimeMillis() - startTime;
        
        System.out.println("查询结果: " + rowCount + " 行");
        System.out.println("查询耗时: " + queryTime + "ms");
        
        // 创建索引后再次查询
        System.out.println("\n=== 创建索引后查询 ===");
        stmt.execute("CREATE INDEX idx_unindexed ON " + TABLE_NAME + "(unindexed_field)");
        
        explainRs = stmt.executeQuery("EXPLAIN " + query);
        System.out.println("EXPLAIN结果:");
        printExplainResult(explainRs);
        
        startTime = System.currentTimeMillis();
        rs = stmt.executeQuery(query);
        rowCount = 0;
        while (rs.next()) {
            rowCount++;
        }
        long queryTimeWithIndex = System.currentTimeMillis() - startTime;
        
        System.out.println("查询结果: " + rowCount + " 行");
        System.out.println("查询耗时: " + queryTimeWithIndex + "ms");
        
        System.out.println("\n=== 测试结果 ===");
        System.out.println("无索引查询: " + queryTime + "ms");
        System.out.println("有索引查询: " + queryTimeWithIndex + "ms");
        System.out.println("性能提升: " + String.format("%.1f%%", (queryTime - queryTimeWithIndex) * 100.0 / queryTime));
        System.out.println("执行结果: " + (queryTime > queryTimeWithIndex ? "PASS" : "FAIL"));
        
        stmt.close();
        conn.close();
    }
    
    private static void createTable(Connection conn) throws SQLException {
        Statement stmt = conn.createStatement();
        stmt.execute("DROP TABLE IF EXISTS " + TABLE_NAME);
        stmt.execute("CREATE TABLE " + TABLE_NAME + " (" +
            "id INT PRIMARY KEY," +
            "indexed_field INT," +
            "unindexed_field VARCHAR(100)," +
            "data VARCHAR(200)" +
            ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
        System.out.println("测试表已创建（unindexed_field字段无索引）");
        stmt.close();
    }
    
    private static void insertTestData(Connection conn, int count) throws SQLException {
        System.out.println("插入 " + count + " 条测试数据...");
        
        Statement stmt = conn.createStatement();
        stmt.execute("SET autocommit=0");
        
        PreparedStatement pstmt = conn.prepareStatement(
            "INSERT INTO " + TABLE_NAME + " (id, indexed_field, unindexed_field, data) VALUES (?, ?, ?, ?)");
        
        for (int i = 0; i < count; i++) {
            pstmt.setInt(1, i);
            pstmt.setInt(2, i % 100);
            pstmt.setString(3, "value" + i);
            pstmt.setString(4, "data_" + i);
            pstmt.addBatch();
            
            if ((i + 1) % 1000 == 0) {
                pstmt.executeBatch();
                System.out.println("已插入: " + (i + 1));
            }
        }
        pstmt.executeBatch();
        stmt.execute("COMMIT");
        stmt.execute("SET autocommit=1");
        
        pstmt.close();
        stmt.close();
        System.out.println("数据插入完成");
    }
    
    private static void printExplainResult(ResultSet rs) throws SQLException {
        ResultSetMetaData metaData = rs.getMetaData();
        int columnCount = metaData.getColumnCount();
        
        // 打印表头
        for (int i = 1; i <= columnCount; i++) {
            System.out.printf("%-15s", metaData.getColumnLabel(i));
        }
        System.out.println();
        System.out.println("-".repeat(15 * columnCount));
        
        // 打印数据
        while (rs.next()) {
            for (int i = 1; i <= columnCount; i++) {
                System.out.printf("%-15s", rs.getString(i));
            }
            System.out.println();
        }
    }
}
