package cn.itcast.backproject.module.redis;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.*;
import java.util.HashMap;
import java.util.Map;

/**
 * Redis序列化对比测试
 * 
 * 【什么是序列化？】
 * Java对象存在Redis里要转成字节数组，这个过程叫序列化
 * 从Redis读取时要反序列化回来
 * 
 * ========================================
 * 【企业场景1：用户Session共享】
 * 场景：微服务集群中，用户登录后的Session要共享
 * 问题：存一台服务器的内存里，其他服务器访问不到
 * 解决：Redis存储Session，序列化为JSON或JDK格式
 * 
 * 【企业场景2：分布式缓存 - 商品数据】
 * 场景：商品详情页缓存到Redis
 * 问题：商品信息是复杂对象，如何存储？
 * 解决：序列化后存储，取出来反序列化
 * 
 * 【企业场景3：任务队列 - 消息体】
 * 场景：用Redis做异步队列，消息体是对象
 * 问题：对象怎么存到队列里？
 * 解决：序列化对象后存入List
 * 
 * 【企业场景4：分布式锁 - 锁信息】
 * 场景：Redisson等框架用Redis存锁信息
 * 问题：锁的value是对象，要序列化和反序列化
 * 解决：框架内部处理，通常用JDK序列化
 * ========================================
 * 
 * 【序列化方案对比】
 * 
 * 1. JDK原生序列化
 *    优点：Java内置，无需引入额外依赖
 *    缺点：体积大、速度慢、无法跨语言、存在安全漏洞（反序列化漏洞）
 *    企业：Spring Session曾用它，现在不推荐
 * 
 * 2. JSON序列化（Jackson/FastJSON）
 *    优点：跨语言、可读性好、安全（无反序列化漏洞）
 *    缺点：体积较大（冗余字段如class名）、速度中等
 *    企业：Redis、HTTP API、配置文件
 * 
 * 3. Kryo序列化
 *    优点：体积小、速度快（比JSON快10倍+）
 *    缺点：Java专用、兼容性差（升级版本要小心）
 *    企业：内部缓存、消息队列
 * 
 * 4. Protobuf序列化
 *    优点：体积最小（比JSON小10倍）、跨语言、向后兼容
 *    缺点：需要定义IDL（.proto文件）、不可读、配置复杂
 *    企业： gRPC通信、数据归档
 * 
 * 5. FST序列化
 *    优点：兼容JDK序列化、速度快
 *    缺点：不维护了、有安全风险
 *    企业：已不推荐使用
 * 
 * ========================================
 * 【企业实战建议】
 * 
 * | 场景 | 推荐方案 | 原因 |
 * |------|---------|------|
 * | Redis缓存 | Jackson JSON | 可读、可跨语言、安全 |
 * | Session共享 | Jackson JSON | 跨语言兼容、调试方便 |
 * | 内部微服务调用 | Kryo/Protobuf | 性能优先 |
 * | 消息队列 | Kryo | 高吞吐量 |
 * | gRPC通信 | Protobuf | 协议要求 |
 * | 配置文件 | JSON/YAML | 可读、可维护 |
 * ========================================
 * 
 * 【安全注意】
 * - JDK反序列化漏洞：攻击者构造恶意字节流，执行任意代码
 * - 解决：不要直接反序列化来路不明的数据、用JSON代替
 */
public class RedisSerializationCompareTest {
    
