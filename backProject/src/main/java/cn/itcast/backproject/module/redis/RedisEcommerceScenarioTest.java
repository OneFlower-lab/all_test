package cn.itcast.backproject.module.redis;

import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.args.GeoUnit;
import redis.clients.jedis.params.GeoRadiusParam;
import redis.clients.jedis.params.SetParams;
import redis.clients.jedis.resps.GeoRadiusResponse;
import redis.clients.jedis.resps.ScanResult;
import redis.clients.jedis.resps.Tuple;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 综合电商场景测试
 * 
 * 模拟一个完整的电商系统Redis使用场景
 * 
 * ========================================
 * 【涉及的Redis数据类型】
 * - String: 分布式Session、商品信息、验证码
 * - Hash: 购物车、商品详情、用户信息
 * - List: 消息队列、最新商品列表
 * - Set: 商品标签、用户标签
 * - ZSet: 销量排行、搜索热词
 * - Bitmap: 用户签到
 * - HyperLogLog: DAU统计
 * - Geo: 门店位置、附近门店
 * 
 * 【场景】
 * 1. 用户登录 -> Session
 * 2. 浏览商品 -> 商品缓存
 * 3. 加入购物车 -> Hash
 * 4. 下单秒杀 -> 分布式锁 + 库存
 * 5. 订单超时 -> 延迟队列
 * 6. 发货通知 -> 消息队列
 * 7. 签到 -> Bitmap
 * 8. 附近门店 -> Geo
 * 9. 销量排行 -> ZSet
 * 10. DAU统计 -> HyperLogLog
 */
public class RedisEcommerceScenarioTest {
    
    private static final String REDIS_HOST = System.getenv("REDIS_HOST") != null 
        ? System.getenv("REDIS_HOST") : "localhost";
    private static final int REDIS_PORT = System.getenv("REDIS_PORT") != null 
        ? Integer.parseInt(System.getenv("REDIS_PORT")) : 6379;
    
    public static void main(String[] args) throws Exception {
        System.out.println("=== Redis 综合电商场景测试 ===\n");
        System.out.println("Redis: " + REDIS_HOST + ":" + REDIS_PORT);
        
        JedisPool jedisPool = new JedisPool(REDIS_HOST, REDIS_PORT);
        
        // 清理旧数据
        cleanUp(jedisPool);
        
        // 场景1：用户登录
        System.out.println("\n========================================");
        System.out.println("【场景1】用户登录 -> 分布式Session");
        System.out.println("========================================");
        String token = userLogin(jedisPool, "13800138000", "password123");
        
        // 场景2：浏览商品
        System.out.println("\n========================================");
        System.out.println("【场景2】浏览商品 -> 商品详情缓存");
        System.out.println("========================================");
        viewProduct(jedisPool, "SKU001");
        
        // 场景3：加入购物车
        System.out.println("\n========================================");
        System.out.println("【场景3】加入购物车 -> Hash");
        System.out.println("========================================");
        addToCart(jedisPool, token, "SKU001", 2);
        addToCart(jedisPool, token, "SKU002", 1);
        viewCart(jedisPool, token);
        
        // 场景4：商品签到
        System.out.println("\n========================================");
        System.out.println("【场景4】用户签到 -> Bitmap");
        System.out.println("========================================");
        userSignIn(jedisPool, token);
        
        // 场景5：附近门店
        System.out.println("\n========================================");
        System.out.println("【场景5】查找附近门店 -> Geo");
        System.out.println("========================================");
        findNearbyStores(jedisPool);
        
        // 场景6：秒杀下单（分布式锁）
        System.out.println("\n========================================");
        System.out.println("【场景6】秒杀下单 -> 分布式锁 + 库存");
        System.out.println("========================================");
        seckillOrder(jedisPool, token, "SKU-SECKILL-001", 50);
        
        // 场景7：订单超时取消（延迟队列）
        System.out.println("\n========================================");
        System.out.println("【场景7】订单超时 -> 延迟队列");
        System.out.println("========================================");
        createOrderWithDelayCancel(jedisPool, token);
        
        // 场景8：发货通知（消息队列）
        System.out.println("\n========================================");
        System.out.println("【场景8】发货通知 -> 消息队列");
        System.out.println("========================================");
        sendDeliveryNotification(jedisPool);
        
        // 场景9：销量更新
        System.out.println("\n========================================");
        System.out.println("【场景9】销量更新 -> ZSet排行");
        System.out.println("========================================");
        updateSalesRanking(jedisPool);
        
        // 场景10：DAU统计
        System.out.println("\n========================================");
        System.out.println("【场景10】DAU统计 -> HyperLogLog");
        System.out.println("========================================");
        recordDAU(jedisPool);
        
        // 场景11：验证码
        System.out.println("\n========================================");
        System.out.println("【场景11】验证码 -> String");
        System.out.println("========================================");
        verifySmsCode(jedisPool);
        
        // 最终统计
        System.out.println("\n========================================");
        System.out.println("【最终统计】");
        System.out.println("========================================");
        finalStats(jedisPool);
        
        jedisPool.close();
    }
    
