package cn.itcast.backproject.module.redis;

import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;

import java.util.Random;
import java.util.UUID;

/**
 * Redis缓存穿透测试
 * 
 * 【什么是缓存穿透？】
 * 查询一个不存在的数据，Redis没有，数据库也没有
 * 每次请求都打到数据库，数据库扛不住就崩了
 * 
 * 【企业场景1：恶意刷接口 - 用户信息查询】
 * 场景：APP有个人主页功能，用户输入任意ID查询
 * 问题：黑客编写脚本，请求大量不存在的用户ID（id=1,2,3...99999）
 * 解决：空值缓存 + 接口限流 + 用户行为分析
 * 
 * 【企业场景2：商品详情页 - SKU不存在】
 * 场景：用户访问商品详情页
 * 问题：商品被下架后，缓存失效，请求打到数据库
 * 解决：空值缓存较短时间（5-60秒）
 * 
 * 【企业场景3：搜索功能 - 关键词无结果】
 * 场景：用户搜索商品
 * 问题：搜索词无匹配结果，但被频繁搜索
 * 解决：缓存空结果的搜索结果（如缓存15秒）
 * 
 * 【企业场景4：秒杀活动 - 活动已结束】
 * 场景：秒杀结束，用户还在刷
 * 问题：大量请求直接打到数据库
 * 解决：秒杀ID也走缓存，活动结束缓存一个标识
 * 
 * 【企业场景5：风控系统 - 黑名单用户】
 * 场景：拦截黑名单用户请求
 * 问题：判断逻辑复杂不想每次查库
 * 解决：布隆过滤器 + Redis缓存（已验证的结论）
 * 
 * 【空值缓存的代价】
 * 优点：阻止非法请求打到数据库
 * 缺点：占用Redis内存（一个key几十字节，可忽略）
 * 
 * 【更高级方案：布隆过滤器】
 * - 占用内存极小（1亿数据才几十MB）
 * - 可以快速判断"数据一定不存在"或"可能存在"
 * - 适合：商品ID、用户ID等海量数据的过滤
 */
public class RedisCachePenetrationTest {
    
    private static final String REDIS_HOST = System.getenv("REDIS_HOST") != null 
        ? System.getenv("REDIS_HOST") : "localhost";
    private static final int REDIS_PORT = System.getenv("REDIS_PORT") != null 
        ? Integer.parseInt(System.getenv("REDIS_PORT")) : 6379;
    private static final String CACHE_KEY_PREFIX = "user:";
    private static final int CACHE_NULL_TTL_SECONDS = 60; // 空值缓存60秒
    private static final String NULL_VALUE = "NULL"; // 空值标记
    
    public static void main(String[] args) throws Exception {
        System.out.println("=== Redis 缓存穿透测试 ===");
        System.out.println("Redis: " + REDIS_HOST + ":" + REDIS_PORT);
        System.out.println("空值缓存TTL: " + CACHE_NULL_TTL_SECONDS + "s\n");
        
        JedisPool jedisPool = new JedisPool(REDIS_HOST, REDIS_PORT);
        
        // 模拟测试
        // 999是不存在的用户，模拟恶意请求或错误输入
        int[] testIds = {1, 2, 999, 3, 4, 999, 5, 999, 6, 7};
        
        for (int userId : testIds) {
            long startTime = System.currentTimeMillis();
            String result = getUserById(jedisPool, userId);
            long duration = System.currentTimeMillis() - startTime;
            
            System.out.println("查询userId=" + userId + " -> " 
                + (result != null ? result : "null") 
                + " (耗时: " + duration + "ms)");
        }
        
        // 再次查询不存在的用户，验证是否从缓存获取
        System.out.println("\n再次查询不存在的用户（验证空值缓存）:");
        long startTime = System.currentTimeMillis();
        String cachedResult = getUserById(jedisPool, 999);
        long duration = System.currentTimeMillis() - startTime;
        System.out.println("查询userId=999 -> " + cachedResult + " (耗时: " + duration + "ms)");
        
        System.out.println("\n执行结果: " + (duration < 10 ? "PASS (空值缓存生效)" : "FAIL"));
        
        jedisPool.close();
    }
    
