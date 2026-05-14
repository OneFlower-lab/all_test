package cn.itcast.backproject.module.kafka;

import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;

import java.util.Collections;
import java.util.Properties;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Kafka生产者测试
 * 发送10万条消息，key为user_id%分区数，acks=all
 */
public class KafkaProducerTest {

    private static final String BOOTSTRAP_SERVERS = System.getenv("KAFKA_BOOTSTRAP_SERVERS") != null
            ? System.getenv("KAFKA_BOOTSTRAP_SERVERS") : "localhost:9092";
    private static final String TOPIC = System.getenv("KAFKA_TOPIC_TEST") != null
            ? System.getenv("KAFKA_TOPIC_TEST") : "test-topic";
    private static final int MESSAGE_COUNT = 100000;
    private static final int PARTITION_COUNT = 6;

    public static void main(String[] args) throws Exception {
        System.out.println("=== Kafka 生产者测试 ===");
        System.out.println("Bootstrap Servers: " + BOOTSTRAP_SERVERS);
        System.out.println("Topic: " + TOPIC);
        System.out.println("消息数量: " + MESSAGE_COUNT);
        System.out.println("分区数: " + PARTITION_COUNT + "\n");

        Properties props = new Properties();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, BOOTSTRAP_SERVERS);
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        props.put(ProducerConfig.ACKS_CONFIG, "all");
        props.put(ProducerConfig.RETRIES_CONFIG, 3);
        props.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, true);
        props.put(ProducerConfig.MAX_IN_FLIGHT_REQUESTS_PER_CONNECTION, 5);

        KafkaProducer<String, String> producer = new KafkaProducer<>(props);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);
        AtomicInteger sendCount = new AtomicInteger(0);
        ConcurrentLinkedQueue<Long> latencies = new ConcurrentLinkedQueue<>();

        long startTime = System.currentTimeMillis();

        // 发送消息
        for (int i = 0; i < MESSAGE_COUNT; i++) {
            final int messageId = i;
            String key = String.valueOf(messageId % PARTITION_COUNT);
            String value = "message-" + messageId + "-user-" + (messageId % 1000);

            long sendTime = System.currentTimeMillis();

            producer.send(new ProducerRecord<>(TOPIC, key, value), (metadata, exception) -> {
                if (exception != null) {
                    failCount.incrementAndGet();
                    System.err.println("发送失败: " + messageId + ", error: " + exception.getMessage());
                } else {
                    long latency = System.currentTimeMillis() - sendTime;
                    latencies.add(latency);
                    int count = successCount.incrementAndGet();
                    if (count % 10000 == 0) {
                        System.out.println("[" + count + "] 偏移量: " + metadata.offset()
                                + ", 分区: " + metadata.partition() + ", 延迟: " + latency + "ms");
                    }
                }
                sendCount.incrementAndGet();
            });
        }

        // 等待所有消息发送完成
        producer.flush();
        producer.close();

        long duration = System.currentTimeMillis() - startTime;

        // 计算统计
        long totalSuccess = successCount.get();
        long totalFail = failCount.get();
        double throughput = totalSuccess * 1000.0 / duration;

        // 计算p99延迟
        java.util.List<Long> sortedLatencies = new java.util.ArrayList<>(latencies);
        Collections.sort(sortedLatencies);
        int p99Index = (int) Math.ceil(sortedLatencies.size() * 0.99) - 1;
        long p99Latency = sortedLatencies.size() > 0 ? sortedLatencies.get(Math.max(0, p99Index)) : 0;

        System.out.println("\n=== 测试结果 ===");
        System.out.println("总发送: " + sendCount.get());
        System.out.println("成功: " + totalSuccess);
        System.out.println("失败: " + totalFail);
        System.out.println("总耗时: " + duration + "ms");
        System.out.println("吞吐量: " + String.format("%.2f", throughput) + " records/sec");
        System.out.println("P99延迟: " + p99Latency + "ms");
        System.out.println("执行结果: " + (throughput > 8000 ? "PASS" : "FAIL (吞吐量需>8000/s)"));
    }
}
