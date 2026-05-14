package cn.itcast.backproject.module.redis;

import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.resps.ScanResult;

import java.util.*;

/**
 * Redis Scan渐进式遍历和运维命令测试
 * 
 * 【SCAN vs KEYS】
 * KEYS: 一次性返回所有匹配的key，阻塞、慢（O(N)）
 * SCAN: 分批次遍历，每次返回少量key，不阻塞、可中断
 * 
 * 【适用场景】
 * - 生产环境遍历所有key（不能KEYS）
 * - 清理过期key（SCAN + DEL）
 * - 找出大key（SCAN + DEBUG OBJECT）
 * 
 * 【其他运维命令】
 * - INFO: 查看Redis状态
 * - DBSIZE: key总数
 * - FLUSHDB: 清空当前数据库
 * - CONFIG GET/SET: 查看/修改配置
 * - SLOWLOG: 慢查询日志
 * - MONITOR: 实时监控命令（调试用）
 * 
 * ========================================
 * 【企业场景1：生产环境找大Key】
 * 场景：Redis内存增长过快，要找出占用内存多的key
 * 实现：
 *   - SCAN遍历所有key
 *   - 对String类型：DEBUG OBJECT key（看serializedlength）
 *   - 对List/Hash/Set/ZSet：LLEN/HLEN/SCARD/ZCARD（看元素数）
 * 
 * 【企业场景2：按前缀删除缓存】
 * 场景：项目重构，要删除所有以old:开头的缓存
 * 实现：
 *   - SCAN 0 MATCH old:* COUNT 1000
 *   - 批量DEL
 * 
 * 【企业场景3：健康检查】
 * 场景：应用启动前检查Redis连接
 * 实现：
 *   - PING -> PONG
 *   - INFO memory -> used_memory_human
 *   - DBSIZE -> key数量
 */
public class RedisScanAndOpsTest {
    
    private static final String REDIS_HOST = System.getenv("REDIS_HOST") != null 
        ? System.getenv("REDIS_HOST") : "localhost";
    private static final int REDIS_PORT = System.getenv("REDIS_PORT") != null 
        ? Integer.parseInt(System.getenv("REDIS_PORT")) : 6379;
    
    public static void main(String[] args) throws Exception {
        System.out.println("=== Redis Scan和运维命令测试 ===\n");
        
        JedisPool jedisPool = new JedisPool(REDIS_HOST, REDIS_PORT);
        
        // ========== 准备测试数据 ==========
        System.out.println("========== 准备测试数据 ==========");
        prepareTestData(jedisPool);
        
        // ========== SCAN遍历 ==========
        System.out.println("\n========== SCAN渐进遍历 ==========");
        scanDemo(jedisPool);
        
        // ========== 大Key排查 ==========
        System.out.println("\n========== 大Key排查 ==========");
        bigKeyDemo(jedisPool);
        
        // ========== 运维健康检查 ==========
        System.out.println("\n========== 健康检查 ==========");
        healthCheckDemo(jedisPool);
        
        // ========== 慢查询日志 ==========
        System.out.println("\n========== 慢查询日志 ==========");
        slowlogDemo(jedisPool);
        
        jedisPool.close();
    }
    
