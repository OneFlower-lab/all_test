package cn.itcast.backproject.module.redis;

import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Redis List类型操作测试
 * 
 * 【List类型特点】
 * - 有序、可重复
 * - 双向链表，两端操作O(1)，中间操作O(n)
 * - 常用作：队列(FIFO)、栈(FILO)、最新消息列表
 * 
 * ========================================
 * 【企业场景1：最新消息/动态列表】
 * 场景：微博/微信朋友圈，展示最新N条动态
 * 实现：
 *   - 用户发新动态: LPUSH user:timeline:{userId} {dynamicId}
 *   - 获取最新10条: LRANGE user:timeline:{userId} 0 9
 *   - 超过1000条自动清理: LTRIM user:timeline:{userId} 0 999
 * 
 * 【企业场景2：消息队列（异步任务）】
 * 场景：订单完成后，发送通知（短信/推送）
 * 实现：
 *   - 生产者: LPUSH queue:notify {messageJson}
 *   - 消费者: BRPOP queue:notify 0 (阻塞等待)
 *   - 特点: 简单，但无持久化，不适合高可靠场景
 * 
 * 【企业场景3：抢购排队队列】
 * 场景：秒杀活动，库存售罄后用户排队等待补货
 * 实现：
 *   - 用户加入队列: LPUSH queue:seckill:waiting {userId}
 *   - 通知用户: BRPOP queue:seckill:waiting 0
 *   - 队列长度: LLEN queue:seckill:waiting
 * 
 * 【企业场景4：历史操作日志】
 * 场景：记录用户最近100次操作记录
 * 实现：
 *   - 每次操作: LPUSH user:actions:{userId} {action}
 *   - LTRIM保持固定长度: LTRIM user:actions:{userId} 0 99
 *   - 查看历史: LRANGE user:actions:{userId} 0 99
 * 
 * 【企业场景5：最新商品列表】
 * 场景：电商首页展示最新上架商品
 * 实现：
 *   - 上架新品: LPUSH product:newest {productJson}
 *   - 展示前20个: LRANGE product:newest 0 19
 *   - 保持最多100个: LTRIM product:newest 0 99
 */
public class RedisListOperationTest {
    
    private static final String REDIS_HOST = System.getenv("REDIS_HOST") != null 
        ? System.getenv("REDIS_HOST") : "localhost";
    private static final int REDIS_PORT = System.getenv("REDIS_PORT") != null 
        ? Integer.parseInt(System.getenv("REDIS_PORT")) : 6379;
    
    public static void main(String[] args) throws Exception {
        System.out.println("=== Redis List类型操作测试 ===\n");
        
        JedisPool jedisPool = new JedisPool(REDIS_HOST, REDIS_PORT);
        
        // ========== 场景1：最新消息列表 ==========
        System.out.println("========== 场景1：最新消息列表 ==========");
        timelineDemo(jedisPool);
        
        // ========== 场景2：异步消息队列 ==========
        System.out.println("\n========== 场景2：异步消息队列 ==========");
        messageQueueDemo(jedisPool);
        
        // ========== 场景3：抢购排队 ==========
        System.out.println("\n========== 场景3：抢购排队队列 ==========");
        seckillQueueDemo(jedisPool);
        
        // ========== List高频命令 ==========
        System.out.println("\n========== List高频命令 ==========");
        System.out.println("LPUSH key value [value ...] (头部插入)");
        System.out.println("RPUSH key value [value ...] (尾部插入)");
        System.out.println("LPOP key / RPOP key");
        System.out.println("LRANGE key start stop");
        System.out.println("LLEN key");
        System.out.println("LINDEX key index");
        System.out.println("LINSERT key BEFORE|AFTER pivot value");
        System.out.println("LTRIM key start stop (修剪列表)");
        System.out.println("BLPOP key [key ...] timeout (阻塞LPOP)");
        System.out.println("BRPOP key [key ...] timeout (阻塞RPOP)");
        System.out.println("RPOPLPUSH source destination (移动元素)");
        
        jedisPool.close();
    }
    
    /**
     * 场景1：最新消息列表（Timeline）
     * 
     * 【微博/朋友圈timeline实现】
     * 1. 用户发新动态，LPUSH到自己的timeline
     * 2. 读取timeline时，LRANGE获取最新N条
     * 3. LTRIM保持列表长度，防止内存膨胀
     * 
     * 【生产消费场景】
     * 生产者：发消息时LPUSH
     * 消费者：读消息时LRANGE
     */
    private static void timelineDemo(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            String userId = "1001";
            String timelineKey = "timeline:" + userId;
            
            // 清空旧数据
            jedis.del(timelineKey);
            
            // 模拟：用户发了5条动态
            System.out.println("1. 用户发布动态:");
            String[] messages = {
                "今天天气真好",
                "刚看完《流浪地球2》",
                "新买的手机到了",
                "加班到深夜",
                "周末去爬山"
            };
            
            for (int i = 0; i < messages.length; i++) {
                String msgJson = "{\"id\":" + (i + 1) + ",\"content\":\"" + messages[i] + "\",\"time\":\"" + 
                    LocalDateTime.now().minusHours(messages.length - i - 1).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME) + "\"}";
                jedis.lpush(timelineKey, msgJson);
                System.out.println("   发布: " + messages[i]);
            }
            
