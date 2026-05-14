package cn.itcast.backproject.module.redis;

import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.Pipeline;
import redis.clients.jedis.Response;
import redis.clients.jedis.Transaction;

import java.util.*;

/**
 * Redis Pipeline和事务测试
 * 
 * 【Pipeline适用场景】
 * - 批量操作减少RTT（往返延迟）
 * - 如：批量查询商品信息、批量更新用户积分
 * 
 * 【事务(MULTI/EXEC)适用场景】
 * - 保证多个操作的原子性
 * - 注意：Redis事务不保证隔离（watch乐观锁）
 * 
 * ========================================
 * 【Pipeline企业场景】
 * 
 * 场景1：批量查询商品信息
 * 实现：
 *   Pipeline p = jedis.pipelined();
 *   for (String sku : skus) { p.get("product:" + sku); }
 *   List<Object> results = p.sync();
 * 
 * 场景2：批量更新用户积分
 * 实现：
 *   Pipeline p = jedis.pipelined();
 *   for (String userId : userIds) { p.incr("point:" + userId); }
 *   p.sync();
 * 
 * 【事务企业场景】
 * 
 * 场景1：账户转账
 * 实现：
 *   WATCH account:1001, account:1002
 *   MULTI
 *   DECRBY account:1001 100
 *   INCRBY account:1002 100
 *   EXEC
 * 
 * 场景2：商品抢购（乐观锁防超卖）
 * 实现：
 *   WATCH stock:SKU001
 *   current = GET stock:SKU001
 *   if (current > 0) {
 *     MULTI
 *     DECR stock:SKU001
 *     EXEC
 *   } else {
 *     UNWATCH
 *   }
 */
public class RedisPipelineTest {
    
    private static final String REDIS_HOST = System.getenv("REDIS_HOST") != null 
        ? System.getenv("REDIS_HOST") : "localhost";
    private static final int REDIS_PORT = System.getenv("REDIS_PORT") != null 
        ? Integer.parseInt(System.getenv("REDIS_PORT")) : 6379;
    
    public static void main(String[] args) throws Exception {
        System.out.println("=== Redis Pipeline和事务测试 ===\n");
        
        JedisPool jedisPool = new JedisPool(REDIS_HOST, REDIS_PORT);
        
        // ========== Pipeline场景 ==========
        System.out.println("========== Pipeline批量操作 ==========");
        pipelineDemo(jedisPool);
        
        // ========== 事务场景 ==========
        System.out.println("\n========== 事务场景 ==========");
        transactionDemo(jedisPool);
        
        // ========== Pipeline vs 普通操作对比 ==========
        System.out.println("\n========== Pipeline性能对比 ==========");
        pipelinePerformanceDemo(jedisPool);
        
        // ========== 命令说明 ==========
        System.out.println("\n========== 命令说明 ==========");
        System.out.println("Pipeline:");
        System.out.println("  - 批量发送命令，合并RTT");
        System.out.println("  - 不是原子操作，部分失败不影响其他");
        System.out.println("  - jedis.pipelined() -> write commands -> sync()/close()");
        System.out.println();
        System.out.println("Transaction:");
        System.out.println("  - MULTI: 开启事务");
        System.out.println("  - EXEC: 执行事务");
        System.out.println("  - DISCARD: 取消事务");
        System.out.println("  - WATCH: 乐观锁，监视key变化");
        System.out.println("  - UNWATCH: 取消监视");
        
        jedisPool.close();
    }
    
