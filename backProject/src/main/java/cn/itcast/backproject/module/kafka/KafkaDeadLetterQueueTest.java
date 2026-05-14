package cn.itcast.backproject.module.kafka;

import org.apache.kafka.clients.consumer.*;
import org.apache.kafka.clients.producer.*;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 死信队列测试
 * 消费时抛出异常，重试3次后自动将原始消息发送至topic-dlq
 */
public class KafkaDeadLetterQueueTest {
    
    private static final String BOOTSTRAP_SERVERS = System.getenv("KAFKA_BOOTSTRAP_SERVERS") != null 
        ? System.getenv("KAFKA_BOOTSTRAP_SERVERS") : "localhost:9092";
    private static final String TOPIC = System.getenv("KAFKA_TOPIC_TEST") != null 
        ? System.getenv("KAFKA_TOPIC_TEST") : "test-topic";
    private static final String DLQ_TOPIC = System.getenv("KAFKA_TOPIC_DLQ") != null 
        ? System.getenv("KAFKA_TOPIC_DLQ") : "test-topic-dlq";
    private static final int MAX_RETRIES = 3;
    
    public static void main(String[] args) {
        System.out.println("=== 死信队列测试 ===");
        System.out.println("Topic: " + TOPIC);
        System.out.println("DLQ Topic: " + DLQ_TOPIC);
        System.out.println("最大重试次数: " + MAX_RETRIES + "\n");
        
        // 创建生产者（用于发送DLQ消息）
        Properties producerProps = new Properties();
        producerProps.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, BOOTSTRAP_SERVERS);
        producerProps.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        producerProps.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        producerProps.put(ProducerConfig.ACKS_CONFIG, "all");
        KafkaProducer<String, String> producer = new KafkaProducer<>(producerProps);
        
        // 创建消费者
        Properties consumerProps = new Properties();
        consumerProps.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, BOOTSTRAP_SERVERS);
        consumerProps.put(ConsumerConfig.GROUP_ID_CONFIG, "dlq-test-group");
        consumerProps.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        consumerProps.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        consumerProps.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        consumerProps.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
        
        KafkaConsumer<String, String> consumer = new KafkaConsumer<>(consumerProps);
        consumer.subscribe(Collections.singletonList(TOPIC));
        
        AtomicInteger dlqSentCount = new AtomicInteger(0);
        
        System.out.println("开始消费（部分消息会失败并发送至DLQ）...\n");
        
        try {
            int messageCount = 0;
            while (messageCount < 20) {
                ConsumerRecords<String, String> records = consumer.poll(Duration.ofSeconds(1));
                
                for (ConsumerRecord<String, String> record : records) {
                    messageCount++;
                    int retryCount = 0;
                    boolean success = false;
                    
                    while (retryCount < MAX_RETRIES && !success) {
                        try {
                            // 模拟业务处理：id为7的倍数时抛出异常
                            int id = Integer.parseInt(record.value().split("-")[1]);
                            if (id % 7 == 0) {
                                throw new RuntimeException("业务处理失败: id=" + id);
                            }
                            success = true;
                        } catch (Exception e) {
                            retryCount++;
                            if (retryCount >= MAX_RETRIES) {
                                // 发送至DLQ
                                ProducerRecord<String, String> dlqRecord = new ProducerRecord<>(
                                    DLQ_TOPIC, 
                                    record.key(), 
                                    "原始消息: " + record.value() + " | 错误: " + e.getMessage() + " | 重试次数: " + retryCount
                                );
                                producer.send(dlqRecord);
                                dlqSentCount.incrementAndGet();
                                System.out.println("[" + messageCount + "] 发送至DLQ: " + record.value() 
                                    + " | 重试次数: " + retryCount);
                            } else {
                                System.out.println("[" + messageCount + "] 重试: " + retryCount + "/" + MAX_RETRIES 
                                    + " | 错误: " + e.getMessage());
                            }
                        }
                    }
                    
                    if (success) {
                        System.out.println("[" + messageCount + "] 成功: " + record.value());
                    }
                }
                
                consumer.commitSync();
            }
        } finally {
            consumer.close();
            producer.flush();
            producer.close();
        }
        
        System.out.println("\n=== 测试结果 ===");
        System.out.println("发送至DLQ的消息数: " + dlqSentCount.get());
        System.out.println("执行结果: " + (dlqSentCount.get() > 0 ? "PASS" : "FAIL"));
    }
}
