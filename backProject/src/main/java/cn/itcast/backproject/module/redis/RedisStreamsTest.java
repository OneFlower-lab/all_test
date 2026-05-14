package cn.itcast.backproject.module.redis;

import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.StreamEntryID;
import redis.clients.jedis.params.XAddParams;
import redis.clients.jedis.params.XPendingParams;
import redis.clients.jedis.params.XReadGroupParams;
import redis.clients.jedis.resps.StreamEntry;
import redis.clients.jedis.resps.StreamPendingEntry;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Redis Streams消息队列测试
 * 
 * 【什么是Streams？】
 * Redis 5.0引入的数据类型，借鉴Kafka的设计
 * 支持：持久化、消费组、ACK确认、消息ID等特性
 * 
 * 【对比List做队列】
 * List: LPUSH + BRPOP，简单但无消费确认、无消息持久化
 * Streams: 更强大的消息队列，支持：
 *   - 消费组：多个消费者分工读消息，不重复
 *   - ACK确认：消息处理完才删除
 *   - 消息ID：可精确追踪某条消息
 *   - 范围查询：支持XREAD、XREVRANGE
 * 
 * ========================================
 * 【企业场景1：异步订单处理】
 * 场景：订单系统，接单后异步通知库存、物流、短信
 * 实现：
 *   - XADD order:notify * orderId A001 timestamp now
 *   - XREADGROUP group1 consumer1 STREAMS order:notify ">"
 *   - XACK order:notify group1 messageId
 * 
 * 【企业场景2：日志收集】
 * 场景：收集各服务的日志
 * 实现：
 *   - XADD app:logs * level INFO service payment
 *   - XREADGROUPS 多个消费者分别处理ERROR/WARN/INFO
 * 
 * 【企业场景3：实时推荐系统】
 * 场景：用户行为实时推送到推荐引擎
 * 实现：
 *   - XADD user:behavior * userId 1001 action click item 12345
 *   - 推荐引擎消费组读取
 */
public class RedisStreamsTest {
    
    private static final String REDIS_HOST = System.getenv("REDIS_HOST") != null 
        ? System.getenv("REDIS_HOST") : "localhost";
    private static final int REDIS_PORT = System.getenv("REDIS_PORT") != null 
        ? Integer.parseInt(System.getenv("REDIS_PORT")) : 6379;
    
    private static final String STREAM_KEY = "streams:orders";
    private static final String GROUP_NAME = "order-processors";
    private static final String CONSUMER_NAME = "consumer-1";
    
    public static void main(String[] args) throws Exception {
        System.out.println("=== Redis Streams消息队列测试 ===\n");
        
        JedisPool jedisPool = new JedisPool(REDIS_HOST, REDIS_PORT);
        
        // ========== 初始化 ==========
        System.out.println("========== 初始化 ==========");
        initStream(jedisPool);
        
        // ========== 生产消息 ==========
        System.out.println("\n========== 生产消息 ==========");
        producerDemo(jedisPool);
        
        // ========== 消费消息 ==========
        System.out.println("\n========== 消费消息 ==========");
        consumerDemo(jedisPool);
        
        // ========== 命令速查 ==========
        System.out.println("\n========== Streams命令速查 ==========");
        System.out.println("XADD key [MAXLEN ~ count] * field value [field value ...]");
        System.out.println("XLEN key");
        System.out.println("XRANGE key start end [COUNT count]");
        System.out.println("XREVRANGE key end start [COUNT count]");
        System.out.println("XREAD [COUNT count] [BLOCK ms] STREAMS key [key ...] id [id ...]");
        System.out.println("XGROUP CREATE key groupname id-or-$ [MKSTREAM]");
        System.out.println("XREADGROUP GROUP groupname consumername [COUNT count] [BLOCK ms] STREAMS key [key ...] [id id ...]");
        System.out.println("XACK key groupname id [id ...]");
        System.out.println("XPENDING key groupname [START end] [COUNT count]");
        System.out.println("XCLAIM key groupname min-idle-time id [id ...] [IDLE ms] [TIME ms-unix-time] [RETRYCOUNT count] [FORCE]");
        
        jedisPool.close();
    }
    
