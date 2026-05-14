package cn.itcast.backproject.module.redis;

import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Redis Bitmap和HyperLogLog测试
 * 
 * 【Bitmap适用场景】
 * - 用户签到记录（节省空间，1年365天仅需46字节）
 * - 活跃用户统计
 * - 权限标记
 * - 独立IP访问统计
 * 
 * 【HyperLogLog适用场景】
 * - 统计UV（独立访客数）
 * - 统计搜索词去重
 * - 统计日活/月活用户数
 * 
 * ========================================
 * 【企业场景1：用户每日签到】
 * 场景：记录用户每天签到状态，统计连续签到天数
 * 实现：
 *   - 签到：SETBIT user:1001:sign:2024 2 1 (2024年第3天签到)
 *   - 查询：GETBIT user:1001:sign:2024 2
 *   - 统计：BITCOUNT user:1001:sign:2024
 * 
 * 【企业场景2：DAU/MAU统计】
 * 场景：统计每日/每月活跃用户数
 * 实现：
 *   - 用户访问：PFADD dau:2024-01-01 user:1001 user:1002 user:1003
 *   - 查询UV：PFCOUNT dau:2024-01-01
 *   - 合并多天：PFMERGE dau:2024-01 dau:2024-01-01 dau:2024-01-02
 * 
 * 【企业场景3：广告曝光去重】
 * 场景：统计广告曝光UV，避免同一用户多次曝光
 * 实现：
 *   - PFADD ad:campaign:001:20240101 user:1001
 *   - PFCOUNT ad:campaign:001:20240101
 * 
 * 【企业场景4：用户行为标记】
 * 场景：标记用户是否完成某项操作（新手任务等）
 * 实现：
 *   - SETBIT user:{userId}:tasks 0 1 (任务0完成)
 *   - SETBIT user:{userId}:tasks 1 1 (任务1完成)
 *   - GETBIT user:{userId}:tasks 0
 */
public class RedisBitmapTest {
    
    private static final String REDIS_HOST = System.getenv("REDIS_HOST") != null 
        ? System.getenv("REDIS_HOST") : "localhost";
    private static final int REDIS_PORT = System.getenv("REDIS_PORT") != null 
        ? Integer.parseInt(System.getenv("REDIS_PORT")) : 6379;
    
    public static void main(String[] args) throws Exception {
        System.out.println("=== Redis Bitmap和HyperLogLog测试 ===\n");
        
        JedisPool jedisPool = new JedisPool(REDIS_HOST, REDIS_PORT);
        
        // ========== Bitmap场景 ==========
        System.out.println("========== Bitmap场景 ==========");
        bitmapSignDemo(jedisPool);
        
        // ========== HyperLogLog场景 ==========
        System.out.println("\n========== HyperLogLog场景 ==========");
        hyperloglogDemo(jedisPool);
        
        // ========== Bitmap命令 ==========
        System.out.println("\n========== Bitmap命令 ==========");
        System.out.println("SETBIT key offset value");
        System.out.println("GETBIT key offset");
        System.out.println("BITCOUNT key [start end]");
        System.out.println("BITOP AND|OR|XOR|NOT destkey key [key ...]");
        System.out.println("BITPOS key bit [start] [end]");
        System.out.println("BITFIELD key [GET type offset] [SET type offset value] [INCRBY type offset increment]");
        
        // ========== HyperLogLog命令 ==========
        System.out.println("\n========== HyperLogLog命令 ==========");
        System.out.println("PFADD key element [element ...]");
        System.out.println("PFCOUNT key [key ...]");
        System.out.println("PFMERGE destkey sourcekey [sourcekey ...]");
        
        jedisPool.close();
    }
    
