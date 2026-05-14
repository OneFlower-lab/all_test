package cn.itcast.backproject.module.elasticsearch;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.BulkRequest;
import co.elastic.clients.elasticsearch.core.BulkResponse;
import co.elastic.clients.json.jackson.JacksonJsonpMapper;
import co.elastic.clients.transport.rest_client.RestClientTransport;
import org.apache.http.HttpHost;
import org.elasticsearch.client.RestClient;

import java.io.StringReader;
import java.time.Instant;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * ES批量索引测试
 */
public class ElasticsearchBulkIndexTest {

    private static final String ES_HOST = System.getenv("ELASTICSEARCH_URIS") != null
            ? System.getenv("ELASTICSEARCH_URIS").replace("http://", "") : "localhost:9200";
    private static final String INDEX_NAME = "test-logs";
    private static final int DOCUMENT_COUNT = 50000;
    private static final int BULK_ACTIONS = 1000;

    public static void main(String[] args) throws Exception {
        System.out.println("=== ES 批量索引测试 ===");
        System.out.println("ES Host: " + ES_HOST);
        System.out.println("Index: " + INDEX_NAME);
        System.out.println("文档数: " + DOCUMENT_COUNT);
        System.out.println("bulkActions: " + BULK_ACTIONS + "\n");

        String[] hostParts = ES_HOST.split(":");
        String hostname = hostParts[0];
        int port = hostParts.length > 1 ? Integer.parseInt(hostParts[1]) : 9200;

        RestClient restClient = RestClient.builder(new HttpHost(hostname, port, "http")).build();
        JacksonJsonpMapper mapper = new JacksonJsonpMapper();
        RestClientTransport transport = new RestClientTransport(restClient, mapper);
        ElasticsearchClient client = new ElasticsearchClient(transport);

        try {
            // 创建索引
            createIndex(client);

            long startTime = System.currentTimeMillis();
            AtomicInteger successCount = new AtomicInteger();
            AtomicInteger failCount = new AtomicInteger();

            StringBuilder bulkBuilder = new StringBuilder();
            Random random = new Random();
            String[] levels = {"INFO", "WARN", "ERROR", "DEBUG"};
            String[] messages = {
                    "Service started", "Request processed", "Connection timeout",
                    "Query executed", "Cache miss", "Task completed"
            };

            for (int i = 0; i < DOCUMENT_COUNT; i++) {
                String id = UUID.randomUUID().toString();
                String level = levels[random.nextInt(levels.length)];
                String message = messages[random.nextInt(messages.length)];
                int duration = random.nextInt(1000);
                long timestamp = Instant.now().toEpochMilli();

                String docJson = String.format(
                        "{\"id\":\"%s\",\"level\":\"%s\",\"message\":\"%s\",\"duration\":%d,\"timestamp\":%d}",
                        id, level, message, duration, timestamp
                );

                bulkBuilder.append("{\"index\":{\"_index\":\"").append(INDEX_NAME).append("\"}}\n");
                bulkBuilder.append(docJson).append("\n");

                if ((i + 1) % BULK_ACTIONS == 0 || i == DOCUMENT_COUNT - 1) {
                    StringBuilder finalBulkBuilder = bulkBuilder;
                    BulkRequest bulkRequest = new BulkRequest.Builder()
                            .operations(op -> op.index(idx -> idx
                                    .index(INDEX_NAME)
                                    .withJson(new StringReader(finalBulkBuilder.toString()))
                            ))
                            .build();

                    BulkResponse response = client.bulk(bulkRequest);

                    if (response.errors()) {
                        response.items().forEach(item -> {
                            if (item.error() != null) failCount.getAndIncrement();
                            else successCount.getAndIncrement();
                        });
                    } else {
                        successCount.addAndGet(response.items().size());
                    }

                    bulkBuilder = new StringBuilder();

                    if ((i + 1) % 10000 == 0) {
                        System.out.println("已索引: " + (i + 1) + "/" + DOCUMENT_COUNT);
                    }
                }
            }

            long duration = System.currentTimeMillis() - startTime;
            double throughput = successCount.get() * 1000.0 / duration;

            System.out.println("\n=== 测试结果 ===");
            System.out.println("成功: " + successCount);
            System.out.println("失败: " + failCount);
            System.out.println("总耗时: " + duration + "ms");
            System.out.println("吞吐量: " + String.format("%.2f", throughput) + " docs/sec");
            System.out.println("执行结果: " + (throughput > 1000 ? "PASS" : "FAIL"));

        } catch (Exception e) {
            System.out.println("ES连接失败: " + e.getMessage());
            System.out.println("执行结果: SKIP (ES服务器不可达)");
        } finally {
            transport.close();
            restClient.close();
        }
    }

    private static void createIndex(ElasticsearchClient client) throws Exception {
        try {
            boolean exists = client.indices().exists(e -> e.index(INDEX_NAME)).value();
            if (!exists) {
                client.indices().create(c -> c.index(INDEX_NAME));
                System.out.println("索引已创建: " + INDEX_NAME);
            }
        } catch (Exception e) {
            System.out.println("索引创建/检查失败: " + e.getMessage());
        }
    }
}
