package cn.itcast.backproject.module.kafka;

import org.apache.kafka.clients.consumer.*;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Kafka消费者测试
 * 手动提交偏移量，实现ConsumerRebalanceListener
 */
public class KafkaConsumerTest {
    
    private static final String BOOTSTRAP_SERVERS = System.getenv("KAFKA_BOOTSTRAP_SERVERS") != null 
        ? System.getenv("KAFKA_BOOTSTRAP_SERVERS") : "localhost:9092";
    private static final String TOPIC = System.getenv("KAFKA_TOPIC_TEST") != null 
        ? System.getenv("KAFKA_TOPIC_TEST") : "test-topic";
    private static final String GROUP_ID = "test-consumer-group";
    
    public static void main(String[] args) {
        System.out.println("=== Kafka 消费者测试 ===");
        System.out.println("Bootstrap Servers: " + BOOTSTRAP_SERVERS);
        System.out.println("Topic: " + TOPIC);
        System.out.println("Group ID: " + GROUP_ID);
        System.out.println("手动提交偏移量 + RebalanceListener\n");
        
        Properties props = new Properties();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, BOOTSTRAP_SERVERS);
        props.put(ConsumerConfig.GROUP_ID_CONFIG, GROUP_ID);
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false); // 手动提交
        
        KafkaConsumer<String, String> consumer = new KafkaConsumer<>(props);
        AtomicInteger consumedCount = new AtomicInteger(0);
        Map<TopicPartition, OffsetAndMetadata> pendingOffsets = new HashMap<>();
        
        // Rebalance监听器
        consumer.subscribe(Collections.singletonList(TOPIC), new ConsumerRebalanceListener() {
            @Override
            public void onPartitionsRevoked(Collection<TopicPartition> partitions) {
                System.out.println("\n=== 分区撤销 ===");
                for (TopicPartition partition : partitions) {
                    OffsetAndMetadata offset = pendingOffsets.get(partition);
                    if (offset != null) {
                        System.out.println("  分区 " + partition.partition() 
                            + ": 未提交偏移量范围 [" + offset.offset() + "]");
                    } else {
                        System.out.println("  分区 " + partition.partition() + ": 无待提交偏移量");
                    }
                }
                
                // 提交偏移量
                if (!pendingOffsets.isEmpty()) {
                    try {
                        consumer.commitSync(pendingOffsets);
                        System.out.println("  已提交 " + pendingOffsets.size() + " 个分区的偏移量");
                    } catch (Exception e) {
                        System.err.println("提交偏移量失败: " + e.getMessage());
                    }
                    pendingOffsets.clear();
                }
            }
            
            @Override
            public void onPartitionsAssigned(Collection<TopicPartition> partitions) {
                System.out.println("\n=== 分区分配 ===");
                for (TopicPartition partition : partitions) {
                    System.out.println("  分区 " + partition.partition() + " 已分配");
                    consumer.seek(partition, 0); // 从头开始消费
                }
            }
        });
        
        System.out.println("开始消费消息...\n");
        
        try {
            while (consumedCount.get() < 100) {
                ConsumerRecords<String, String> records = consumer.poll(Duration.ofSeconds(1));
                
                for (ConsumerRecord<String, String> record : records) {
                    consumedCount.incrementAndGet();
                    TopicPartition partition = new TopicPartition(record.topic(), record.partition());
                    
                    // 记录待提交偏移量
                    pendingOffsets.put(partition, new OffsetAndMetadata(record.offset() + 1));
                    
                    if (consumedCount.get() % 10 == 0) {
                        System.out.println("消费: topic=" + record.topic() 
                            + ", partition=" + record.partition()
                            + ", offset=" + record.offset()
                            + ", key=" + record.key()
                            + ", value=" + record.value().substring(0, Math.min(20, record.value().length())));
                    }
                }
                
                // 手动提交偏移量
                if (!pendingOffsets.isEmpty()) {
                    consumer.commitSync(pendingOffsets);
                    pendingOffsets.clear();
                }
            }
        } finally {
            consumer.close();
        }
        
        System.out.println("\n=== 测试结果 ===");
        System.out.println("消费消息数: " + consumedCount.get());
        System.out.println("执行结果: PASS");
    }
}
