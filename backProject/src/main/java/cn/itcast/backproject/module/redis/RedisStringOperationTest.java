package cn.itcast.backproject.module.redis;

import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;

import java.util.*;

/**
 * Redis String类型操作测试
 * 
 * 【String类型适用场景】
 * - 缓存简单数据：Token、Session、配置
 * - 计数器：访问次数、点赞数、库存
 * - 分布式ID生成
 * - 限流（滑动窗口、固定窗口）
 * 
 * ========================================
 * 【企业场景1：分布式Session】
 * 场景：微服务架构，用户登录后要在多台服务器共享Session
 * 实现：
 *   - 用户登录成功后，生成Token = UUID
 *   - Redis存: SET token:UUID userInfo (JSON) EX 7200
 *   - 其他服务通过Token查询用户信息
 * 
 * 【企业场景2：接口访问计数】
 * 场景：统计接口被调用次数，用于监控和限流
 * 实现：
 *   - INCR api:count:/user/login
 *   - 每天凌晨重置: SET api:count:/user/login 0
 * 
 * 【企业场景3：商品库存缓存】
 * 场景：秒杀活动，库存要精确控制
 * 实现：
 *   - DECR stock:product:1001
 *   - if stock < 0 则返回"库存不足"
 *   - Lua脚本保证原子性（防止超卖）
 * 
 * 【企业场景4：防重复提交Token】
 * 场景：用户提交表单，防止重复提交
 * 实现：
 *   - 表单页面加载时: SET token:form:{formId} {random} EX 300
 *   - 提交时: GET token:form:{formId}，匹配则删除并处理
 * 
 * 【企业场景5：验证码/短信Token】
 * 场景：注册/登录时发送验证码
 * 实现：
 *   - 发送验证码: SET code:phone:13800138000 {code} EX 300
 *   - 验证: GET code:phone:13800138000，匹配则删除
 */
public class RedisStringOperationTest {
    
    private static final String REDIS_HOST = System.getenv("REDIS_HOST") != null 
        ? System.getenv("REDIS_HOST") : "localhost";
    private static final int REDIS_PORT = System.getenv("REDIS_PORT") != null 
        ? Integer.parseInt(System.getenv("REDIS_PORT")) : 6379;
    
    public static void main(String[] args) throws Exception {
        System.out.println("=== Redis String类型操作测试 ===\n");
        
        JedisPool jedisPool = new JedisPool(REDIS_HOST, REDIS_PORT);
        
        // ========== 场景1：分布式Session ==========
        System.out.println("========== 场景1：分布式Session ==========");
        sessionDemo(jedisPool);
        
        // ========== 场景2：接口访问计数 ==========
        System.out.println("\n========== 场景2：接口访问计数 ==========");
        counterDemo(jedisPool);
        
        // ========== 场景3：商品库存扣减 ==========
        System.out.println("\n========== 场景3：商品库存扣减 ==========");
        stockDemo(jedisPool);
        
        // ========== 场景4：防重复提交Token ==========
        System.out.println("\n========== 场景4：防重复提交Token ==========");
        formTokenDemo(jedisPool);
        
        // ========== 场景5：验证码 ==========
        System.out.println("\n========== 场景5：短信验证码 ==========");
        smsCodeDemo(jedisPool);
        
        // ========== String高频命令复习 ==========
        System.out.println("\n========== String高频命令 ==========");
        System.out.println("SET key value [EX seconds] [PX milliseconds] [NX|XX]");
        System.out.println("GET key");
        System.out.println("INCR key / DECR key / INCRBY key delta / DECRBY key delta");
        System.out.println("SETNX key value (SET if Not eXists)");
        System.out.println("SETEX key seconds value (SET with EXpiration)");
        System.out.println("MSET key1 val1 key2 val2 ... / MGET key1 key2 ...");
        System.out.println("APPEND key value / STRLEN key / GETRANGE key start end");
        System.out.println("SETRANGE key offset value / INCRBYFLOAT key delta");
        
        jedisPool.close();
    }
    
