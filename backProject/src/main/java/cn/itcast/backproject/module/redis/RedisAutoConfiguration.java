package cn.itcast.backproject.module.redis;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

/**
 * Redis 自动配置类
 *
 * 【序列化说明】
 * 当前使用 Jackson 2 序列化方案（企业主流做法）：
 * - GenericJackson2JsonRedisSerializer：支持任意类型的 JSON 序列化
 * - StringRedisSerializer：Key 统一使用 String 序列化
 *
 * 【注意】Spring Data Redis 4.0 已将 Jackson 2 相关序列化器标记为 @Deprecated，
 * 推荐迁移至 Jackson 3（tools.jackson 包名）。但企业目前主流仍使用 Jackson 2，
 * 因此暂时保留此方案，待 Jackson 3 生态成熟后再统一升级。
 */
@Configuration
@ConditionalOnProperty(name = "app.redis.enabled", havingValue = "true", matchIfMissing = false)
public class RedisAutoConfiguration {

    /**
     * 配置通用 RedisTemplate，使用 Jackson2Json 序列化
     *
     * 【企业最佳实践】
     * - Key 统一使用 String 序列化（可读、便于管理）
     * - Value 使用 Jackson2Json 序列化（跨语言、可读、安全）
     * - 支持 Java8 日期时间类型
     * - 启用类型信息，确保反序列化时类型正确
     */
    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);

        StringRedisSerializer stringSerializer = new StringRedisSerializer();
        template.setKeySerializer(stringSerializer);
        template.setHashKeySerializer(stringSerializer);

        GenericJackson2JsonRedisSerializer jsonSerializer = new GenericJackson2JsonRedisSerializer(
                initObjectMapper());
        template.setValueSerializer(jsonSerializer);
        template.setHashValueSerializer(jsonSerializer);

        template.afterPropertiesSet();
        return template;
    }

    /**
     * 配置 StringRedisTemplate（专门处理 String 类型 Value）
     *
     * 【适用场景】
     * - 缓存纯字符串（如 JSON 字符串、配置值、Token 等）
     * - 计数器（INCR/DECR）
     * - 分布式锁（SETNX/SET EX NX）
     * - 排行榜（ZSET）
     * - 限流（滑动窗口）
     *
     * 【优势】
     * - 无需序列化/反序列化开销
     * - 性能最优
     * - 企业中最常用
     */
    @Bean
    public StringRedisTemplate stringRedisTemplate(RedisConnectionFactory connectionFactory) {
        return new StringRedisTemplate(connectionFactory);
    }

    /**
     * 初始化 ObjectMapper（统一配置）
     */
    private ObjectMapper initObjectMapper() {
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        objectMapper.activateDefaultTyping(
                objectMapper.getPolymorphicTypeValidator(),
                ObjectMapper.DefaultTyping.NON_FINAL,
                JsonTypeInfo.As.PROPERTY
        );
        return objectMapper;
    }
}