    /**
     * 查询用户信息
     * 
     * 【三级缓存架构】
     * 1. 本地缓存（Caffeine/Guava） - 纳秒级，存热点数据
     * 2. Redis缓存 - 毫秒级，存共享数据
     * 3. MySQL数据库 - 秒级，最终数据源
     * 
     * 【缓存更新策略】
     * 1. Cache Aside（最常用）：读时填充，写时失效
     * 2. Read Through：缓存自动加载
     * 3. Write Through：写缓存时同步写数据库
     * 4. Write Behind：异步批量写数据库
     */
    public static String getUserById(JedisPool jedisPool, int userId) {
        String cacheKey = CACHE_KEY_PREFIX + userId;
        
        try (Jedis jedis = jedisPool.getResource()) {
            // ========================================
            // 【第一步：查Redis】
            // ========================================
            String cached = jedis.get(cacheKey);
            
            if (cached != null) {
                // 【命中缓存】
                if (NULL_VALUE.equals(cached)) {
                    // 【命中空值缓存】- 用户确实不存在，但不要再查数据库了
                    System.out.println("  [Redis缓存命中-空值]");
                    return null;
                }
                System.out.println("  [Redis缓存命中]");
                return cached;
            }
            
            // ========================================
            // 【第二步：Redis没命中，查MySQL】
            // ========================================
            System.out.println("  [Redis未命中，查询MySQL]");
            String mysqlResult = queryFromMySQL(userId);
            
            // ========================================
            // 【第三步：写入Redis】
            // 【关键】空值也要缓存，防止缓存穿透
            // ========================================
            if (mysqlResult != null) {
                // 正常结果缓存1小时
                jedis.setex(cacheKey, CACHE_NULL_TTL_SECONDS, mysqlResult);
                System.out.println("  [写入Redis缓存: " + mysqlResult + "]");
            } else {
                // 【空值缓存】- 这是防止穿透的关键！
                // 缓存时间不宜过长，否则真实数据更新后用户看到旧数据
                // 也不宜过短，否则穿透问题解决不了
                jedis.setex(cacheKey, CACHE_NULL_TTL_SECONDS, NULL_VALUE);
                System.out.println("  [写入Redis空值缓存]");
            }
            
            return mysqlResult;
        }
    }
    
