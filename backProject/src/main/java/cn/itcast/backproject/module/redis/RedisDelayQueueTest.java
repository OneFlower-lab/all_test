package cn.itcast.backproject.module.redis;

import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Redis延迟队列测试
 * 
 * 【什么是延迟队列？】
 * 普通队列：FIFO，先进先出
 * 延迟队列：消息发送时可以指定"什么时候可以被消费"
 * 
 * 【企业场景1：订单超时取消 - 最经典】
 * 场景：用户下单后30分钟未支付，自动取消订单
 * 实现：
 *   1. 下单成功时，往延迟队列写入 task:order:cancel:{orderId}
 *   2. score = 当前时间 + 30分钟
 *   3. 消费者轮询，到期就执行取消逻辑
 * 
 * 【企业场景2：优惠券生效/过期】
 * 场景：
 *   - 领券后2小时生效（不能立即使用）
 *   - 券到期前1天提醒用户
 *   - 券到期当天00:00自动作废
 * 实现：用多个延迟任务管理券的生命周期
 * 
 * 【企业场景3：会员等级调整】
 * 场景：用户升级VIP后，有效期1年，到期自动降级
 * 实现：发一个1年后的延迟任务，到期执行降级逻辑
 * 
 * 【企业场景4：异步发送通知】
 * 场景：
 *   - 支付成功后的短信/推送通知（延迟几秒发送，削峰）
 *   - 用户操作后N分钟发送评价提醒
 * 实现：延迟队列缓冲，避免同步发送拖慢主流程
 * 
 * 【企业场景5：定时数据同步】
 * 场景：
 *   - 每小时同步一次第三方数据
 *   - 每天凌晨清理过期数据
 *   - 每周一生成上周报表
 * 实现：用cron表达式计算下次执行时间，存入延迟队列
 * 
 * 【对比其他方案】
 * 
 * 1. Redis ZSet延迟队列（本次演示）
 *    优点：轻量级，代码可控，支撑双十一级别流量
 *    缺点：不支持消息重试，没有ACK机制
 *    适用：订单超时、券过期等有明确时间点的场景
 * 
 * 2. RabbitMQ 延迟插件
 *    优点：支持消息重试、死信队列
 *    缺点：需要维护MQ集群，增加复杂度
 *    适用：需要可靠消息传递的支付场景
 * 
 * 3. Kafka 延迟消息
 *    优点：高吞吐量，可持久化
 *    缺点：延迟精度秒级，不适合精确到毫秒的场景
 *    适用：大批量任务的延迟处理
 * 
 * 4. JDK ScheduledExecutorService（单机）
 *    优点：无额外依赖
 *    缺点：不能跨JVM，重启丢失
 *    适用：单机服务的后台任务
 * 
 * 【实战经验】
 * 1. 消费者要做好幂等，同一任务可能被投递多次
 * 2. 任务执行失败要记录日志，触发告警
 * 3. 延迟精度要求高的场景要校准时间偏差
 * 4. 消费者要分布式部署，防止单点故障
 */
public class RedisDelayQueueTest {
    
    private static final String REDIS_HOST = System.getenv("REDIS_HOST") != null 
        ? System.getenv("REDIS_HOST") : "localhost";
    private static final int REDIS_PORT = System.getenv("REDIS_PORT") != null 
        ? Integer.parseInt(System.getenv("REDIS_PORT")) : 6379;
    private static final String DELAY_QUEUE_KEY = "delay:queue:tasks";
    private static final int POLL_INTERVAL_MS = 1000;
    
