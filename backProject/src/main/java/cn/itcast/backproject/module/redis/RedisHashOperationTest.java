package cn.itcast.backproject.module.redis;

import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;

import java.util.*;

/**
 * Redis Hash类型操作测试
 * 
 * 【Hash类型适用场景】
 * - 存储对象：user:{id} -> {name, age, email...}
 * - 购物车：cart:{userId} -> {productId:count, productId2:count2}
 * - 配置缓存：config:{app} -> {key1:value1, key2:value2}
 * - 缓存用户信息：避免JSON序列化/反序列化开销
 * 
 * ========================================
 * 【企业场景1：购物车】
 * 场景：用户添加商品到购物车，支持增删改查
 * 实现：
 *   - HSET cart:1001 product:SKU001 2  (用户1001的购物车添加2个SKU001)
 *   - HINCRBY cart:1001 product:SKU001 1  (数量+1)
 *   - HGET cart:1001 product:SKU001  (查询某商品数量)
 *   - HDEL cart:1001 product:SKU002  (删除某商品)
 *   - HGETALL cart:1001  (查看整个购物车)
 * 
 * 【企业场景2：用户信息缓存】
 * 场景：用户信息高频访问，降低数据库压力
 * 实现：
 *   - HMSET user:1001 name Tom email tom@xxx age 25
 *   - HGET user:1001 name
 *   - HINCRBY user:1001 loginCount 1  (登录次数+1)
 *   - HEXISTS user:1001 phone  (检查字段是否存在)
 * 
 * 【企业场景3：对象存储（替代String的JSON）】
 * 场景：存储对象，Hash比JSON更灵活，可单独修改字段
 * String方式: GET user:1001 -> {"name":"Tom","age":25} 修改age需要整个对象更新
 * Hash方式: HGET user:1001 age -> 25 直接获取单个字段
 * 
 * 【企业场景4：实时排行榜】
 * 场景：游戏积分排行榜、商品销量排行
 * 实现：HSET leaderboard:game1 user:1001 5000
 *       ZSET更适合排序场景，Hash存详情
 * 
 * 【企业场景5：广告投放条件】
 * 场景：用户画像，存储用户标签
 * 实现：HSET profile:1001 gender male age 30 city Beijing
 */
public class RedisHashOperationTest {
    
    private static final String REDIS_HOST = System.getenv("REDIS_HOST") != null 
        ? System.getenv("REDIS_HOST") : "localhost";
    private static final int REDIS_PORT = System.getenv("REDIS_PORT") != null 
        ? Integer.parseInt(System.getenv("REDIS_PORT")) : 6379;
    
    public static void main(String[] args) throws Exception {
        System.out.println("=== Redis Hash类型操作测试 ===\n");
        
        JedisPool jedisPool = new JedisPool(REDIS_HOST, REDIS_PORT);
        
        // ========== 场景1：购物车 ==========
        System.out.println("========== 场景1：购物车 ==========");
        shoppingCartDemo(jedisPool);
        
        // ========== 场景2：用户信息缓存 ==========
        System.out.println("\n========== 场景2：用户信息缓存 ==========");
        userCacheDemo(jedisPool);
        
        // ========== 场景3：配置缓存 ==========
        System.out.println("\n========== 场景3：应用配置缓存 ==========");
        configCacheDemo(jedisPool);
        
        // ========== Hash高频命令 ==========
        System.out.println("\n========== Hash高频命令 ==========");
        System.out.println("HSET key field value [field value ...]");
        System.out.println("HGET key field");
        System.out.println("HMSET key field value [field value ...] (已废弃，用HSET)");
        System.out.println("HMGET key field [field ...]");
        System.out.println("HGETALL key  (返回所有field-value)");
        System.out.println("HDEL key field [field ...]");
        System.out.println("HEXISTS key field");
        System.out.println("HINCRBY key field increment");
        System.out.println("HINCRBYFLOAT key field increment");
        System.out.println("HLEN key");
        System.out.println("HKEYS key / HVALS key");
        System.out.println("HSCAN key cursor [MATCH pattern] [COUNT count]");
        
        jedisPool.close();
    }
    
