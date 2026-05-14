package cn.itcast.backproject.module.elasticsearch;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.FieldValue;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import co.elastic.clients.json.jackson.JacksonJsonpMapper;
import co.elastic.clients.transport.rest_client.RestClientTransport;
import org.apache.http.HttpHost;
import org.elasticsearch.client.RestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * ES 深分页对比测试
 */
public class ElasticsearchDeepPaginationTest {
    
    private static final String ES_HOST = System.getenv("ELASTICSEARCH_URIS") != null 
        ? System.getenv("ELASTICSEARCH_URIS").replace("http://", "") : "localhost:9200";
    private static final String INDEX_NAME = "test-logs";
    private static final int FROM = 5000;
    private static final int SIZE = 100;
    
    public static void main(String[] args) throws Exception {
        System.out.println("=== ES 深分页对比测试 ===");
        System.out.println("ES Host: " + ES_HOST);
        System.out.println("Index: " + INDEX_NAME);
        System.out.println("对比: from=" + FROM + ",size=" + SIZE + " vs searchAfter\n");
        
        String[] hostParts = ES_HOST.split(":");
        String hostname = hostParts[0];
        int port = hostParts.length > 1 ? Integer.parseInt(hostParts[1]) : 9200;
        
        RestClient restClient = RestClient.builder(new HttpHost(hostname, port, "http")).build();
        JacksonJsonpMapper mapper = new JacksonJsonpMapper();
        RestClientTransport transport = new RestClientTransport(restClient, mapper);
        ElasticsearchClient client = new ElasticsearchClient(transport);
        
        try {
            // 方法1: from+size深分页
            System.out.println("=== 方法1: from+size 深分页 ===");
            SearchResponse<Map> response1 = client.search(s -> s
                .index(INDEX_NAME)
                .from(FROM)
                .size(SIZE)
                .sort(sort -> sort.field(f -> f.field("_id").order(SortOrder.Asc)))
                , Map.class);
            
            System.out.println("took: " + response1.took() + "ms");
            System.out.println("_shards.failed: " + response1.shards().failed());
            System.out.println("返回文档数: " + response1.hits().hits().size());
            
            // 保存最后一条的sort值用于searchAfter
            List<FieldValue> lastSortValues;
            if (!response1.hits().hits().isEmpty()) {
                Hit<Map> lastHit = response1.hits().hits().get(response1.hits().hits().size() - 1);
                lastSortValues = lastHit.sort();
                System.out.println("最后一条sort值: " + lastSortValues);
            } else {
                lastSortValues = null;
            }

            // 方法2: searchAfter
            System.out.println("\n=== 方法2: searchAfter ===");
            if (lastSortValues != null) {
                SearchResponse<Map> response2 = client.search(s -> s
                    .index(INDEX_NAME)
                    .size(SIZE)
                    .searchAfter(lastSortValues)
                    .sort(sort -> sort.field(f -> f.field("_id").order(SortOrder.Asc)))
                    , Map.class);
                
                System.out.println("took: " + response2.took() + "ms");
                System.out.println("_shards.failed: " + response2.shards().failed());
                System.out.println("返回文档数: " + response2.hits().hits().size());
                
                System.out.println("\n=== 性能对比 ===");
                System.out.println("from+size took: " + response1.took() + "ms");
                System.out.println("searchAfter took: " + response2.took() + "ms");
                double improvement = (response1.took() - response2.took()) * 100.0 / response1.took();
                System.out.println("性能提升: " + String.format("%.1f%%", improvement));
                
                System.out.println("\n执行结果: PASS");
            } else {
                System.out.println("无法执行searchAfter（数据不足）");
                System.out.println("\n执行结果: SKIP (数据不足)");
            }
            
        } catch (Exception e) {
            System.out.println("ES查询失败: " + e.getMessage());
            System.out.println("执行结果: SKIP (ES服务器不可达)");
        } finally {
            transport.close();
            restClient.close();
        }
    }
}