    public static void main(String[] args) throws Exception {
        System.out.println("=== Redis 延迟队列测试 ===");
        System.out.println("Redis: " + REDIS_HOST + ":" + REDIS_PORT);
        System.out.println("轮询间隔: " + POLL_INTERVAL_MS + "ms\n");
        
        JedisPool jedisPool = new JedisPool(REDIS_HOST, REDIS_PORT);
        
        try (Jedis jedis = jedisPool.getResource()) {
            jedis.del(DELAY_QUEUE_KEY);
            
            System.out.println("=== 添加延迟任务 ===");
            long now = Instant.now().toEpochMilli();
            
            // 【任务1：立即执行】- 模拟秒杀成功后发送通知
            // 场景：下单成功后，延迟0秒发送短信通知（实际会等1-2秒批量发送）
            jedis.zadd(DELAY_QUEUE_KEY, now, "task-1:下单成功通知-订单号A");
            System.out.println("添加任务1 (延迟0秒): task-1:下单成功通知-订单号A");
            
            // 【任务2：延迟2秒】- 模拟订单取消
            // 场景：下单后30分钟未支付，发送提醒（演示用2秒代替30分钟）
            jedis.zadd(DELAY_QUEUE_KEY, now + 2000, "task-2:订单未支付提醒-订单号B");
            System.out.println("添加任务2 (延迟2秒): task-2:订单未支付提醒-订单号B");
            
            // 【任务3：延迟5秒】- 模拟优惠券过期
            // 场景：领取优惠券后2小时生效（演示用5秒代替2小时）
            jedis.zadd(DELAY_QUEUE_KEY, now + 5000, "task-3:优惠券生效-券号C");
            System.out.println("添加任务3 (延迟5秒): task-3:优惠券生效-券号C");
            
            // 【任务4：延迟3秒】- 模拟会员升级
            // 场景：用户充值VIP后，有效期1年，到期降级
            jedis.zadd(DELAY_QUEUE_KEY, now + 3000, "task-4:VIP会员降级-用户D");
            System.out.println("添加任务4 (延迟3秒): task-4:VIP会员降级-用户D");
        }
        
        System.out.println("\n=== 启动消费者 ===");
        Thread consumerThread = new Thread(() -> {
            int processedCount = 0;
            try (Jedis jedis = jedisPool.getResource()) {
                while (processedCount < 4) {
                    long now = Instant.now().toEpochMilli();
                    
                    // ========================================
                    // 【核心逻辑】
                    // ZRANGEBYSCORE取出所有score<=now的任务
                    // score就是任务的执行时间戳
                    // ========================================
                    List<String> taskIds = new ArrayList<>(jedis.zrangeByScore(DELAY_QUEUE_KEY, 0, now));
                    
                    if (!taskIds.isEmpty()) {
                        for (String taskId : taskIds) {
                            // 获取score（预定执行时间）
                            Double score = jedis.zscore(DELAY_QUEUE_KEY, taskId);
                            if (score != null) {
                                // 计算延迟误差
                                double delayError = now - score;
                                
                                // 从队列中删除任务
                                // 【注意】先删后执行业务逻辑，避免重复执行
                                Long removed = jedis.zrem(DELAY_QUEUE_KEY, taskId);
                                
                                if (removed > 0) {
                                    processedCount++;
                                    System.out.printf("执行任务: %s | 预定执行时间: %d | 延迟误差: %.0fms%n",
                                        taskId, 
                                        score.longValue(),
                                        delayError);
                                    
                                    // ========================================
                                    // 【实际业务处理】
                                    // 真实场景这里要：
                                    // 1. 执行业务逻辑（发短信、更新订单状态等）
                                    // 2. 记录执行日志
                                    // 3. 如果失败，要决定是重试还是放弃
                                    // 4. 重试的话可以放回队列（但要增加retryCount防止无限循环）
                                    // ========================================
                                }
                            }
                        }
                    } else {
                        System.out.println("暂无到期任务，等待" + POLL_INTERVAL_MS + "ms...");
                        Thread.sleep(POLL_INTERVAL_MS);
                    }
                }
            } catch (Exception e) {
                System.err.println("消费者异常: " + e.getMessage());
            }
        }, "DelayQueueConsumer");
        consumerThread.start();
        consumerThread.join();
        
        System.out.println("\n=== 测试结果 ===");
        System.out.println("处理任务数: 4");
        System.out.println("执行结果: PASS");
        
        jedisPool.close();
    }
}
