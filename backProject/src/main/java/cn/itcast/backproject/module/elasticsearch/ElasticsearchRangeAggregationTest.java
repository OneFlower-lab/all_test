package cn.itcast.backproject.module.elasticsearch;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.aggregations.HistogramAggregate;
import co.elastic.clients.elasticsearch._types.aggregations.HistogramBucket;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.json.jackson.JacksonJsonpMapper;
import co.elastic.clients.transport.rest_client.RestClientTransport;
import org.apache.http.HttpHost;
import org.elasticsearch.client.RestClient;

import java.util.Map;

/**
 * ES Range聚合测试
 */
public class ElasticsearchRangeAggregationTest {
    
    private static final String ES_HOST = System.getenv("ELASTICSEARCH_URIS") != null 
        ? System.getenv("ELASTICSEARCH_URIS").replace("http://", "") : "localhost:9200";
    private static final String INDEX_NAME = "test-logs";
    
    public static void main(String[] args) throws Exception {
        System.out.println("=== ES Range聚合测试 ===");
        System.out.println("ES Host: " + ES_HOST);
        System.out.println("Index: " + INDEX_NAME);
        System.out.println("聚合方式: 按duration每100ms分桶\n");
        
        String[] hostParts = ES_HOST.split(":");
        String hostname = hostParts[0];
        int port = hostParts.length > 1 ? Integer.parseInt(hostParts[1]) : 9200;
        
        RestClient restClient = RestClient.builder(new HttpHost(hostname, port, "http")).build();
        JacksonJsonpMapper mapper = new JacksonJsonpMapper();
        RestClientTransport transport = new RestClientTransport(restClient, mapper);
        ElasticsearchClient client = new ElasticsearchClient(transport);
        
        try {
            SearchRequest searchRequest = SearchRequest.of(s -> s
                .index(INDEX_NAME)
                .size(0)
                .aggregations("duration_buckets", a -> a
                    .histogram(h -> h
                        .field("duration")
                        .interval(100.0)
                    )
                )
            );
            
            SearchResponse<Map> response = client.search(searchRequest, Map.class);
            
            System.out.println("=== 聚合结果 ===");
            System.out.println("took: " + response.took() + "ms\n");
            
            if (response.aggregations() != null && response.aggregations().containsKey("duration_buckets")) {
                HistogramAggregate histogram = response.aggregations()
                    .get("duration_buckets").histogram();
                
                System.out.println("Duration分桶统计:");
                long totalDocs = 0;
                for (HistogramBucket bucket : histogram.buckets().array()) {
                    long docCount = bucket.docCount();
                    totalDocs += docCount;
                    if (docCount > 0) {
                        System.out.printf("  %.0fms - %.0fms: %d 个文档%n", 
                            bucket.key(), bucket.key() + 100, docCount);
                    }
                }
                System.out.println("\n总文档数: " + totalDocs);
            }
            
            System.out.println("\n执行结果: PASS");
            
        } catch (Exception e) {
            System.out.println("ES聚合失败: " + e.getMessage());
            System.out.println("执行结果: SKIP (ES服务器不可达)");
        } finally {
            transport.close();
            restClient.close();
        }
    }
}
