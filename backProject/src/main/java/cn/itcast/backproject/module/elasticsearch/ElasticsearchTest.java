package cn.itcast.backproject.module.elasticsearch;

/**
 * Elasticsearch模块测试类
 * 
 * 功能点：
 * 1. 批量索引：BulkProcessor写入5万条随机日志（flushInterval=5s，bulkActions=1000），打印总耗时及吞吐量
 * 2. Bool查询：must匹配message含"timeout"，filter限定level=ERROR，should提升duration>400的文档
 * 3. Range聚合：按duration每100ms分桶，输出各桶文档数
 * 4. 深分页对比：执行from=5000,size=100与searchAfter，打印各自took耗时及_shards.failed
 */
public class ElasticsearchTest {
    
    public static void main(String[] args) {
        System.out.println("=== Elasticsearch模块测试 ===");
        System.out.println("1. BulkIndexTest - 批量索引测试（5万条）");
        System.out.println("2. BoolQueryTest - Bool查询测试");
        System.out.println("3. RangeAggregationTest - Range聚合测试");
        System.out.println("4. DeepPaginationTest - 深分页对比测试");
        System.out.println("\n注意: 需要配置ES服务器地址（通过环境变量或配置文件）");
    }
}
