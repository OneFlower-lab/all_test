package cn.itcast.backproject.module.mysql;

/**
 * MySQL模块测试类
 * 
 * 功能点：
 * 1. 批量插入优化：开启rewriteBatchedStatements=true，对比单条插入与批量插入（1万条）的耗时差异
 * 2. 事务隔离级别演示：两个会话分别设置READ COMMITTED和REPEATABLE READ，演示不可重复读和幻读现象
 * 3. 连接池监控：通过HikariCP的getActiveConnections()和getTotalConnections()打印连接池状态
 * 4. 慢查询模拟：在无索引字段上执行WHERE条件查询，打印EXPLAIN结果（type=ALL），记录查询耗时
 */
public class MySqlTest {
    
    public static void main(String[] args) {
        System.out.println("=== MySQL模块测试 ===");
        System.out.println("1. BatchInsertTest - 批量插入优化测试");
        System.out.println("2. TransactionIsolationTest - 事务隔离级别演示");
        System.out.println("3. ConnectionPoolMonitorTest - 连接池监控测试");
        System.out.println("4. SlowQueryTest - 慢查询模拟测试");
        System.out.println("\n注意: 需要配置MySQL服务器地址（通过环境变量或配置文件）");
    }
}