    /**
     * 模拟MySQL查询
     * 真实场景会连接数据库查询
     */
    private static String queryFromMySQL(int userId) {
        // ========================================
        // 【模拟数据库查询延迟】
        // 真实场景：JDBC查询，延迟50-200ms
        // 如果用连接池+索引，延迟可降到5-20ms
        // ========================================
        try {
            Thread.sleep(50 + new Random().nextInt(100));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // 假设userId为999不存在（演示穿透场景）
        if (userId == 999) {
            return null;
        }
        return "User-" + userId;
    }

    // ==================== 华丽分隔线 ====================

    /**
     * 【增强版】带并发保护的查询方法
     *
     * 【解决问题】
     * 1. 缓存击穿（Cache Breakdown）- 热点key过期时，大量请求同时涌入数据库
     * 2. 缓存穿透（Cache Penetration）- 查询不存在的数据
     * 3. 缓存雪崩（Cache Avalanche）- 大量key同时过期
     *
     * 【解决方案】
     * 1. 分布式锁（Redis SETNX）+ 双重检查锁定（DCL）
     * 2. 空值缓存 + 逻辑过期时间
     * 3. 随机TTL + 分布式锁抢锁失败快速返回
     *
     * 【工作流程】
     * ┌─────────────────────────────────────────────────────────────────┐
     * │  1. 检查Redis是否存在该key                                       │
     * │     ├── 存在 → 检查是否是空值                                     │
     * │     │         ├── 是空值 → 直接返回null（防止穿透）                │
     * │     │         └── 不是空值 → 返回缓存数据（命中）                   │
     * │     └── 不存在 → 进入抢锁流程                                     │
     * │                                                                 │
     * │  2. 尝试获取分布式锁（SETNX）                                     │
     * │     ├── 获取成功 → 抢到锁的线程查数据库并回填缓存                  │
     * │     │            其他线程【自旋等待 + 轮询缓存】                   │
     * │     └── 获取失败 → 【热点key抢锁失败，说明正在被其他线程加载】      │
     * │                  等待后重试，避免直接打爆数据库                    │
     * │                                                                 │
     * │  3. 防止雪崩                                                      │
     * │     ├── 正常数据：TTL = 基准TTL + 随机偏移量（±10%）              │
     * │     └── 空值数据：TTL = 较短时间（防止真实数据更新后用户看到旧数据） │
     * └─────────────────────────────────────────────────────────────────┘
     *
     * 【分布式锁核心思想】
     * "only one thread can go to the database at a time for the same key"
     * 同一时刻，同一个key，只有一个人去查库
     *
     * @param jedisPool  Redis连接池
     * @param userId     用户ID
     * @param baseTtl    正常数据的基准TTL（秒）
     * @return 用户信息，不存在返回null
     */
    public static String getUserByIdWithProtection(JedisPool jedisPool, int userId, int baseTtl) {
        String cacheKey = CACHE_KEY_PREFIX + userId;
        String lockKey = CACHE_KEY_PREFIX + userId + ":lock"; // 分布式锁的key
        String lockValue = UUID.randomUUID().toString();       // 锁的值，每个线程唯一
        long lockExpireTime = 10;                              // 锁的过期时间（秒），防止死锁
        int maxRetries = 3;                                    // 最大重试次数
        long retryDelayMs = 100;                               // 重试间隔（毫秒）

        try (Jedis jedis = jedisPool.getResource()) {

            // ================== 第一阶段：检查缓存 ==================

            // 尝试从Redis获取缓存
            String cached = jedis.get(cacheKey);

            if (cached != null) {
                // 【命中缓存】
                if (NULL_VALUE.equals(cached)) {
                    // 命中空值缓存 - 说明之前查过数据库确认不存在，不要再查了
                    System.out.println("  [命中空值缓存] 直接返回null，避免穿透");
                    return null;
                }
                // 命中正常缓存 - 直接返回
                System.out.println("  [命中正常缓存] 返回: " + cached);
                return cached;
            }

            // ================== 第二阶段：抢分布式锁 ==================

            // 【为什么需要分布式锁？】
            // 假设没有锁：1000个并发请求同时查询 userId=1
            // - 1000个请求同时发现缓存不存在
            // - 1000个请求同时去查数据库
            // - 数据库压力 = 1000倍！
            // 有锁之后：只有1个请求去查数据库，其他999个等待

            // 尝试获取分布式锁（SETNX + EXPIRE 组合的原子操作）
            // SET key value NX EX seconds 等价于 set(key, value, "NX", "EX", seconds)
            // NX: Only set the key if it does not already exist
            // EX: Set the specified expire time, in seconds

            // 方式1：使用 set(K, V, SetParams.setNX().ex(lockExpireTime)) 原子操作
            // 方式2：分开写（不推荐，非原子，可能死锁）
            //         if (jedis.setnx(lockKey, lockValue) == 1) {  // 抢锁
            //             jedis.expire(lockKey, lockExpireTime);     // 设置过期时间
            //         }

            boolean locked = "OK".equals(jedis.set(lockKey, lockValue,
                    new redis.clients.jedis.params.SetParams().nx().ex(lockExpireTime)));

            if (locked) {
                // ============== 成功抢到锁的线程：查数据库并回填 ==============

                System.out.println("  [抢到分布式锁] 准备查数据库...");

                try {
                    // 【双重检查】（DCL - Double Checked Locking）
                    // 抢到锁后，再检查一次缓存
                    // 原因：可能其他线程刚好在这段时间内已经回填了缓存
                    String cachedAfterLock = jedis.get(cacheKey);
                    if (cachedAfterLock != null) {
                        if (NULL_VALUE.equals(cachedAfterLock)) {
                            System.out.println("  [双重检查] 缓存已被其他线程填充，直接返回null");
                            return null;
                        }
                        System.out.println("  [双重检查] 缓存已被其他线程填充，直接返回: " + cachedAfterLock);
                        return cachedAfterLock;
                    }

                    // 缓存确实不存在，查询数据库
                    String mysqlResult = queryFromMySQL(userId);

                    // 根据查询结果决定缓存策略
                    if (mysqlResult != null) {
                        // 【防止雪崩】正常数据加随机偏移量，避免大量key同时过期
                        // 例如：baseTtl=3600，随机范围 [3240, 3960]，即 [90%, 110%]
                        int actualTtl = calculateTtlWithRandomOffset(baseTtl, 0.1);
                        jedis.setex(cacheKey, actualTtl, mysqlResult);
                        System.out.println("  [回填缓存] 正常数据，TTL=" + actualTtl + "s，值=" + mysqlResult);
                    } else {
                        // 【防止穿透】空值缓存，用较短TTL
                        // 为什么不缓存很长时间？因为真实数据可能很快就会被创建
                        jedis.setex(cacheKey, CACHE_NULL_TTL_SECONDS, NULL_VALUE);
                        System.out.println("  [回填缓存] 空值，TTL=" + CACHE_NULL_TTL_SECONDS + "s（防止穿透）");
                    }

                    return mysqlResult;

                } finally {
                    // 【必须释放锁！】使用Lua脚本保证原子性
                    // 为什么不用 del key？因为可能误删其他线程刚获取的锁
                    //
                    // 场景：假设锁的过期时间是10秒
                    // T1: 线程A 获取锁，开始查数据库（预计5秒）
                    // T2: 线程A 还在查数据库，但锁过期了（10秒后）
                    // T3: 线程B 获取了同一把锁（因为A的锁已过期）
                    // T4: 线程A 查完数据库，执行 del lockKey（删的是B的锁！）
                    // T5: 线程C 可以获取锁了，但B还在查数据库
                    //
                    // Lua脚本：只有锁的值等于当前线程的值时才删除
                    // 这样就保证了"谁加的锁，谁才能删"
                    String unlockScript =
                        "if redis.call('get', KEYS[1]) == ARGV[1] then " +
                        "    return redis.call('del', KEYS[1]) " +
                        "else " +
                        "    return 0 " +
                        "end";

                    // Jedis eval 参数说明：
                    // eval(script, keyCount, keys[], args[])
                    // - script: Lua脚本内容
                    // - keyCount: keys数组的长度
                    // - keys: 要操作的key数组（这里只有1个锁key）
                    // - args: 传递给脚本的参数数组（这里传锁的值，用于校验）
                    jedis.eval(unlockScript, 1, lockKey, lockValue);
                    System.out.println("  [释放锁] 使用Lua脚本原子释放");
                }

            } else {
                // ============== 抢锁失败的线程：自旋等待 =============

                System.out.println("  [抢锁失败] 锁被其他线程持有，自旋等待...");

                // 【为什么不直接返回null或抛异常？】
                // 因为数据可能正在被加载，如果直接返回，用户会看到数据不存在
                // 应该等待一段时间，让加载数据的线程完成工作

                for (int i = 0; i < maxRetries; i++) {
                    try {
                        // 等待一段时间让持有锁的线程完成
                        Thread.sleep(retryDelayMs);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return null;
                    }

                    // 重新检查缓存
                    String cachedRetry = jedis.get(cacheKey);
                    if (cachedRetry != null) {
                        if (NULL_VALUE.equals(cachedRetry)) {
                            System.out.println("  [自旋重试-" + (i+1) + "] 缓存已填充空值，返回null");
                            return null;
                        }
                        System.out.println("  [自旋重试-" + (i+1) + "] 缓存已填充，返回: " + cachedRetry);
                        return cachedRetry;
                    }
                    System.out.println("  [自旋重试-" + (i+1) + "/" + maxRetries + "] 缓存仍未填充，继续等待...");
                }

                // 重试次数用完，说明可能有问题（例如持有锁的线程挂了）
                System.out.println("  [警告] 自旋重试耗尽，直接查数据库（可能产生击穿）");
                return queryFromMySQL(userId);
            }
        }
    }

    /**
     * 【防止缓存雪崩】计算带随机偏移量的TTL
     *
     * 【问题场景】大批量缓存同时失效
     * - 设置了相同的过期时间（如都是1小时）
     * - 在整点时刻，大量缓存同时过期
     * - 大量请求直接打到数据库
     *
     * 【解决方案】在TTL上加随机偏移量
     * - 基准TTL=3600秒
     * - 随机偏移±10%，实际TTL范围 [3240, 3960]
     * - 每个key的过期时间分散开，避免同时失效
     *
     * @param baseTtl    基准TTL（秒）
     * @param offsetRate 偏移比例（如0.1表示±10%）
     * @return 加上随机偏移后的TTL
     */
    private static int calculateTtlWithRandomOffset(int baseTtl, double offsetRate) {
        int offset = (int) (baseTtl * offsetRate);
        // 随机偏移范围：[-offset, +offset]
        int actualOffset = new Random().nextInt(offset * 2 + 1) - offset;
        return Math.max(1, baseTtl + actualOffset); // 保证TTL至少为1秒
    }
}
