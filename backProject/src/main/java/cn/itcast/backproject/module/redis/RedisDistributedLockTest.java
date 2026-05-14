package cn.itcast.backproject.module.redis;

import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.params.SetParams;

import java.util.Collections;
import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Redis分布式锁测试
 * 
 * 【企业场景1：商品库存扣减 - 防止超卖】
 * 场景：双十一秒杀活动，10万件商品，100万人抢购
 * 问题：多台服务器同时处理，可能卖超
 * 解决：用分布式锁保证同一时刻只有1个请求能扣库存
 * 
 * 【企业场景2：订单支付幂等性控制】
 * 场景：用户点击支付按钮，网络超时，APP重复提交
 * 问题：同一订单被扣款多次
 * 解决：分布式锁保证支付接口的幂等性
 * 
 * 【企业场景3：秒杀活动参与资格】
 * 场景：限制每个用户只能参与1次秒杀
 * 问题：多台服务器上用户同时请求
 * 解决：分布式锁+Redis SET记录用户参与状态
 * 
 * 【企业场景4：分布式任务调度】
 * 场景：多台服务器部署定时任务，需要只有1台执行
 * 问题：多台同时执行造成数据不一致
 * 解决：抢锁成功的才执行任务
 * 
 * 【企业场景5：接口限流】
 * 场景：限制每个IP每分钟只能请求100次
 * 问题：本地限流无法跨服务器统计
 * 解决：Redis计数器+分布式锁协同控制
 */
public class RedisDistributedLockTest {
    
    private static final String REDIS_HOST = System.getenv("REDIS_HOST") != null 
        ? System.getenv("REDIS_HOST") : "localhost";
    private static final int REDIS_PORT = System.getenv("REDIS_PORT") != null 
        ? Integer.parseInt(System.getenv("REDIS_PORT")) : 6379;
    private static final String STOCK_KEY = "stock:product1";
    private static final int INITIAL_STOCK = 100;
    private static final int THREAD_COUNT = 10;
    private static final int LOCK_TIMEOUT_SECONDS = 10;
    
    public static void main(String[] args) throws Exception {
        System.out.println("=== Redis 分布式锁测试 ===");
        System.out.println("Redis: " + REDIS_HOST + ":" + REDIS_PORT);
        System.out.println("初始库存: " + INITIAL_STOCK);
        System.out.println("并发线程: " + THREAD_COUNT + "\n");
        
        JedisPool jedisPool = new JedisPool(REDIS_HOST, REDIS_PORT);
        
        try (Jedis jedis = jedisPool.getResource()) {
            // 初始化库存
            jedis.set(STOCK_KEY, String.valueOf(INITIAL_STOCK));
            System.out.println("库存初始化完成: " + INITIAL_STOCK);
        }
        
        AtomicInteger lockSuccessCount = new AtomicInteger(0);
        AtomicInteger lockFailCount = new AtomicInteger(0);
        CountDownLatch latch = new CountDownLatch(THREAD_COUNT);
        
        // 10个线程同时扣减库存
        for (int i = 0; i < THREAD_COUNT; i++) {
            final int threadId = i;
            new Thread(() -> {
                try (Jedis jedis = jedisPool.getResource()) {
                    String lockKey = "lock:" + STOCK_KEY;
                    // 【核心】锁的value必须是唯一值，用于安全释放
                    // 场景：防止误删别人的锁（业务处理超时自动释放后，下一个请求拿到锁，老请求又去释放）
                    String lockValue = "thread-" + threadId + "-" + System.currentTimeMillis();
                    
                    // ========================================
                    // 【企业实战技巧】
                    // 1. 锁的key设计：{业务类型}:{业务ID}:lock
                    //    例如：order:payment:12345:lock
                    //         product:stock:SKU001:lock
                    // 2. 过期时间要大于业务处理时间
                    // 3. value用UUID，保证唯一性
                    // ========================================
                    
                    // 【SET NX EX】是原子操作，保证加锁和设置过期时间一步完成
                    // NX: Not Exists，只有key不存在时才设置成功
                    // EX: 设置过期时间（秒）
                    SetParams params = SetParams.setParams().nx().ex(LOCK_TIMEOUT_SECONDS);
                    String result = jedis.set(lockKey, lockValue, params);
                    
                    if ("OK".equals(result)) {
                        lockSuccessCount.incrementAndGet();
                        System.out.println("[线程" + threadId + "] 获取锁成功");
                        
                        // 模拟业务处理（库存扣减）
                        // 【注意】这里sleep模拟的是真实业务耗时，如数据库查询、远程调用等
                        // 真实场景可能需要：1.查询库存 2.计算价格 3.扣减库存 4.记录流水
                        Thread.sleep(50 + new Random().nextInt(100));
                        
                        // 扣减库存
                        String stockStr = jedis.get(STOCK_KEY);
                        int stock = stockStr != null ? Integer.parseInt(stockStr) : 0;
                        
                        if (stock > 0) {
                            jedis.decr(STOCK_KEY);
                            System.out.println("[线程" + threadId + "] 扣减库存成功，剩余: " + (stock - 1));
                        } else {
                            System.out.println("[线程" + threadId + "] 库存不足，扣减失败");
                        }
                        
                        // ========================================
                        // 【安全释放锁 - 用Lua脚本保证原子性】
                        // 错误写法：
                        //   if (jedis.get(lockKey).equals(lockValue)) {
                        //       jedis.del(lockKey);  // 可能删掉别人的锁！
                        //   }
                        // 正确写法：在Lua脚本中判断和删除是原子操作
                        // ========================================
                        String luaScript = 
                            "if redis.call('get', KEYS[1]) == ARGV[1] then " +
                            "return redis.call('del', KEYS[1]) else return 0 end";
                        jedis.eval(luaScript, Collections.singletonList(lockKey), Collections.singletonList(lockValue));
                        System.out.println("[线程" + threadId + "] 释放锁");
                    } else {
                        lockFailCount.incrementAndGet();
                        System.out.println("[线程" + threadId + "] 获取锁失败");
                    }
                } catch (Exception e) {
                    System.err.println("[线程" + threadId + "] 异常: " + e.getMessage());
                } finally {
                    latch.countDown();
                }
            }, "Thread-" + i).start();
        }
        
        latch.await();
        
        // 获取最终库存
        try (Jedis jedis = jedisPool.getResource()) {
            String finalStock = jedis.get(STOCK_KEY);
            System.out.println("\n=== 测试结果 ===");
            System.out.println("锁获取成功: " + lockSuccessCount.get());
            System.out.println("锁获取失败: " + lockFailCount.get());
            System.out.println("最终库存: " + finalStock);
            System.out.println("执行结果: " + (Integer.parseInt(finalStock) >= 0 ? "PASS" : "FAIL"));
        }
        
        jedisPool.close();
    }
}