            // 设置过期时间（用户可能不再活跃）
            jedis.expire(timelineKey, 7 * 24 * 3600); // 7天
            
            // 获取最新3条动态
            System.out.println("\n2. 获取最新3条动态:");
            List<String> latest = jedis.lrange(timelineKey, 0, 2);
            for (int i = 0; i < latest.size(); i++) {
                System.out.println("   " + (i + 1) + ". " + latest.get(i));
            }
            
            // 获取全部动态
            System.out.println("\n3. 获取全部动态:");
            List<String> all = jedis.lrange(timelineKey, 0, -1);
            System.out.println("   共 " + all.size() + " 条");
            
            // 列表长度
            System.out.println("\n4. 列表长度: " + jedis.llen(timelineKey));
            
            // LTRIM模拟：只保留最新10条
            System.out.println("\n5. LTRIM保留最新10条（实际场景限制1000条）:");
            jedis.ltrim(timelineKey, 0, 9);
            System.out.println("   修剪后长度: " + jedis.llen(timelineKey));
        }
    }
    
    /**
     * 场景2：异步消息队列
     * 
     * 【LPUSH + BRPOP实现队列】
     * - LPUSH: 生产者往队列头部插入消息
     * - BRPOP: 消费者从队列尾部阻塞读取（队列空则等待）
     * 
     * 【特点】
     * 优点：简单，天然 FIFO
     * 缺点：无持久化（Redis重启会丢）、无消费确认、无消息重试
     * 
     * 【生产环境建议】
     * - 高可靠场景用 Kafka/RabbitMQ/RocketMQ
     * - 简单异步任务可用 Redis
     * - 需要持久化可开启 Redis AOF
     */
    private static void messageQueueDemo(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            String queueKey = "queue:notify";
            
            // 清空队列
            jedis.del(queueKey);
            
            // 模拟生产者：订单完成后发送通知消息
            System.out.println("1. 模拟生产者发送消息:");
            String[] messages = {
                "{\"orderId\":\"A001\",\"type\":\"sms\",\"phone\":\"138****0001\"}",
                "{\"orderId\":\"A002\",\"type\":\"push\",\"userId\":\"1001\"}",
                "{\"orderId\":\"A003\",\"type\":\"email\",\"email\":\"a@xxx.com\"}",
                "{\"orderId\":\"A004\",\"type\":\"sms\",\"phone\":\"138****0004\"}"
            };
            
            for (String msg : messages) {
                jedis.lpush(queueKey, msg);
                System.out.println("   发送: " + msg);
            }
            
            // 模拟消费者：有新消息就处理
            System.out.println("\n2. 模拟消费者处理消息:");
            while (jedis.llen(queueKey) > 0) {
                // RPOP从尾部取（先进先出）
                // BRPOP可阻塞等待（生产环境用）
                String msg = jedis.rpop(queueKey);
                if (msg != null) {
                    System.out.println("   收到: " + msg);
                    // 模拟处理耗时
                    Thread.sleep(100);
                }
            }
            
            System.out.println("\n3. 队列已空，长度: " + jedis.llen(queueKey));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
    
    /**
     * 场景3：抢购排队队列
     * 
     * 【场景描述】
     * 1. 秒杀商品售罄后，用户可以加入"到货通知"队列
     * 2. 当有用户取消订单/退款时，从队列取用户通知
     * 3. 队列按加入顺序（FIFO）公平通知
     * 
     * 【LPUSH + BRPOP组合】
     * - LPUSH: 用户加入队尾（实际上是头部，但逻辑上是队列末端）
     * - BRPOP: 工作人员获取下一个待通知用户
     */
    private static void seckillQueueDemo(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            String queueKey = "seckill:SKU001:notify";
            
            // 清空队列
            jedis.del(queueKey);
            
            // 模拟：商品售罄，100个用户排队等待
            System.out.println("1. 商品售罄，用户加入通知队列:");
            for (int i = 1; i <= 5; i++) {
                String userInfo = "{\"userId\":" + (1000 + i) + ",\"joinTime\":\"" + 
                    LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME) + "\"}";
                jedis.lpush(queueKey, userInfo);
                System.out.println("   用户" + (1000 + i) + "加入队列");
            }
            
            // 模拟：有人退款，通知队列中第一个等待的用户
            System.out.println("\n2. 有商品到货，通知等待用户:");
            System.out.println("   当前队列长度: " + jedis.llen(queueKey));
            
            // 取出队首（RPOP先进先出）
            String firstUser = jedis.rpop(queueKey);
            if (firstUser != null) {
                System.out.println("   通知用户: " + firstUser);
            }
            
            System.out.println("\n3. 更新后队列长度: " + jedis.llen(queueKey));
            
            // 模拟批量处理：通知所有等待用户
            System.out.println("\n4. 商品大量到货，批量通知:");
            // 先加入几个模拟数据
            for (int i = 6; i <= 10; i++) {
                jedis.lpush(queueKey, "{\"userId\":" + (1000 + i) + "}");
            }
            System.out.println("   当前队列长度: " + jedis.llen(queueKey));
            
            int notifyCount = 0;
            while (jedis.llen(queueKey) > 0 && notifyCount < 3) {
                String user = jedis.rpop(queueKey);
                if (user != null) {
                    System.out.println("   通知: " + user);
                    notifyCount++;
                }
            }
            System.out.println("   剩余等待: " + jedis.llen(queueKey));
        }
    }
}