    /**
     * 场景1：购物车
     * 
     * 【电商购物流程】
     * 1. 浏览商品 -> 加入购物车 -> 确认订单 -> 支付
     * 2. 购物车要支持：添加、修改数量、删除、清空
     * 
     * 【Hash优势】
     * - 方便单独修改某商品数量
     * - 一个key存储整个购物车，易管理
     * - 可设置过期时间（未结算购物车30天过期）
     */
    private static void shoppingCartDemo(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            long userId = 1001L;
            String cartKey = "cart:" + userId;
            
            // 初始化：用户添加商品到购物车
            System.out.println("1. 用户添加商品到购物车:");
            jedis.hset(cartKey, "SKU001", "2"); // 2件商品1
            jedis.hset(cartKey, "SKU002", "1"); // 1件商品2
            jedis.hset(cartKey, "SKU003", "5"); // 5件商品3
            
            // 设置购物车过期时间（30天）
            jedis.expire(cartKey, 30 * 24 * 3600);
            System.out.println("   购物车已创建 (过期时间: 30天)");
            
            // 查询购物车内容
            System.out.println("\n2. 查看购物车:");
            Map<String, String> cart = jedis.hgetAll(cartKey);
            for (Map.Entry<String, String> entry : cart.entrySet()) {
                System.out.println("   " + entry.getKey() + " x " + entry.getValue());
            }
            
            // 修改商品数量 (+1)
            System.out.println("\n3. 商品SKU001数量+1:");
            jedis.hincrBy(cartKey, "SKU001", 1);
            System.out.println("   SKU001: " + jedis.hget(cartKey, "SKU001"));
            
            // 删除商品
            System.out.println("\n4. 删除商品SKU002:");
            jedis.hdel(cartKey, "SKU002");
            System.out.println("   删除后购物车: " + jedis.hgetAll(cartKey));
            
            // 统计购物车商品种类数和总数量
            System.out.println("\n5. 购物车统计:");
            System.out.println("   商品种类数: " + jedis.hlen(cartKey));
            long totalCount = 0;
            for (String count : jedis.hvals(cartKey)) {
                totalCount += Long.parseLong(count);
            }
            System.out.println("   商品总件数: " + totalCount);
            
            // 结算后清空购物车
            System.out.println("\n6. 结算后清空购物车:");
            jedis.del(cartKey);
            System.out.println("   购物车已清空: " + jedis.hgetAll(cartKey));
        }
    }
    
    /**
     * 场景2：用户信息缓存
     * 
     * 【缓存策略】
     * 1. 用户登录 -> 查询数据库 -> 写入Redis Hash
     * 2. 后续请求 -> 先查Redis，命中则返回
     * 3. 用户信息变更 -> 删除Redis，下次请求重新加载
     * 
     * 【Hash vs String(JSON)对比】
     * Hash: HGET user:1001 name -> "Tom"  (单字段读取O(1))
     * String: GET user:1001 -> "{...}", 需解析JSON  (全量读取+解析)
     * 
     * 【选择建议】
     * - 对象小(<1KB)、字段固定 -> String(JSON)更简单
     * - 对象大、字段多、需单独访问 -> Hash更高效
     */
    private static void userCacheDemo(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            long userId = 1001L;
            String userKey = "user:" + userId;
            
            // 模拟：首次访问，从DB加载用户信息到缓存
            System.out.println("1. 首次访问用户信息 (模拟从DB加载):");
            jedis.hset(userKey, "name", "Tom");
            jedis.hset(userKey, "email", "tom@example.com");
            jedis.hset(userKey, "age", "28");
            jedis.hset(userKey, "city", "Beijing");
            jedis.hset(userKey, "loginCount", "0");
            jedis.expire(userKey, 3600); // 缓存1小时
            System.out.println("   已缓存用户信息 (TTL=3600秒)");
            
            // 查询单个字段
            System.out.println("\n2. 查询用户姓名:");
            String name = jedis.hget(userKey, "name");
            System.out.println("   name: " + name);
            
            // 批量查询
            System.out.println("\n3. 批量查询用户信息:");
            List<String> fields = jedis.hmget(userKey, "name", "email", "age");
            System.out.println("   " + fields);
            
            // 检查字段是否存在
            System.out.println("\n4. 检查字段是否存在:");
            System.out.println("   存在phone: " + jedis.hexists(userKey, "phone"));
            System.out.println("   存在email: " + jedis.hexists(userKey, "email"));
            
            // 字段原子递增（登录计数）
            System.out.println("\n5. 用户登录，loginCount+1:");
            long newCount = jedis.hincrBy(userKey, "loginCount", 1);
            System.out.println("   loginCount: " + newCount);
            
            // 获取所有字段
            System.out.println("\n6. 获取完整用户信息:");
            Map<String, String> userInfo = jedis.hgetAll(userKey);
            for (Map.Entry<String, String> e : userInfo.entrySet()) {
                System.out.println("   " + e.getKey() + ": " + e.getValue());
            }
            
            // 删除某个字段（用户修改手机号）
            System.out.println("\n7. 删除/修改字段:");
            jedis.hset(userKey, "phone", "13800138000"); // 没有就新增
            System.out.println("   新增phone: " + jedis.hget(userKey, "phone"));
        }
    }
    
    /**
     * 场景3：应用配置缓存
     * 
     * 【应用场景】
     * - 系统功能开关：A/B测试
     * - 业务规则配置：优惠券使用条件
     * - 第三方接口配置：支付渠道参数
     * 
     * 【优势】
     * - 修改配置无需重启应用
     * - 集中管理，易维护
     * - 可设置过期时间，配置变更时让应用自动刷新
     */
    private static void configCacheDemo(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            String appName = "payment-service";
            String configKey = "config:" + appName;
            
            // 模拟：从配置中心加载配置到Redis
            System.out.println("1. 加载应用配置到Redis:");
            Map<String, String> configs = new HashMap<>();
            configs.put("enableAlipay", "true");
            configs.put("enableWechatPay", "true");
            configs.put("minWithdrawAmount", "10");
            configs.put("maxWithdrawAmount", "50000");
            configs.put("withdrawFeeRate", "0.01");
            configs.put("dailyWithdrawLimit", "200000");
            jedis.hmset(configKey, configs);
            jedis.expire(configKey, 300); // 5分钟后过期，人工确认配置正确后可删除
            
            System.out.println("   配置项数量: " + jedis.hlen(configKey));
            
            // 读取配置
            System.out.println("\n2. 读取配置:");
            System.out.println("   支付宝开关: " + jedis.hget(configKey, "enableAlipay"));
            System.out.println("   最低提现金额: " + jedis.hget(configKey, "minWithdrawAmount"));
            
            // 动态修改配置（如运营突然要关闭微信支付）
            System.out.println("\n3. 紧急关闭微信支付:");
            jedis.hset(configKey, "enableWechatPay", "false");
            System.out.println("   微信支付已关闭: " + jedis.hget(configKey, "enableWechatPay"));
            
            // 批量获取所有配置
            System.out.println("\n4. 获取所有配置:");
            Map<String, String> allConfig = jedis.hgetAll(configKey);
            allConfig.forEach((k, v) -> System.out.println("   " + k + " = " + v));
        }
    }
}