    /**
     * 准备测试数据
     */
    private static void prepareTestData(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            // 清理旧数据
            System.out.println("1. 清理旧数据...");
            
            // 添加各类测试key
            System.out.println("2. 添加测试数据:");
            
            // String类型
            for (int i = 1; i <= 5; i++) {
                jedis.set("user:100" + i, "{\"name\":\"user" + i + "\"}");
            }
            System.out.println("   String: user:* x5");
            
            // Hash类型
            for (int i = 1; i <= 3; i++) {
                Map<String, String> user = new HashMap<>();
                user.put("name", "user" + i);
                user.put("email", "user" + i + "@xxx.com");
                jedis.hmset("user:profile:" + i, user);
            }
            System.out.println("   Hash: user:profile:* x3");
            
            // List类型
            jedis.lpush("task:queue", "task1", "task2", "task3");
            System.out.println("   List: task:queue x3");
            
            // Set类型
            jedis.sadd("tags:product:001", "手机", "5G", "旗舰");
            System.out.println("   Set: tags:product:001 x3");
            
            // ZSet类型
            Map<String, Double> scores = new HashMap<>();
            scores.put("player:001", 5000.0);
            scores.put("player:002", 8000.0);
            jedis.zadd("leaderboard", scores);
            System.out.println("   ZSet: leaderboard x2");
            
            // 大List
            List<String> bigList = new ArrayList<>();
            for (int i = 0; i < 1000; i++) {
                bigList.add("item" + i);
            }
            jedis.lpush("big:list", bigList.toArray(new String[0]));
            System.out.println("   List: big:list x1000");
            
            System.out.println("\n3. 总key数: " + jedis.dbSize());
        }
    }
    
    /**
     * SCAN遍历演示
     * 
     * 【SCAN参数】
     * - cursor: 游标，第一次0，之后用返回的cursor，直到再次为0
     * - MATCH pattern: key匹配模式
     * - COUNT count: 期望返回的key数量（不保证精确）
     * 
     * 【注意事项】
     * - SCAN是渐进式的，遍历过程中可能新增/删除key
     * - 不能保证遍历完整性，仅供参考
     * - 生产环境禁止用KEYS，用SCAN
     */
    private static void scanDemo(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            // 遍历所有key
            System.out.println("1. SCAN遍历所有key:");
            String cursor = "0";
            int totalCount = 0;
            int iterations = 0;
            
            do {
                ScanResult<String> result = jedis.scan(cursor, 
                    new redis.clients.jedis.params.ScanParams().count(10));
                cursor = result.getCursor();
                List<String> keys = result.getResult();
                
                totalCount += keys.size();
                iterations++;
                
                if (!keys.isEmpty()) {
                    System.out.println("   批次" + iterations + ": " + keys);
                }
                
            } while (!cursor.equals("0"));
            
            System.out.println("   总共遍历: " + totalCount + "个key, " + iterations + "次迭代");
            
            // 按前缀搜索
            System.out.println("\n2. 按前缀搜索'user:':");
            cursor = "0";
            List<String> userKeys = new ArrayList<>();
            
            do {
                ScanResult<String> result = jedis.scan(cursor, 
                    new redis.clients.jedis.params.ScanParams().match("user:*").count(100));
                cursor = result.getCursor();
                userKeys.addAll(result.getResult());
            } while (!cursor.equals("0"));
            
            System.out.println("   找到: " + userKeys);
            
            // 搜索大List
            System.out.println("\n3. 搜索以'big:'开头的key:");
            cursor = "0";
            do {
                ScanResult<String> result = jedis.scan(cursor, 
                    new redis.clients.jedis.params.ScanParams().match("big:*").count(100));
                cursor = result.getCursor();
                for (String key : result.getResult()) {
                    Long len = jedis.llen(key);
                    System.out.println("   " + key + ": " + len + "个元素");
                }
            } while (!cursor.equals("0"));
        }
    }
    
    /**
     * 大Key排查演示
     * 
     * 【识别大Key】
     * - String: 看值大小（>10KB算大）
     * - List/Hash/Set/ZSet: 看元素数量
     * - 大Key会导致: 内存不足、阻塞（DEL/SORT等操作慢）
     */
    private static void bigKeyDemo(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            System.out.println("1. 找出大Key:");
            
            String cursor = "0";
            List<Map.Entry<String, Long>> bigKeys = new ArrayList<>();
            
            do {
                ScanResult<String> result = jedis.scan(cursor, 
                    new redis.clients.jedis.params.ScanParams().count(100));
                cursor = result.getCursor();
                
                for (String key : result.getResult()) {
                    long size = 0;
                    String type = jedis.type(key);
                    
                    switch (type) {
                        case "string":
                            size = jedis.get(key).length();
                            break;
                        case "list":
                            size = jedis.llen(key);
                            break;
                        case "hash":
                            size = jedis.hlen(key);
                            break;
                        case "set":
                            size = jedis.scard(key);
                            break;
                        case "zset":
                            size = jedis.zcard(key);
                            break;
                    }
                    
                    if (size > 100) { // 阈值100
                        bigKeys.add(new AbstractMap.SimpleEntry<>(key + " (" + type + ")", size));
                    }
                }
            } while (!cursor.equals("0"));
            
            // 按大小排序
            bigKeys.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
            
            System.out.println("   大Key列表 (元素数>100):");
            for (Map.Entry<String, Long> entry : bigKeys) {
                System.out.println("   - " + entry.getKey() + ": " + entry.getValue() + "个元素");
            }
            
            if (bigKeys.isEmpty()) {
                System.out.println("   未发现明显大Key");
            }
        }
    }
    
    /**
     * 健康检查演示
     */
    private static void healthCheckDemo(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            System.out.println("1. 连接测试:");
            String pong = jedis.ping();
            System.out.println("   PING -> " + pong);
            
            System.out.println("\n2. 服务器信息:");
            String version = jedis.info("server").split("\n")[0];
            System.out.println("   " + version.split(":")[0] + ": " + version.split(":")[1]);
            
            System.out.println("\n3. 内存信息:");
            String memoryInfo = jedis.info("memory");
            for (String line : memoryInfo.split("\n")) {
                if (line.startsWith("used_memory_human:") || 
                    line.startsWith("mem_fragmentation_ratio:") ||
                    line.startsWith("maxmemory_human:")) {
                    System.out.println("   " + line);
                }
            }
            
            System.out.println("\n4. Key统计:");
            System.out.println("   dbSize: " + jedis.dbSize());
            
            System.out.println("\n5. 客户端信息:");
            String clientsInfo = jedis.info("clients");
            for (String line : clientsInfo.split("\n")) {
                if (line.startsWith("connected_clients:") ||
                    line.startsWith("blocked_clients:")) {
                    System.out.println("   " + line);
                }
            }
            
            System.out.println("\n6. 持久化信息:");
            String persisInfo = jedis.info("persistence");
            for (String line : persisInfo.split("\n")) {
                if (line.startsWith("rdb_last_save_time:") ||
                    line.startsWith("aof_last_write_status:")) {
                    System.out.println("   " + line);
                }
            }
        }
    }
    
    /**
     * 慢查询日志演示
     */
    private static void slowlogDemo(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            // 获取最近10条慢查询
            System.out.println("1. 最近慢查询:");
            List<redis.clients.jedis.resps.Slowlog> slowLogs = jedis.slowlogGet(10);

            if (slowLogs.isEmpty()) {
                System.out.println("   无慢查询记录");
            } else {
                for (redis.clients.jedis.resps.Slowlog log : slowLogs) {
                    System.out.println("   命令: " + log.getArgs());
                    System.out.println("   执行时间: " + log.getExecutionTime() + "微秒");
                    System.out.println("   执行时间(毫秒): " + (log.getExecutionTime() / 1000.0) + "ms");
                    System.out.println("   ---");
                }
            }

            // 获取慢查询配置
            System.out.println("\n2. 慢查询配置:");
            Map<String, String> slowlogLen = jedis.configGet("slowlog-log-slower-than");
            System.out.println("   slowlog-log-slower-than: " + slowlogLen.get("slowlog-log-slower-than") + " 微秒");

            Map<String, String> slowlogMaxLen = jedis.configGet("slowlog-max-len");
            System.out.println("   slowlog-max-len: " + slowlogMaxLen.get("slowlog-max-len"));
        }
    }
}
