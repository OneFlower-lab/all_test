package cn.itcast.backproject.module.redis;

/**
 * Redis模块测试类 - 菜单导航
 *
 * 本目录下所有测试文件功能一览：
 *
 * ========== 基础数据类型操作 ==========
 * 1. RedisStringOperationTest  - String类型操作：分布式Session、接口计数、库存扣减、防重Token、短信验证码
 * 2. RedisHashOperationTest    - Hash类型操作：购物车、用户信息缓存、应用配置缓存
 * 3. RedisListOperationTest    - List类型操作：最新消息列表、异步消息队列、抢购排队队列
 * 4. RedisSetOperationTest     - Set/ZSet操作：商品标签、关注列表、黑名单、共同关注、排行榜、热词统计
 * 5. RedisBitmapTest           - Bitmap/HyperLogLog：用户签到、DAU/UV统计、广告曝光去重
 * 6. RedisGeoTest              - GEO地理位置：附近门店查询、配送距离计算、骑手位置追踪
 *
 * ========== 高级特性与性能优化 ==========
 * 7. RedisPipelineTest         - Pipeline批量操作与事务：批量查询写入、账户转账、乐观锁
 * 8. RedisScanAndOpsTest       - SCAN渐进式遍历与运维：遍历key、大Key排查、健康检查、慢查询
 * 9. RedisStreamsTest          - Streams消息队列：生产消费、消费组管理、ACK确认、订单异步处理
 *
 * ========== 企业实战场景 ==========
 * 10. RedisDistributedLockTest  - 分布式锁：SET NX EX / Redisson，多线程扣减库存
 * 11. RedisCachePenetrationTest - 缓存穿透防护：空值缓存+短过期，避免击穿数据库
 * 12. RedisDelayQueueTest       - 延迟队列：ZSet实现定时任务，轮询到期任务执行
 * 13. RedisEcommerceScenarioTest- 综合电商场景：整合String/Hash/List/Set/ZSet/Bitmap/HLL/Geo完整流程
 * 14. RedisSerializationCompareTest - 序列化对比：JDK vs Jackson2Json 大小与性能对比
 *
 * ========== Spring Boot 配置 ==========
 * 15. RedisAutoConfiguration    - RedisTemplate序列化配置：Jackson2Json + StringRedisTemplate
 */
public class RedisTest {

    public static void main(String[] args) {
        System.out.println("=== Redis模块测试菜单 ===\n");

        System.out.println("========== 基础数据类型操作 ==========");
        System.out.println("1.  RedisStringOperationTest   - String类型操作（Session/计数/库存/Token/验证码）");
        System.out.println("2.  RedisHashOperationTest     - Hash类型操作（购物车/用户信息/配置缓存）");
        System.out.println("3.  RedisListOperationTest     - List类型操作（消息列表/队列/排队）");
        System.out.println("4.  RedisSetOperationTest      - Set/ZSet操作（标签/关注/黑名单/排行榜）");
        System.out.println("5.  RedisBitmapTest            - Bitmap/HyperLogLog（签到/DAU/UV统计）");
        System.out.println("6.  RedisGeoTest               - GEO地理位置（附近门店/距离/骑手追踪）");

        System.out.println("\n========== 高级特性与性能优化 ==========");
        System.out.println("7.  RedisPipelineTest          - Pipeline批量操作与事务");
        System.out.println("8.  RedisScanAndOpsTest        - SCAN遍历与运维命令");
        System.out.println("9.  RedisStreamsTest           - Streams消息队列");

        System.out.println("\n========== 企业实战场景 ==========");
        System.out.println("10. RedisDistributedLockTest   - 分布式锁");
        System.out.println("11. RedisCachePenetrationTest  - 缓存穿透防护");
        System.out.println("12. RedisDelayQueueTest        - 延迟队列");
        System.out.println("13. RedisEcommerceScenarioTest - 综合电商场景");
        System.out.println("14. RedisSerializationCompareTest - 序列化对比");

        System.out.println("\n========== Spring Boot 配置 ==========");
        System.out.println("15. RedisAutoConfiguration     - RedisTemplate序列化配置");

        System.out.println("\n注意: 需要配置Redis服务器地址（通过环境变量 REDIS_HOST / REDIS_PORT）");
    }
}
