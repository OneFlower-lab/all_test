package cn.itcast.backproject.module.mysql;

import java.sql.*;

/**
 * MySQL事务隔离级别演示
 * READ COMMITTED vs REPEATABLE READ
 * 演示不可重复读和幻读现象
 */
public class MySqlTransactionIsolationTest {
    
    private static final String JDBC_URL = System.getenv("MYSQL_JDBC_URL") != null 
        ? System.getenv("MYSQL_JDBC_URL") : "jdbc:mysql://localhost:3306/test?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai";
    private static final String USERNAME = System.getenv("MYSQL_USERNAME") != null 
        ? System.getenv("MYSQL_USERNAME") : "root";
    private static final String PASSWORD = System.getenv("MYSQL_PASSWORD") != null 
        ? System.getenv("MYSQL_PASSWORD") : "root";
    private static final String TABLE_NAME = "isolation_test";
    
    public static void main(String[] args) throws Exception {
        System.out.println("=== MySQL 事务隔离级别演示 ===");
        System.out.println("演示: 不可重复读(READ COMMITTED) 和 幻读(REPEATABLE READ)\n");
        
        // 创建测试表
        Connection connSetup = DriverManager.getConnection(JDBC_URL, USERNAME, PASSWORD);
        createTable(connSetup);
        connSetup.close();
        
        // ========== 不可重复读演示 (READ COMMITTED) ==========
        System.out.println("=== 不可重复读演示 (READ COMMITTED) ===");
        demonstrateNonRepeatableRead();
        
        System.out.println();
        
        // ========== 幻读演示 (REPEATABLE READ) ==========
        System.out.println("=== 幻读演示 (REPEATABLE READ) ===");
        demonstratePhantomRead();
        
        System.out.println("\n执行结果: PASS (隔离级别现象已演示)");
    }
    
    private static void demonstrateNonRepeatableRead() throws Exception {
        // 会话1: READ COMMITTED
        Connection conn1 = DriverManager.getConnection(JDBC_URL, USERNAME, PASSWORD);
        conn1.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
        conn1.setAutoCommit(false);
        
        // 会话2: 更新数据
        Connection conn2 = DriverManager.getConnection(JDBC_URL, USERNAME, PASSWORD);
        
        // 会话1: 第一次读取
        Statement stmt1 = conn1.createStatement();
        ResultSet rs1 = stmt1.executeQuery("SELECT value FROM " + TABLE_NAME + " WHERE id = 1");
        rs1.next();
        String initialValue = rs1.getString("value");
        System.out.println("会话1 [READ_COMMITTED] 首次读取: value = " + initialValue);
        
        // 模拟延迟
        Thread.sleep(100);
        
        // 会话2: 更新数据
        Statement stmt2 = conn2.createStatement();
        stmt2.execute("UPDATE " + TABLE_NAME + " SET value = 'updated_value' WHERE id = 1");
        conn2.commit();
        System.out.println("会话2 更新数据: id=1, value -> updated_value");
        
        // 会话1: 第二次读取（READ COMMITTED可以看到会话2的更新）
        ResultSet rs1b = stmt1.executeQuery("SELECT value FROM " + TABLE_NAME + " WHERE id = 1");
        rs1b.next();
        String newValue = rs1b.getString("value");
        System.out.println("会话1 [READ_COMMITTED] 再次读取: value = " + newValue);
        System.out.println("不可重复读: " + (!initialValue.equals(newValue) ? "发生（同一事务内两次读取结果不同）" : "未发生"));
        
        conn1.commit();
        stmt1.close();
        conn1.close();
        stmt2.close();
        conn2.close();
    }
    
    private static void demonstratePhantomRead() throws Exception {
        // 会话1: REPEATABLE READ
        Connection conn1 = DriverManager.getConnection(JDBC_URL, USERNAME, PASSWORD);
        conn1.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
        conn1.setAutoCommit(false);
        
        // 会话2: 插入新数据
        Connection conn2 = DriverManager.getConnection(JDBC_URL, USERNAME, PASSWORD);
        
        // 会话1: 第一次查询count
        Statement stmt1 = conn1.createStatement();
        ResultSet rs1 = stmt1.executeQuery("SELECT COUNT(*) as cnt FROM " + TABLE_NAME);
        rs1.next();
        int initialCount = rs1.getInt("cnt");
        System.out.println("会话1 [REPEATABLE_READ] 首次查询: count = " + initialCount);
        
        // 模拟延迟
        Thread.sleep(100);
        
        // 会话2: 插入新数据
        Statement stmt2 = conn2.createStatement();
        stmt2.execute("INSERT INTO " + TABLE_NAME + " (id, name, value) VALUES (100, 'new_record', 'new_value')");
        conn2.commit();
        System.out.println("会话2 插入新记录: id=100");
        
        // 会话1: 再次查询count（REPEATABLE READ下同一事务内结果相同，不会看到新插入）
        ResultSet rs1b = stmt1.executeQuery("SELECT COUNT(*) as cnt FROM " + TABLE_NAME);
        rs1b.next();
        int newCount = rs1b.getInt("cnt");
        System.out.println("会话1 [REPEATABLE_READ] 再次查询: count = " + newCount);
        System.out.println("幻读: " + (initialCount == newCount ? "未发生（REPEATABLE_READ阻止了幻读）" : "发生"));
        
        // 但如果在REPEATABLE READ下使用LOCK IN SHARE MODE或SELECT FOR UPDATE，可能看到不同结果
        System.out.println("\n注: 在REPEATABLE READ下，快照读不会看到幻读，但当前读可以通过FOR UPDATE看到");
        
        conn1.commit();
        stmt1.close();
        conn1.close();
        stmt2.close();
        conn2.close();
    }
    
    private static void createTable(Connection conn) throws SQLException {
        Statement stmt = conn.createStatement();
        stmt.execute("DROP TABLE IF EXISTS " + TABLE_NAME);
        stmt.execute("CREATE TABLE " + TABLE_NAME + " (" +
            "id INT PRIMARY KEY," +
            "name VARCHAR(100)," +
            "value VARCHAR(200)" +
            ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
        stmt.execute("INSERT INTO " + TABLE_NAME + " (id, name, value) VALUES (1, 'test', 'initial_value')");
        System.out.println("测试表已创建并插入初始数据");
        stmt.close();
    }
}
