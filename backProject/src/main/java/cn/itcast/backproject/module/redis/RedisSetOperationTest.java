package cn.itcast.backproject.module.redis;

import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.resps.Tuple;

import java.util.*;

/**
 * Redis Set和ZSet类型操作测试
 * 
 * 【Set特点】
 * - 无序、不重复
 * - 交集(SINTER)、并集(SUNION)、差集(SDIFF)
 * - 适合：标签、点赞、去重、关注列表
 * 
 * 【ZSet特点】
 * - 有序、不重复
 * - 每个元素有score，支持排序
 * - 适合：排行榜、优先级队列、带权重的任务
 * 
 * ========================================
 * 【Set企业场景】
 * 
 * 场景1：商品标签
 * 实现：SADD product:1001:tags 手机 5G 旗舰
 *      SMEMBERS product:1001:tags
 * 
 * 场景2：用户关注/粉丝
 * 实现：SADD user:1001:followings 1002 1003 1004
 *      SISMEMBER user:1001:followings 1002
 * 
 * 场景3：黑名单/白名单
 * 实现：SADD blacklist:api1 192.168.1.100 192.168.1.101
 *      SISMEMBER blacklist:api1 192.168.1.100
 * 
 * ========================================
 * 【ZSet企业场景】
 * 
 * 场景1：游戏排行榜
 * 实现：ZADD leaderboard:game1 5000 user:1001
 *      ZREVRANGE leaderboard:game1 0 9 WITHSCORES
 * 
 * 场景2：商品销量排行
 * 实现：ZINCRBY product:sales 1 SKU001
 *      ZREVRANGE product:sales 0 99
 * 
 * 场景3：搜索热词排行
 * 实现：ZINCRBY search:hot 1 "iPhone"
 *      ZREVRANGE search:hot 0 9
 * 
 * 场景4：带优先级的任务队列
 * 实现：ZADD task:priority 1 "低优先级任务"
 *      ZADD task:priority 10 "高优先级任务"
 *      ZRANGE task:priority 0 0 (先取最高优先级)
 */
public class RedisSetOperationTest {
    
    private static final String REDIS_HOST = System.getenv("REDIS_HOST") != null 
        ? System.getenv("REDIS_HOST") : "localhost";
    private static final int REDIS_PORT = System.getenv("REDIS_PORT") != null 
        ? Integer.parseInt(System.getenv("REDIS_PORT")) : 6379;
    
    public static void main(String[] args) throws Exception {
        System.out.println("=== Redis Set和ZSet类型操作测试 ===\n");
        
        JedisPool jedisPool = new JedisPool(REDIS_HOST, REDIS_PORT);
        
        // ========== Set场景 ==========
        System.out.println("========== Set场景 ==========");
        setDemo(jedisPool);
        
        // ========== ZSet场景 ==========
        System.out.println("\n========== ZSet场景 ==========");
        zsetDemo(jedisPool);
        
        // ========== Set和ZSet命令 ==========
        System.out.println("\n========== Set高频命令 ==========");
        System.out.println("SADD key member [member ...]");
        System.out.println("SREM key member [member ...]");
        System.out.println("SMEMBERS key");
        System.out.println("SISMEMBER key member");
        System.out.println("SCARD key (集合基数)");
        System.out.println("SINTER key [key ...] (交集)");
        System.out.println("SUNION key [key ...] (并集)");
        System.out.println("SDIFF key [key ...] (差集)");
        System.out.println("SPOP key [count]");
        System.out.println("SRANDMEMBER key [count]");
        
        System.out.println("\n========== ZSet高频命令 ==========");
        System.out.println("ZADD key score member [score member ...]");
        System.out.println("ZINCRBY key increment member");
        System.out.println("ZRANGE key start stop [WITHSCORES]");
        System.out.println("ZREVRANGE key start stop [WITHSCORES] (降序)");
        System.out.println("ZRANGEBYSCORE key min max [WITHSCORES]");
        System.out.println("ZREVRANGEBYSCORE key max min [WITHSCORES]");
        System.out.println("ZRANK key member / ZREVRANK key member");
        System.out.println("ZSCORE key member");
        System.out.println("ZCARD key");
        System.out.println("ZCOUNT key min max");
        
        jedisPool.close();
    }
    