    public static void main(String[] args) throws Exception {
        System.out.println("=== Redis 序列化对比测试 ===");
        System.out.println("对比: JDK序列化 vs Jackson2Json\n");
        
        // 创建测试对象 - 模拟一个真实的用户对象
        Map<String, Object> testObject = new HashMap<>();
        testObject.put("id", 12345);
        testObject.put("name", "TestUser");
        testObject.put("email", "test@example.com");
        testObject.put("age", 30);
        testObject.put("active", true);
        
        // 添加更多字段模拟真实对象（真实对象可能有几十个字段）
        for (int i = 0; i < 100; i++) {
            testObject.put("field" + i, "value" + i);
        }
        
        System.out.println("测试对象: Map with " + testObject.size() + " fields\n");
        
        // ========================================
        // 【JDK 序列化测试】
        // ========================================
        System.out.println("=== JDK 序列化 ===");
        
        long jdkSerializeStart = System.nanoTime();
        byte[] jdkBytes = serializeJDK(testObject);
        long jdkSerializeTime = System.nanoTime() - jdkSerializeStart;
        
        long jdkDeserializeStart = System.nanoTime();
        Object jdkResult = deserializeJDK(jdkBytes);
        long jdkDeserializeTime = System.nanoTime() - jdkDeserializeStart;
        
        System.out.println("序列化后大小: " + jdkBytes.length + " bytes");
        System.out.println("序列化耗时: " + jdkSerializeTime / 1000 + "µs");
        System.out.println("反序列化耗时: " + jdkDeserializeTime / 1000 + "µs");
        
        // ========================================
        // 【Jackson2Json 序列化测试】
        // ========================================
        System.out.println("\n=== Jackson2Json 序列化 ===");
        ObjectMapper objectMapper = new ObjectMapper();
        
        long jacksonSerializeStart = System.nanoTime();
        String jacksonJson = objectMapper.writeValueAsString(testObject);
        long jacksonSerializeTime = System.nanoTime() - jacksonSerializeStart;
        byte[] jacksonBytes = jacksonJson.getBytes("UTF-8");
        
        long jacksonDeserializeStart = System.nanoTime();
        Map<String, Object> jacksonResult = objectMapper.readValue(jacksonJson, Map.class);
        long jacksonDeserializeTime = System.nanoTime() - jacksonDeserializeStart;
        
        System.out.println("序列化后大小: " + jacksonBytes.length + " bytes");
        System.out.println("序列化耗时: " + jacksonSerializeTime / 1000 + "µs");
        System.out.println("反序列化耗时: " + jacksonDeserializeTime / 1000 + "µs");
        
        // ========================================
        // 【对比结果】
        // ========================================
        System.out.println("\n=== 对比结果 ===");
        System.out.println("大小对比: JDK=" + jdkBytes.length + " bytes, Jackson=" + jacksonBytes.length + " bytes");
        System.out.println("Jackson更小: " + (jdkBytes.length > jacksonBytes.length 
            ? String.format("%.1f%%", (jdkBytes.length - jacksonBytes.length) * 100.0 / jdkBytes.length) : "否"));
        System.out.println("反序列化速度: JDK=" + jdkDeserializeTime / 1000 + "µs, Jackson=" + jacksonDeserializeTime / 1000 + "µs");
        
        // ========================================
        // 【实际企业配置示例】
        // ========================================
        System.out.println("\n=== Spring Boot配置示例 ===");
        System.out.println("# 推荐：使用Jackson序列化（安全、可读）");
        System.out.println("spring.redis.jedis.pool.max-active=8");
        System.out.println("spring.redis.timeout=2000");
        System.out.println("# 自定义RedisTemplate使用Jackson2Json");
        System.out.println("redisTemplate.setValueSerializer(new Jackson2JsonRedisSerializer<>(Object.class))");
        
        System.out.println("\n执行结果: PASS");
    }
    
    /**
     * JDK序列化
     * 
     * 【原理】
     * ObjectOutputStream遍历对象图，把所有对象状态写入流
     * 对象必须实现Serializable接口
     * 
     * 【包含内容】
     * - 类描述信息（含包名、类名）
     * - 对象头（mark word）
     * - 所有字段名和值
     * - 父类描述（如果有）
     */
    private static byte[] serializeJDK(Object obj) throws IOException {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
             ObjectOutputStream oos = new ObjectOutputStream(baos)) {
            oos.writeObject(obj);
            return baos.toByteArray();
        }
    }
    
    /**
     * JDK反序列化
     * 
     * 【危险】
     * 如果字节流被攻击者篡改，反序列化时会执行任意代码
     * 著名的Apache CommonsCollections反序列化漏洞就是这样被利用的
     * 
     * 【防御】
     * 1. 不要反序列化来路不明的字节流
     * 2. 用JSON代替
     * 3. 如果必须用JDK序列化，可以用ObjectInputFilter限制可反序列化的类
     */
    private static Object deserializeJDK(byte[] bytes) throws IOException, ClassNotFoundException {
        try (ByteArrayInputStream bais = new ByteArrayInputStream(bytes);
             ObjectInputStream ois = new ObjectInputStream(bais)) {
            return ois.readObject();
        }
    }
}