    /**
     * Bitmap场景：用户签到
     * 
     * 【签到系统设计】
     * 1. 用户ID映射：避免直接使用用户ID作为offset（浪费空间）
     *    实际生产中用 userId % 10000000 作为offset
     * 
     * 2. Key设计：user:{userId}:sign:{年} 或 user:{userId}:sign:{年}{月}
     *    按月存方便统计和过期清理
     * 
     * 3. 连续签到计算：
     *    从今天往前遍历，找到连续为1的位数
     */
    private static void bitmapSignDemo(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            long userId = 1001L;
            String yearMonth = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
            String signKey = "sign:" + userId + ":" + yearMonth;
            
            jedis.del(signKey);
            
            // 模拟：连续签到7天
            System.out.println("【用户签到系统】");
            System.out.println("用户: " + userId + ", 月份: " + yearMonth);
            
            // 假设今天是这个月的第5天（offset从0开始）
            int today = 5;
            
            System.out.println("\n1. 模拟连续签到7天:");
            for (int i = Math.max(0, today - 6); i <= today; i++) {
                jedis.setbit(signKey, i, true);
                System.out.println("   第" + (i+1) + "天签到");
            }
            
            // 查询某天是否签到
            System.out.println("\n2. 查询签到状态:");
            System.out.println("   今天(" + today + "): " + (jedis.getbit(signKey, today) ? "已签到" : "未签到"));
            System.out.println("   昨天(" + (today-1) + "): " + (jedis.getbit(signKey, today-1) ? "已签到" : "未签到"));
            System.out.println("   前天(" + (today-2) + "): " + (jedis.getbit(signKey, today-2) ? "已签到" : "未签到"));
            System.out.println("   大前天(" + (today-3) + "): " + (jedis.getbit(signKey, today-3) ? "已签到" : "未签到"));

            // 统计本月签到次数
            long signCount = jedis.bitcount(signKey);
            System.out.println("\n3. 本月签到次数: " + signCount);

            // 场景：判断是否有漏签
            System.out.println("\n4. 判断连续签到状态:");
            int consecutiveDays = 0;
            for (int i = today; i >= 0; i--) {
                if (jedis.getbit(signKey, i)) {
                    consecutiveDays++;
                } else {
                    break;
                }
            }
            System.out.println("   连续签到: " + consecutiveDays + "天");
            
            // Bitmap优势演示
            System.out.println("\n【Bitmap vs String对比】");
            System.out.println("统计1亿用户1年的签到数据:");
            System.out.println("  String方式: 1亿 * 365 = 36.5GB");
            System.out.println("  Bitmap方式: 1亿 / 8 / 1024 / 1024 / 1024 ≈ 11.6GB");
            System.out.println("  节省空间: 约70%");
        }
    }
    
    /**
     * HyperLogLog场景：DAU/UV统计
     * 
     * 【HyperLogLog原理】
     * 通过概率算法估算集合基数，标准误差约0.81%
     * 存储空间固定12KB，可估算2^64个元素
     * 
     * 【优势】
     * - 极省空间：12KB可统计2^64个元素
     * - O(n)复杂度，但n是字节不是元素数
     * 
     * 【适用场景】
     * - 适合对精度要求不高的统计（误差<1%可接受）
     * - 不适合需要精确去重的场景
     */
    private static void hyperloglogDemo(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            String pfKey = "dau:" + date;
            
            jedis.del(pfKey);
            
            // 模拟：今天有10000个用户访问
            System.out.println("【DAU统计】");
            System.out.println("日期: " + date);
            
            // PFADD 添加用户（自动去重）
            int totalUsers = 10000;
            int uniqueUsers = 0;
            
            for (int i = 1; i <= totalUsers; i++) {
                // 模拟：其中30%是重复访问
                String userId = "user:" + (i % 7000); // 只有7000个不同用户
                jedis.pfadd(pfKey, userId);
                if (i % 1000 == 0) {
                    uniqueUsers = (int) (long) jedis.pfcount(pfKey);
                    System.out.println("   添加" + i + "条后，UV=" + uniqueUsers);
                }
            }
            
            // 最终UV
            long uv = jedis.pfcount(pfKey);
            System.out.println("\n1. 最终统计结果:");
            System.out.println("   实际UV: 7000 (模拟)");
            System.out.println("   HyperLogLog估算: " + uv);
            System.out.println("   误差率: " + String.format("%.2f%%", Math.abs(uv - 7000) * 100.0 / 7000));
            
            // 模拟：合并多天数据计算MAU
            System.out.println("\n【MAU统计（月活）】");
            String[] days = {"2024-01-28", "2024-01-29", "2024-01-30", "2024-01-31"};
            
            for (String day : days) {
                String dayKey = "dau:" + day;
                jedis.del(dayKey);
                // 模拟每天有随机数量的活跃用户
                int dailyUsers = 5000 + (int)(Math.random() * 3000);
                for (int i = 0; i < dailyUsers; i++) {
                    jedis.pfadd(dayKey, "user:" + (i % 8000));
                }
                System.out.println("   " + day + " DAU: " + jedis.pfcount(dayKey));
            }
            
            // 合并4天数据
            String mauKey = "mau:2024-01";
            jedis.del(mauKey);
            jedis.pfmerge(mauKey, "dau:2024-01-28", "dau:2024-01-29", "dau:2024-01-30", "dau:2024-01-31");
            long mau = jedis.pfcount(mauKey);
            System.out.println("\n2. 2024年1月MAU: " + mau);
            
            // HyperLogLog优势
            System.out.println("\n【HyperLogLog vs Set对比】");
            System.out.println("统计100万独立用户:");
            System.out.println("  Set方式: 100万 * 64字节 ≈ 64MB");
            System.out.println("  HyperLogLog: 12KB (固定大小)");
            System.out.println("  节省空间: 99.98%");
            System.out.println("  代价: 约0.81%误差");
        }
    }
}
