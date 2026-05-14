package cn.itcast.backproject.module.kafka;

/**
 * Kafka模块测试类
 * 
 * 功能点：
 * 1. 生产者：发送10万条消息，key为user_id%分区数，acks=all，回调打印失败的消息偏移量
 * 2. 消费者：手动提交偏移量，实现ConsumerRebalanceListener，分区撤销时打印未提交的偏移量范围
 * 3. 死信队列：消费时抛出异常，重试3次后自动将原始消息发送至topic-dlq，并打印重试次数
 * 4. 压测：打印吞吐量(records/sec)和p99延迟（基于回调时间戳）
 */
public class KafkaTest {
    
    public static void main(String[] args) {
        System.out.println("=== Kafka模块测试 ===");
        System.out.println("1. ProducerTest - 生产者测试（10万条消息）");
        System.out.println("2. ConsumerTest - 消费者测试（手动提交+RebalanceListener）");
        System.out.println("3. DeadLetterQueueTest - 死信队列测试");
        System.out.println("4. ThroughputTest - 压测（吞吐量+p99延迟）");
        System.out.println("\n注意: 需要配置Kafka服务器地址（通过环境变量或配置文件）");
    }
}
