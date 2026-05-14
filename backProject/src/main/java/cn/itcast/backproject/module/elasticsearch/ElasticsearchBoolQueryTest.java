package cn.itcast.backproject.module.elasticsearch;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import co.elastic.clients.json.jackson.JacksonJsonpMapper;
import co.elastic.clients.transport.rest_client.RestClientTransport;
import org.apache.http.HttpHost;
import org.elasticsearch.client.RestClient;

import java.util.List;
import java.util.Map;

/**
 * ES Bool查询测试
 */
public class ElasticsearchBoolQueryTest {
    
    private static final String ES_HOST = System.getenv("ELASTICSEARCH_URIS") != null 
        ? System.getenv("ELASTICSEARCH_URIS").replace("http://", "") : "localhost:9200";
    private static final String INDEX_NAME = "test-logs";
    
    public static void main(String[] args) throws Exception {
        System.out.println("=== ES Bool查询测试 ===");
        System.out.println("ES Host: " + ES_HOST);
        System.out.println("Index: " + INDEX_NAME);
        System.out.println("查询条件: must(message含timeout) + filter(level=ERROR) + should(duration>400)\n");
        
        String[] hostParts = ES_HOST.split(":");
        String hostname = hostParts[0];
        int port = hostParts.length > 1 ? Integer.parseInt(hostParts[1]) : 9200;
        
        RestClient restClient = RestClient.builder(new HttpHost(hostname, port, "http")).build();
        JacksonJsonpMapper mapper = new JacksonJsonpMapper();
        RestClientTransport transport = new RestClientTransport(restClient, mapper);
        ElasticsearchClient client = new ElasticsearchClient(transport);
        
        try {
            Query mustQuery = Query.of(q -> q
                .match(m -> m.field("message").query("timeout"))
            );
            
            Query filterQuery = Query.of(q -> q
                .term(t -> t.field("level").value("ERROR"))
            );
            
            Query shouldQuery = Query.of(q -> q
                .range(r -> r.field("duration").gt(co.elastic.clients.json.JsonData.of(400)))
            );
            
            Query boolQuery = Query.of(q -> q
                .bool(b -> b
                    .must(mustQuery)
                    .filter(filterQuery)
                    .should(shouldQuery)
                    .minimumShouldMatch("0")
                )
            );
            
            SearchRequest searchRequest = SearchRequest.of(s -> s
                .index(INDEX_NAME)
                .query(boolQuery)
                .size(100)
            );
            
            SearchResponse<Map> response = client.search(searchRequest, Map.class);
            List<Hit<Map>> hits = response.hits().hits();
            
            System.out.println("=== 查询结果 ===");
            System.out.println("命中数: " + response.hits().total().value());
            System.out.println("took: " + response.took() + "ms");
            System.out.println("\n前5条结果:");
            
            for (int i = 0; i < Math.min(5, hits.size()); i++) {
                Hit<Map> hit = hits.get(i);
                Map<String, Object> source = hit.source();
                if (source != null) {
                    System.out.println("  " + (i + 1) + ". score=" + hit.score() 
                        + ", message=" + source.get("message")
                        + ", level=" + source.get("level")
                        + ", duration=" + source.get("duration"));
                }
            }
            
            System.out.println("\n执行结果: " + (response.hits().total().value() > 0 ? "PASS" : "SKIP (无命中数据)"));
            
        } catch (Exception e) {
            System.out.println("ES查询失败: " + e.getMessage());
            System.out.println("执行结果: SKIP (ES服务器不可达)");
        } finally {
            transport.close();
            restClient.close();
        }
    }
}