    /**
     * 场景1：分布式Session
     * 
     * 【流程】
     * 1. 用户POST /login {"username":"tom","password":"123"}
     * 2. 验证成功，生成Token = UUID.randomUUID()
     * 3. Redis: SET session:TOKEN {"userId":1,"username":"tom","loginTime":"..."} EX 7200
     * 4. 返回Token给客户端
     * 5. 后续请求带上Header: Authorization: TOKEN
     * 6. 后端通过Token查询用户信息
     */
    private static void sessionDemo(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            String token = UUID.randomUUID().toString();
            String sessionKey = "session:" + token;
            
            // 模拟登录成功后，存储Session
            String userInfo = "{\"userId\":1001,\"username\":\"tom\",\"nickname\":\"汤姆\"}";
            jedis.setex(sessionKey, 7200, userInfo); // 2小时过期
            
            System.out.println("1. 用户登录成功，生成Token: " + token);
            System.out.println("2. Session信息已存入Redis (TTL=7200秒)");
            
            // 模拟后续请求，验证Session
            String cachedInfo = jedis.get(sessionKey);
            System.out.println("3. 后续请求验证Session: " + cachedInfo);
            
            // 模拟登出
            jedis.del(sessionKey);
            System.out.println("4. 用户登出，删除Session");
            
            String afterLogout = jedis.get(sessionKey);
            System.out.println("5. 登出后验证: " + afterLogout);
        }
    }
    
    /**
     * 场景2：接口访问计数
     * 
     * 【应用】
     * 1. 实时监控：dashboard展示各接口QPS
     * 2. 限流：1分钟内超过1000次返回429
     * 3. 计费：按API调用次数收费
     * 4. 分析：接口使用热度排行
     */
    private static void counterDemo(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            String counterKey = "counter:api:/user/login:" + 
                new java.text.SimpleDateFormat("yyyyMMdd").format(new Date());
            
            // 模拟10次接口调用
            for (int i = 0; i < 10; i++) {
                jedis.incr(counterKey);
            }
            
            String count = jedis.get(counterKey);
            System.out.println("今日/login接口访问次数: " + count);
            
            // INCRBY支持负数，相当于DECR
            jedis.incrBy(counterKey, -5);
            System.out.println("纠错后: " + jedis.get(counterKey));
            
            // TTL设置自动过期（统计跨天自动清零）
            jedis.expire(counterKey, 86400);
            System.out.println("设置24小时后自动过期");
            
            // 演示原子性：多个客户端同时INCR不会丢数据
            System.out.println("\n模拟并发计数:");
            System.out.println("初始值: " + jedis.get(counterKey));
            jedis.incr(counterKey);
            jedis.incr(counterKey);
            System.out.println("执行2次INCR后: " + jedis.get(counterKey));
        }
    }
    
    /**
     * 场景3：商品库存扣减（乐观锁+原子操作）
     * 
     * 【问题】
     * 普通DECR无法保证不超卖：
     * 线程A读取stock=1
     * 线程B读取stock=1
     * 线程A执行DECR，stock=0
     * 线程B执行DECR，stock=-1（超卖！）
     * 
     * 【解决：Lua脚本原子操作】
     */
    private static void stockDemo(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            String stockKey = "stock:product:SKU001";
            jedis.set(stockKey, "100"); // 初始化100件
            
            System.out.println("商品SKU001初始库存: " + jedis.get(stockKey));
            
            // Lua脚本：库存充足才扣减
            String luaScript = 
                "local stock = tonumber(redis.call('GET', KEYS[1])) " +
                "if stock and stock > 0 then " +
                "    return redis.call('DECR', KEYS[1]) " +
                "else " +
                "    return -1 " + // -1表示库存不足
                "end";
            
            // 模拟1000个并发请求抢50件商品
            int successCount = 0;
            int failCount = 0;
            
            for (int i = 0; i < 1000; i++) {
                Object result = jedis.eval(luaScript, 1, stockKey);
                if ((Long)result > 0) {
                    successCount++;
                } else {
                    failCount++;
                }
            }
            
            System.out.println("抢购结果: 成功=" + successCount + ", 失败=" + failCount);
            System.out.println("最终库存: " + jedis.get(stockKey));
        }
    }
    
    /**
     * 场景4：防重复提交Token
     * 
     * 【流程】
     * 1. 用户打开表单页面，后端生成formToken并返回给前端
     * 2. 前端提交时带上formToken
     * 3. 后端检查Token存在否，存在则删除并处理，不存在则拒绝
     * 4. 同一个Token只能提交一次
     */
    private static void formTokenDemo(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            String formId = "form-20240101-001";
            String tokenKey = "token:form:" + formId;
            String tokenValue = "abc123xyz";
            
            // 模拟：表单页面加载时生成Token
            jedis.setex(tokenKey, 300, tokenValue); // 5分钟有效期
            System.out.println("1. 表单页面加载，生成Token: " + tokenValue);
            
            // 第一次提交
            String cachedToken = jedis.get(tokenKey);
            if (tokenValue.equals(cachedToken)) {
                jedis.del(tokenKey);
                System.out.println("2. 第一次提交: 成功，Token已删除");
            }
            
            // 模拟前端重复点击（网络慢，用户多点了一次）
            cachedToken = jedis.get(tokenKey);
            if (cachedToken == null) {
                System.out.println("3. 重复提交检测: 拒绝 (Token已失效)");
            }
        }
    }
    
    /**
     * 场景5：短信验证码
     * 
     * 【安全注意】
     * 1. 验证码要有有效期（防止泄露后永久可用）
     * 2. 限制发送频率（防止刷接口）
     * 3. 限制验证错误次数（防止暴力破解）
     * 4. 验证成功后要删除（防止重放）
     */
    private static void smsCodeDemo(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            String phone = "13800138000";
            String codeKey = "code:sms:" + phone;
            String sendCountKey = "count:sms:" + phone;
            
            // 限制发送频率：1分钟只能发1次
            String lastSendTime = jedis.get(sendCountKey);
            long now = System.currentTimeMillis() / 1000;
            if (lastSendTime != null && (now - Long.parseLong(lastSendTime)) < 60) {
                System.out.println("发送失败: 1分钟内只能发送1次");
                return;
            }
            
            // 生成6位数字验证码
            String code = String.format("%06d", new Random().nextInt(1000000));
            jedis.setex(codeKey, 300, code); // 5分钟有效期
            jedis.setex(sendCountKey, 60, String.valueOf(now)); // 1分钟冷却
            
            System.out.println("发送成功: 验证码=" + code + ", 5分钟内有效");
            
            // 模拟用户输入验证码
            String inputCode = code; // 假设用户输入正确
            String cachedCode = jedis.get(codeKey);
            
            if (cachedCode != null && cachedCode.equals(inputCode)) {
                jedis.del(codeKey); // 验证成功，删除验证码（防止重放）
                System.out.println("验证成功: 验证码正确");
            } else {
                System.out.println("验证失败: 验证码错误或已过期");
            }
            
            // 验证成功后再查，应该是null
            System.out.println("再次查询验证码: " + jedis.get(codeKey));
        }
    }
}