    /**
     * Set场景演示
     */
    private static void setDemo(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            
            // ===== 场景1：商品标签 =====
            System.out.println("【场景1：商品标签】");
            String productTagsKey = "product:SKU001:tags";
            jedis.del(productTagsKey);
            
            jedis.sadd(productTagsKey, "手机", "5G", "旗舰", "骁龙8Gen2", "曲面屏");
            System.out.println("1. 商品标签: " + jedis.smembers(productTagsKey));
            System.out.println("2. 是否有'5G': " + jedis.sismember(productTagsKey, "5G"));
            System.out.println("3. 是否有'折叠屏': " + jedis.sismember(productTagsKey, "折叠屏"));
            System.out.println("4. 标签数量: " + jedis.scard(productTagsKey));
            
            // ===== 场景2：用户关注列表 =====
            System.out.println("\n【场景2：用户关注列表】");
            String userFollowingKey = "user:1001:followings";
            jedis.del(userFollowingKey);
            
            jedis.sadd(userFollowingKey, "1002", "1003", "1004", "1005");
            System.out.println("1. 用户1001关注了: " + jedis.smembers(userFollowingKey));
            
            // 关注操作
            System.out.println("2. 关注新用户1006: " + jedis.sadd(userFollowingKey, "1006"));
            System.out.println("   关注后列表: " + jedis.smembers(userFollowingKey));
            
            // 取消关注
            System.out.println("3. 取关用户1003: " + jedis.srem(userFollowingKey, "1003"));
            System.out.println("   取关后列表: " + jedis.smembers(userFollowingKey));
            
            // 检查是否关注
            System.out.println("4. 是否关注1004: " + jedis.sismember(userFollowingKey, "1004"));
            
            // ===== 场景3：黑名单 =====
            System.out.println("\n【场景3：API黑名单】");
            String blacklistKey = "blacklist:api:/comments";
            jedis.del(blacklistKey);
            
            jedis.sadd(blacklistKey, "192.168.1.100", "192.168.1.101", "10.0.0.50");
            System.out.println("1. 黑名单: " + jedis.smembers(blacklistKey));
            
            String ip = "192.168.1.100";
            if (jedis.sismember(blacklistKey, ip)) {
                System.out.println("2. IP " + ip + "在黑名单，拒绝访问");
            } else {
                System.out.println("2. IP " + ip + "不在黑名单，允许访问");
            }
            
            // ===== 场景4：共同关注（交集） =====
            System.out.println("\n【场景4：共同关注】");
            jedis.del("user:1001:followings");
            jedis.del("user:1002:followings");
            jedis.sadd("user:1001:followings", "1003", "1004", "1005", "1006");
            jedis.sadd("user:1002:followings", "1004", "1005", "1007", "1008");
            
            Set<String> common = jedis.sinter("user:1001:followings", "user:1002:followings");
            System.out.println("1. 用户1的关注: " + jedis.smembers("user:1001:followings"));
            System.out.println("2. 用户2的关注: " + jedis.smembers("user:1002:followings"));
            System.out.println("3. 共同关注: " + common);
            
            // 推荐关注（差集）
            Set<String> recommend = jedis.sdiff("user:1001:followings", "user:1002:followings");
            System.out.println("4. 用户1关注但用户2没关注的: " + recommend);
        }
    }
    
    /**
     * ZSet场景演示
     */
    private static void zsetDemo(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            
            // ===== 场景1：游戏排行榜 =====
            System.out.println("【场景1：游戏排行榜】");
            String leaderboardKey = "leaderboard:game1";
            jedis.del(leaderboardKey);
            
            // 初始化排行榜
            Map<String, Double> scores = new HashMap<>();
            scores.put("player:1001", 5000.0);
            scores.put("player:1002", 8500.0);
            scores.put("player:1003", 3200.0);
            scores.put("player:1004", 7200.0);
            scores.put("player:1005", 6100.0);
            jedis.zadd(leaderboardKey, scores);
            
            // 查询前3名（降序）
            System.out.println("1. 排行榜前三:");
            List<Tuple> top3 = jedis.zrevrangeWithScores(leaderboardKey, 0, 2);
            int rank = 1;
            for (Tuple t : top3) {
                System.out.println("   第" + rank++ + "名: " + t.getElement() + " - " + t.getScore() + "分");
            }
            
            // 玩家查询自己排名
            String playerId = "player:1004";
            Long myRank = jedis.zrevrank(leaderboardKey, playerId);
            Double myScore = jedis.zscore(leaderboardKey, playerId);
            System.out.println("2. 玩家" + playerId + "排名: 第" + (myRank + 1) + "名 (" + myScore + "分)");
            
            // 更新分数（有人作弊加了100分）
            jedis.zincrby(leaderboardKey, 100, playerId);
            System.out.println("3. " + playerId + "加100分后: " + jedis.zscore(leaderboardKey, playerId));
            
            // ===== 场景2：商品销量排行 =====
            System.out.println("\n【场景2：商品销量排行】");
            String salesKey = "product:sales:daily";
            jedis.del(salesKey);
            
            // 模拟：每卖出一件商品，销量+1
            String[] products = {"SKU001", "SKU002", "SKU003", "SKU004", "SKU005"};
            int[] sales = {156, 89, 234, 67, 178};
            for (int i = 0; i < products.length; i++) {
                jedis.zadd(salesKey, sales[i], products[i]);
            }
            
            // 查询销量前3
            System.out.println("今日销量排行:");
            List<Tuple> topSales = jedis.zrevrangeWithScores(salesKey, 0, 2);
            rank = 1;
            for (Tuple t : topSales) {
                System.out.println("   第" + rank++ + "名: " + t.getElement() + " - 销量" + (int)(double)t.getScore());
            }

            // 某商品又卖出一件
            jedis.zincrby(salesKey, 1, "SKU003");
            System.out.println("\nSKU003再卖1件后排名变化:");
            topSales = jedis.zrevrangeWithScores(salesKey, 0, 2);
            rank = 1;
            for (Tuple t : topSales) {
                System.out.println("   第" + rank++ + "名: " + t.getElement() + " - 销量" + (int)(double)t.getScore());
            }

            // ===== 场景3：搜索热词 =====
            System.out.println("\n【场景3：搜索热词排行】");
            String hotSearchKey = "search:hot";
            jedis.del(hotSearchKey);

            String[] keywords = {"iPhone", "华为", "小米", "三星", "OPPO", "vivo", "荣耀", "一加"};
            int[] counts = {15600, 12300, 8900, 5600, 4300, 3200, 2100, 1500};
            for (int i = 0; i < keywords.length; i++) {
                jedis.zadd(hotSearchKey, counts[i], keywords[i]);
            }

            System.out.println("实时热搜榜:");
            List<Tuple> hotSearch = jedis.zrevrangeWithScores(hotSearchKey, 0, 9);
            rank = 1;
            for (Tuple t : hotSearch) {
                System.out.println("   " + rank++ + ". " + t.getElement() + " (搜索" + (int)(double)t.getScore() + "次)");
            }

            // 模拟搜索：关键词搜索次数+1
            System.out.println("\n用户搜索'华为':");
            jedis.zincrby(hotSearchKey, 1, "华为");
            System.out.println("华为搜索次数+1 = " + (int)(double)jedis.zscore(hotSearchKey, "华为"));
        }
    }
}