    /**
     * 初始化Stream和消费组
     */
    private static void initStream(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            // 删除旧数据
            jedis.del(STREAM_KEY);
            
            // 创建消费组
            // $ 表示只读取新消息，MKSTREAM表示key不存在时自动创建
            try {
                jedis.xgroupCreate(STREAM_KEY, GROUP_NAME, new StreamEntryID("0-0"), true);
                System.out.println("1. 创建消费组: " + GROUP_NAME);
            } catch (Exception e) {
                System.out.println("1. 消费组已存在，继续使用");
            }
        }
    }
    
    /**
     * 生产消息演示
     * 
     * 【XADD】
     * - key: stream名
     * - MAXLEN ~ count: 限制消息数量（~表示约等于，避免阻塞）
     * - *: 自动生成消息ID（格式：timestamp-sequence）
     * - field value: 消息内容（键值对）
     */
    private static void producerDemo(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            System.out.println("1. 生产订单消息:");
            
            // 模拟：创建3个订单
            String[] orderIds = {"A001", "A002", "A003"};
            String[] products = {"iPhone", "MacBook", "AirPods"};
            int[] amounts = {1, 1, 2};
            
            for (int i = 0; i < orderIds.length; i++) {
                Map<String, String> order = new HashMap<>();
                order.put("orderId", orderIds[i]);
                order.put("product", products[i]);
                order.put("amount", String.valueOf(amounts[i]));
                order.put("status", "PENDING");
                order.put("createTime", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
                
                StreamEntryID messageId = jedis.xadd(STREAM_KEY, StreamEntryID.NEW_ENTRY, order);
                System.out.println("   订单" + orderIds[i] + ": msgId=" + messageId.toString());
            }
            
            // 查看Stream长度
            Long length = jedis.xlen(STREAM_KEY);
            System.out.println("\n2. Stream当前消息数: " + length);
            
            // 读取所有消息（调试用，生产用XREAD/XREADGROUP）
            System.out.println("\n3. 查看所有消息:");
            List<StreamEntry> messages =
                jedis.xrange(STREAM_KEY, new StreamEntryID("0-0"), new StreamEntryID("+"), 10);
            for (StreamEntry entry : messages) {
                System.out.println("   [" + entry.getID() + "] " + entry.getFields());
            }
        }
    }
    
    /**
     * 消费消息演示
     * 
     * 【XREADGROUP vs XREAD】
     * XREAD: 读取消息，不归属任何消费者
     * XREADGROUP: 消费组模式，消息分发给消费者，不重复消费
     * 
     * 【参数说明】
     * - GROUP groupname consumername: 指定消费组和消费者
     * - COUNT count: 每次最多读取多少条
     * - BLOCK ms: 没有消息时阻塞等待（0表示一直等）
     * - STREAMS key: 要读取的stream
     * - ">" : 只读未过消息（已过消息是已发送给其他消费者的）
     * - ID: 从哪条消息开始读（">"表示从第一条未消息开始）
     * 
     * 【XACK】
     * 消息处理完成后ACK，标记已处理
     * 未ACK的消息在XPENDING中可见，可重新投递
     */
    private static void consumerDemo(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            System.out.println("1. 消费者开始读取消息:");
            
            // XREADGROUP: 阻塞读取新消息
            // 第一个参数：消费组名、消费者名
            // 第二个参数：每次最多1条
            // 第三个参数：阻塞等待2000ms
            // 第四个参数：stream key
            // 第五个参数：">"表示只读新的消息
            Map<String, StreamEntryID> streamOffsets = new HashMap<>();
            streamOffsets.put(STREAM_KEY, StreamEntryID.UNRECEIVED_ENTRY);
            List<Map.Entry<String, List<StreamEntry>>> result =
                jedis.xreadGroup(GROUP_NAME, CONSUMER_NAME, XReadGroupParams.xReadGroupParams().count(1).block(0),
                                streamOffsets);

            if (result != null && !result.isEmpty()) {
                for (Map.Entry<String, List<StreamEntry>> streamEntry : result) {
                    String streamName = streamEntry.getKey();
                    List<StreamEntry> messages = streamEntry.getValue();

                    for (StreamEntry msgEntry : messages) {
                        StreamEntryID messageId = msgEntry.getID();
                        Map<String, String> fields = msgEntry.getFields();

                        System.out.println("   收到消息: ID=" + messageId);
                        System.out.println("   内容: " + fields);

                        // 模拟处理订单
                        System.out.println("   处理中...");
                        Thread.sleep(500);

                        // 发送确认（ACK）
                        jedis.xack(STREAM_KEY, GROUP_NAME, messageId);
                        System.out.println("   已ACK: " + messageId);
                    }
                }
            } else {
                System.out.println("   暂无新消息");
            }

            // 查看待确认消息
            System.out.println("\n2. 查看待确认消息(PENDING):");
            List<StreamPendingEntry> pending = jedis.xpending(STREAM_KEY, GROUP_NAME,
                    XPendingParams.xPendingParams().start(new StreamEntryID("0-0"))
                            .end(new StreamEntryID("+")).count(10));
            if (pending.isEmpty()) {
                System.out.println("   无待确认消息");
            } else {
                for (StreamPendingEntry p : pending) {
                    System.out.println("   消息ID: " + p.getID() + ", 交付次数: " + p.getDeliveredTimes());
                }
            }

            // 演示：读取已存在的消息（测试XREVRANGE）
            System.out.println("\n3. 演示：使用XREVRANGE查看所有消息:");
            List<StreamEntry> all =
                jedis.xrange(STREAM_KEY, new StreamEntryID("0-0"), new StreamEntryID("+"), 10);
            System.out.println("   Stream总消息数: " + all.size());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