    /**
     * Pipeline场景演示
     * 
     * 【使用场景】
     * 1. 批量查询：如商品详情页，一次查几十个SKU的信息
     * 2. 批量写入：如导入数据、批量更新
     * 3. 减少网络开销：如循环中多次操作
     */
    private static void pipelineDemo(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            String[] productSkus = {"SKU001", "SKU002", "SKU003", "SKU004", "SKU005"};
            
            // 先写入一些测试数据
            System.out.println("1. 批量写入测试数据:");
            for (String sku : productSkus) {
                String productJson = "{\"sku\":\"" + sku + "\",\"name\":\"商品" + sku + "\",\"price\":99.99}";
                jedis.set("product:" + sku, productJson);
            }
            System.out.println("   写入5个商品信息");
            
            // ========== 普通逐个查询 ==========
            System.out.println("\n2. 普通方式逐个查询:");
            long start = System.currentTimeMillis();
            for (String sku : productSkus) {
                jedis.get("product:" + sku);
            }
            long normalTime = System.currentTimeMillis() - start;
            System.out.println("   耗时: " + normalTime + "ms");
            
            // ========== Pipeline批量查询 ==========
            System.out.println("\n3. Pipeline批量查询:");
            start = System.currentTimeMillis();
            Pipeline pipeline = jedis.pipelined();
            for (String sku : productSkus) {
                pipeline.get("product:" + sku);
            }
            List<Object> responses = pipeline.syncAndReturnAll();
            long pipelineTime = System.currentTimeMillis() - start;
            
            for (Object resp : responses) {
                System.out.println("   " + resp);
            }
            System.out.println("   耗时: " + pipelineTime + "ms");
            
            System.out.println("\n4. 性能提升: " + String.format("%.1f%%", (normalTime - pipelineTime) * 100.0 / normalTime));
        }
    }
    
    /**
     * 事务场景演示
     * 
     * 【Redis事务特点】
     * 1. 批量执行：MULTI后所有命令入队，EXEC统一执行
     * 2. 原子性：EXEC要么全执行，要么全不执行
     * 3. 无隔离：执行过程中其他命令可以插入（不像MySQL的隔离级别）
     * 4. 不支持回滚：命令失败不会自动回滚（语法错误除外）
     */
    private static void transactionDemo(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            
            // ===== 场景1：简单转账 =====
            System.out.println("【场景1：账户转账】");
            String account1 = "account:1001";
            String account2 = "account:1002";
            
            jedis.set(account1, "1000");
            jedis.set(account2, "500");
            System.out.println("1. 初始余额: " + account1 + "=" + jedis.get(account1) + 
                             ", " + account2 + "=" + jedis.get(account2));
            
            // 开启事务转账
            jedis.watch(account1, account2); // 监视账户余额变化
            
            String balance1 = jedis.get(account1);
            String balance2 = jedis.get(account2);
            
            if (Integer.parseInt(balance1) >= 100) {
                Transaction tx = jedis.multi();
                tx.decrBy(account1, 100);
                tx.incrBy(account2, 100);
                List<Object> results = tx.exec();
                
                if (results != null) {
                    System.out.println("2. 转账100成功: " + account1 + "=" + jedis.get(account1) + 
                                      ", " + account2 + "=" + jedis.get(account2));
                }
            } else {
                jedis.unwatch();
                System.out.println("2. 余额不足，转账失败");
            }
            
            // ===== 场景2：商品上架（乐观锁） =====
            System.out.println("\n【场景2：商品上架】");
            String productKey = "product:SKU100";
            String stockKey = "stock:SKU100";
            
            jedis.set(productKey, "0"); // 0表示未上架
            jedis.set(stockKey, "100");
            
            System.out.println("1. 初始状态: 上架=" + jedis.get(productKey) + ", 库存=" + jedis.get(stockKey));
            
            // 模拟并发上架
            System.out.println("\n2. 模拟并发上架（使用Watch乐观锁）:");
            
            // 第一次尝试上架
            jedis.watch(productKey);
            String currentStatus = jedis.get(productKey);
            if ("0".equals(currentStatus)) {
                Transaction tx = jedis.multi();
                tx.set(productKey, "1"); // 设为上架
                tx.incr(stockKey); // 更新库存
                List<Object> results = tx.exec();
                if (results != null) {
                    System.out.println("   线程A: 上架成功! status=" + jedis.get(productKey) + 
                                       ", stock=" + jedis.get(stockKey));
                }
            } else {
                jedis.unwatch();
                System.out.println("   线程A: 上架失败，商品已上架");
            }
            
            // 第二次尝试上架（应该失败）
            jedis.watch(productKey);
            currentStatus = jedis.get(productKey);
            if ("0".equals(currentStatus)) {
                Transaction tx = jedis.multi();
                tx.set(productKey, "1");
                List<Object> results = tx.exec();
                if (results != null) {
                    System.out.println("   线程B: 上架成功!");
                }
            } else {
                jedis.unwatch();
                System.out.println("   线程B: 上架失败，商品已上架 (被线程A修改)");
            }
        }
    }
    
    /**
     * Pipeline性能对比演示
     * 
     * 【原理】
     * 普通模式：发命令1 -> 等响应 -> 发命令2 -> 等响应 -> ...
     * Pipeline：发命令1 -> 发命令2 -> ... -> 收响应1 -> 收响应2 -> ...
     * 
     * 【适用条件】
     * 1. 命令之间没有依赖关系
     * 2. 需要批量操作减少RTT
     * 3. 不在意部分失败
     */
    private static void pipelinePerformanceDemo(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            int batchSize = 100;
            
            // 准备数据
            String keyPrefix = "perf:test:";
            for (int i = 0; i < batchSize; i++) {
                jedis.set(keyPrefix + i, "value" + i);
            }
            
            // ========== 普通模式：逐个写入 ==========
            System.out.println("1. 普通模式逐个写入" + batchSize + "条:");
            long start = System.currentTimeMillis();
            for (int i = 0; i < batchSize; i++) {
                jedis.set(keyPrefix + "normal:" + i, "value" + i);
            }
            long normalTime = System.currentTimeMillis() - start;
            System.out.println("   耗时: " + normalTime + "ms");
            
            // ========== Pipeline模式：批量写入 ==========
            System.out.println("\n2. Pipeline模式批量写入" + batchSize + "条:");
            start = System.currentTimeMillis();
            Pipeline pipeline = jedis.pipelined();
            for (int i = 0; i < batchSize; i++) {
                pipeline.set(keyPrefix + "pipeline:" + i, "value" + i);
            }
            pipeline.sync();
            long pipelineTime = System.currentTimeMillis() - start;
            System.out.println("   耗时: " + pipelineTime + "ms");
            
            // ========== 批量读取对比 ==========
            System.out.println("\n3. 普通模式逐个读取" + batchSize + "条:");
            start = System.currentTimeMillis();
            for (int i = 0; i < batchSize; i++) {
                jedis.get(keyPrefix + "normal:" + i);
            }
            normalTime = System.currentTimeMillis() - start;
            System.out.println("   耗时: " + normalTime + "ms");
            
            System.out.println("\n4. Pipeline模式批量读取" + batchSize + "条:");
            start = System.currentTimeMillis();
            pipeline = jedis.pipelined();
            for (int i = 0; i < batchSize; i++) {
                pipeline.get(keyPrefix + "pipeline:" + i);
            }
            List<Object> results = pipeline.syncAndReturnAll();
            pipelineTime = System.currentTimeMillis() - start;
            System.out.println("   收到响应: " + results.size() + "条");
            System.out.println("   耗时: " + pipelineTime + "ms");
            
            // 清理测试数据
            for (int i = 0; i < batchSize * 2 + batchSize; i++) {
                jedis.del(keyPrefix + i);
                jedis.del(keyPrefix + "normal:" + i);
                jedis.del(keyPrefix + "pipeline:" + i);
            }
        }
    }
}