    /**
     * 清理旧数据
     */
    private static void cleanUp(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            System.out.println("清理旧数据...");
            // 使用SCAN清理（生产环境不要用FLUSHDB）
            String cursor = "0";
            List<String> keysToDel = new ArrayList<>();
            do {
                ScanResult<String> result = jedis.scan(cursor, 
                    new redis.clients.jedis.params.ScanParams().count(100));
                cursor = result.getCursor();
                keysToDel.addAll(result.getResult());
            } while (!cursor.equals("0"));
            
            if (!keysToDel.isEmpty()) {
                String[] keys = keysToDel.toArray(new String[0]);
                jedis.del(keys);
            }
            System.out.println("清理完成，已删除" + keysToDel.size() + "个key\n");
        }
    }
    
    /**
     * 场景1：用户登录 -> 分布式Session
     */
    private static String userLogin(JedisPool jedisPool, String phone, String password) {
        try (Jedis jedis = jedisPool.getResource()) {
            System.out.println("1. 用户手机号登录: " + phone);
            
            // 生成Token
            String token = "token-" + UUID.randomUUID().toString();
            String sessionKey = "session:" + token;
            
            // 存储Session
            Map<String, String> userInfo = new HashMap<>();
            userInfo.put("userId", "1001");
            userInfo.put("phone", phone);
            userInfo.put("nickname", "用户" + phone.substring(phone.length() - 4));
            userInfo.put("level", "VIP");
            
            jedis.hmset(sessionKey, userInfo);
            jedis.expire(sessionKey, 7200);
            
            System.out.println("2. 登录成功，Token: " + token);
            System.out.println("3. Session已缓存 (TTL=7200秒)");
            
            // 验证：后续请求带上Token
            Map<String, String> cached = jedis.hgetAll(sessionKey);
            System.out.println("4. 验证Session: " + cached.get("nickname") + " (" + cached.get("level") + ")");
            
            return token;
        }
    }
    
    /**
     * 场景2：浏览商品 -> 商品详情缓存
     */
    private static void viewProduct(JedisPool jedisPool, String sku) {
        try (Jedis jedis = jedisPool.getResource()) {
            System.out.println("1. 浏览商品: " + sku);
            
            String productKey = "product:" + sku;
            
            // 先查缓存
            Map<String, String> product = jedis.hgetAll(productKey);
            
            if (product.isEmpty()) {
                // 缓存未命中，模拟从DB加载
                System.out.println("2. 缓存未命中，从DB加载...");
                product.put("sku", sku);
                product.put("name", "iPhone 15 Pro");
                product.put("price", "7999");
                product.put("stock", "100");
                product.put("sales", "5000");
                
                jedis.hmset(productKey, product);
                jedis.expire(productKey, 3600);
                System.out.println("3. 已写入缓存 (TTL=3600秒)");
            } else {
                System.out.println("2. 缓存命中!");
            }
            
            System.out.println("4. 商品信息: " + product.get("name") + 
                             " | 价格: ¥" + product.get("price") +
                             " | 库存: " + product.get("stock"));
        }
    }
    
    /**
     * 场景3：购物车 -> Hash
     */
    private static void addToCart(JedisPool jedisPool, String token, String sku, int quantity) {
        try (Jedis jedis = jedisPool.getResource()) {
            System.out.println("1. 加入购物车: " + sku + " x " + quantity);
            
            String cartKey = "cart:" + token.substring(token.length() - 8);
            
            // 使用Hash存储购物车，field是sku，value是数量
            Long currentQty = jedis.hincrBy(cartKey, sku, quantity);
            
            System.out.println("2. 当前数量: " + currentQty);
        }
    }
    
    private static void viewCart(JedisPool jedisPool, String token) {
        try (Jedis jedis = jedisPool.getResource()) {
            String cartKey = "cart:" + token.substring(token.length() - 8);
            
            System.out.println("3. 查看购物车:");
            Map<String, String> cart = jedis.hgetAll(cartKey);
            
            if (cart.isEmpty()) {
                System.out.println("   购物车为空");
            } else {
                for (Map.Entry<String, String> entry : cart.entrySet()) {
                    System.out.println("   " + entry.getKey() + " x " + entry.getValue());
                }
                System.out.println("   共" + cart.size() + "种商品，" + 
                                 cart.values().stream().mapToInt(Integer::parseInt).sum() + "件");
            }
        }
    }
    
    /**
     * 场景4：用户签到 -> Bitmap
     */
    private static void userSignIn(JedisPool jedisPool, String token) {
        try (Jedis jedis = jedisPool.getResource()) {
            String userId = "1001";
            String yearMonth = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
            String signKey = "sign:" + userId + ":" + yearMonth;
            
            System.out.println("1. 用户签到: " + userId);
            
            int dayOfMonth = LocalDateTime.now().getDayOfMonth() - 1; // offset从0开始
            
            // SETBIT
            jedis.setbit(signKey, dayOfMonth, true);

            // 检查今天是否已签到
            System.out.println("2. 今日签到: " + (jedis.getbit(signKey, dayOfMonth) ? "是" : "否"));

            // 统计本月签到天数
            long signDays = jedis.bitcount(signKey);
            System.out.println("3. 本月签到: " + signDays + "天");

            // 连续签到计算
            int consecutive = 0;
            for (int i = dayOfMonth; i >= 0; i--) {
                if (jedis.getbit(signKey, i)) {
                    consecutive++;
                } else {
                    break;
                }
            }
            System.out.println("4. 连续签到: " + consecutive + "天");
        }
    }
    
    /**
     * 场景5：附近门店 -> Geo
     */
    private static void findNearbyStores(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            String geoKey = "stores:beijing";
            jedis.del(geoKey);
            
            System.out.println("1. 添加门店位置:");
            // 添加门店
            jedis.geoadd(geoKey, 116.397128, 39.916527, "store:001:国贸店");
            jedis.geoadd(geoKey, 116.456802, 39.909423, "store:002:三里屯店");
            jedis.geoadd(geoKey, 116.470024, 40.007447, "store:003:望京店");
            jedis.geoadd(geoKey, 116.317717, 39.988438, "store:004:中关村店");
            
            // 用户位置
            double userLng = 116.450000;
            double userLat = 39.910000;
            System.out.println("2. 用户位置: " + userLng + ", " + userLat);
            
            // 附近3公里门店
            System.out.println("3. 附近3公里门店:");
            List<GeoRadiusResponse> nearby = jedis.georadius(
                geoKey, userLng, userLat, 3, GeoUnit.KM,
                GeoRadiusParam.geoRadiusParam().withDist().sortAscending());
            
            for (GeoRadiusResponse r : nearby) {
                System.out.println("   " + r.getMemberByString() + " - " + 
                                  String.format("%.1f", r.getDistance()) + "km");
            }
        }
    }
    
    /**
     * 场景6：秒杀 -> 分布式锁 + 库存
     */
    private static void seckillOrder(JedisPool jedisPool, String token, String sku, int initStock) throws InterruptedException {
        try (Jedis jedis = jedisPool.getResource()) {
            System.out.println("1. 秒杀商品: " + sku + ", 初始库存: " + initStock);
            
            String stockKey = "stock:" + sku;
            jedis.set(stockKey, String.valueOf(initStock));
            
            // Lua脚本：原子扣库存
            String luaScript = 
                "local stock = tonumber(redis.call('GET', KEYS[1])) " +
                "if stock and stock > 0 then " +
                "    return redis.call('DECR', KEYS[1]) " +
                "else return -1 end";
            
            // 模拟100个并发请求抢10件
            int success = 0;
            int fail = 0;
            AtomicInteger atomicSuccess = new AtomicInteger(0);
            AtomicInteger atomicFail = new AtomicInteger(0);
            CountDownLatch latch = new CountDownLatch(100);
            
            for (int i = 0; i < 100; i++) {
                final int requestId = i;
                new Thread(() -> {
                    try (Jedis jedisInner = jedisPool.getResource()) {
                        String lockKey = "lock:" + sku;
                        String lockValue = "request-" + requestId;
                        
                        // 获取分布式锁
                        String result = jedisInner.set(lockKey, lockValue, 
                            new SetParams().nx().ex(10));
                        
                        if ("OK".equals(result)) {
                            try {
                                Long remaining = (Long) jedisInner.eval(luaScript,
                                    Collections.singletonList(stockKey), Collections.emptyList());
                                
                                if (remaining != null && remaining > 0) {
                                    atomicSuccess.incrementAndGet();
                                } else {
                                    atomicFail.incrementAndGet();
                                }
                            } finally {
                                // 释放锁
                                jedisInner.eval(
                                    "if redis.call('get', KEYS[1]) == ARGV[1] then " +
                                    "return redis.call('del', KEYS[1]) else return 0 end",
                                    Collections.singletonList(lockKey),
                                    Collections.singletonList(lockValue));
                            }
                        } else {
                            atomicFail.incrementAndGet();
                        }
                    } finally {
                        latch.countDown();
                    }
                }).start();
            }
            
            latch.await();
            
            System.out.println("2. 秒杀结果: 成功=" + atomicSuccess.get() + 
                             ", 失败=" + atomicFail.get() + ", 剩余库存=" + jedis.get(stockKey));
        }
    }
    
    /**
     * 场景7：订单超时 -> 延迟队列(ZSet)
     */
    private static void createOrderWithDelayCancel(JedisPool jedisPool, String token) {
        try (Jedis jedis = jedisPool.getResource()) {
            String orderId = "ORD-" + System.currentTimeMillis();
            String delayQueueKey = "order:delay:cancel";
            
            System.out.println("1. 创建订单: " + orderId);
            
            // 模拟：订单15分钟后超时（实际用30分钟）
            long cancelTime = System.currentTimeMillis() + 5000; // 5秒后用于测试
            
            // 添加到延迟队列
            jedis.zadd(delayQueueKey, cancelTime, orderId);
            System.out.println("2. 订单已加入延迟队列，5秒后检查是否支付");
            
            // 模拟：检查订单是否超时
            System.out.println("3. 等待5秒...");
            Thread.sleep(5000);
            
            // 取出已到期的订单
            long now = System.currentTimeMillis();
            List<String> expiredOrders = jedis.zrangeByScore(delayQueueKey, 0, now);
            
            for (String oid : expiredOrders) {
                // 检查订单是否已支付（这里简化处理）
                System.out.println("4. 订单" + oid + "已超时，执行取消...");
                jedis.zrem(delayQueueKey, oid);
            }
            
            if (expiredOrders.isEmpty()) {
                System.out.println("4. 暂无超时订单");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
    
    /**
     * 场景8：发货通知 -> 消息队列(List)
     */
    private static void sendDeliveryNotification(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            String queueKey = "queue:notify";
            
            System.out.println("1. 订单发货，发送通知消息:");
            
            Map<String, String> msg = new HashMap<>();
            msg.put("orderId", "ORD-001");
            msg.put("userId", "1001");
            msg.put("phone", "138****8000");
            msg.put("type", "SMS");
            msg.put("content", "您的订单已发货，预计明天送达");
            
            // JSON序列化后存入队列
            String msgJson = "{\"orderId\":\"" + msg.get("orderId") + "\"," +
                           "\"userId\":\"" + msg.get("userId") + "\"," +
                           "\"phone\":\"" + msg.get("phone") + "\"," +
                           "\"type\":\"" + msg.get("type") + "\"," +
                           "\"content\":\"" + msg.get("content") + "\"}";
            
            jedis.lpush(queueKey, msgJson);
            System.out.println("2. 消息已发送: " + msgJson);
            
            // 模拟消费者接收
            String received = jedis.rpop(queueKey);
            System.out.println("3. 通知服务收到: " + received);
        }
    }
    
    /**
     * 场景9：销量排行 -> ZSet
     */
    private static void updateSalesRanking(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            String salesKey = "product:sales:daily";
            jedis.del(salesKey);
            
            System.out.println("1. 更新今日销量:");
            
            // 模拟每小时有订单成交
            Map<String, Double> sales = new HashMap<>();
            sales.put("SKU001-iPhone", 156.0);
            sales.put("SKU002-MacBook", 89.0);
            sales.put("SKU003-AirPods", 234.0);
            sales.put("SKU004-iPad", 67.0);
            sales.put("SKU005-Watch", 178.0);
            
            jedis.zadd(salesKey, sales);
            
            // 获取销量前3
            System.out.println("2. 销量排行 TOP3:");
            List<Tuple> top3 = jedis.zrevrangeWithScores(salesKey, 0, 2);
            int rank = 1;
            for (Tuple t : top3) {
                System.out.println("   第" + rank++ + "名: " + t.getElement() + " - " +
                                  (int)(double)t.getScore() + "件");
            }

            // 模拟又卖出一件
            System.out.println("\n3. 模拟SKU001又成交1件:");
            jedis.zincrby(salesKey, 1, "SKU001-iPhone");

            List<Tuple> newTop3 = jedis.zrevrangeWithScores(salesKey, 0, 2);
            rank = 1;
            for (Tuple t : newTop3) {
                System.out.println("   第" + rank++ + "名: " + t.getElement() + " - " +
                                  (int)(double)t.getScore() + "件");
            }
        }
    }
    
    /**
     * 场景10：DAU统计 -> HyperLogLog
     */
    private static void recordDAU(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            String dauKey = "dau:" + date;
            
            System.out.println("1. 记录今日DAU: " + date);
            
            // 模拟10万次访问，但只有7万独立用户
            for (int i = 0; i < 100000; i++) {
                String userId = "user:" + (i % 70000);
                jedis.pfadd(dauKey, userId);
            }
            
            long uv = jedis.pfcount(dauKey);
            System.out.println("2. 实际UV: ~70000");
            System.out.println("3. HyperLogLog估算: " + uv);
            System.out.println("4. 误差率: " + String.format("%.2f%%", 
                                   Math.abs(uv - 70000) * 100.0 / 70000));
        }
    }
    
    /**
     * 场景11：验证码 -> String
     */
    private static void verifySmsCode(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            String phone = "13800138000";
            String codeKey = "code:sms:" + phone;
            
            System.out.println("1. 发送验证码到: " + phone);
            
            // 生成6位验证码
            String code = String.format("%06d", new Random().nextInt(1000000));
            jedis.setex(codeKey, 300, code); // 5分钟有效期
            System.out.println("2. 验证码: " + code);
            
            // 模拟用户输入
            String inputCode = code;
            String cachedCode = jedis.get(codeKey);
            
            if (code.equals(inputCode)) {
                System.out.println("3. 验证结果: 成功");
                jedis.del(codeKey);
            } else {
                System.out.println("3. 验证结果: 失败");
            }
        }
    }
    
    /**
     * 最终统计
     */
    private static void finalStats(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            System.out.println("1. Key数量: " + jedis.dbSize());
            
            System.out.println("\n2. 各类型Key统计:");
            Map<String, Integer> typeCount = new HashMap<>();
            String cursor = "0";
            do {
                ScanResult<String> result = jedis.scan(cursor, 
                    new redis.clients.jedis.params.ScanParams().count(1000));
                cursor = result.getCursor();
                
                for (String key : result.getResult()) {
                    String type = jedis.type(key);
                    typeCount.put(type, typeCount.getOrDefault(type, 0) + 1);
                }
            } while (!cursor.equals("0"));
            
            typeCount.forEach((type, count) -> System.out.println("   " + type + ": " + count));
            
            System.out.println("\n3. 内存使用:");
            String[] memLines = jedis.info("memory").split("\n");
            for (String line : memLines) {
                if (line.startsWith("used_memory_human:")) {
                    System.out.println("   " + line);
                }
            }
        }
    }
}
