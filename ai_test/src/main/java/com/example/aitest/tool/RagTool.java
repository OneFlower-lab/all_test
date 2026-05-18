package com.example.aitest.tool;

import com.example.aitest.entity.DocumentChunkEntity;
import com.example.aitest.service.RagSearchService;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Function;

/**
 * RAG检索工具 - 从向量知识库中检索相关文档片段
 * 通过 Spring AI Function Calling 机制注册，让大模型能自动调用
 */
@Component
public class RagTool {

    private final RagSearchService ragSearchService;

    public RagTool(RagSearchService ragSearchService) {
        this.ragSearchService = ragSearchService;
    }

    public record SearchRequest(String query) {}
    public record SearchReportsRequest(String stockCode) {}

    /**
     * 语义检索相关文档
     */
    public Function<SearchRequest, String> search() {
        return request -> {
            List<DocumentChunkEntity> results = ragSearchService.search(request.query(), 3);
            if (results.isEmpty()) {
                return String.format("检索到与【%s】相关的文档片段：暂无数据，请先上传研报文档。", request.query());
            }
            return formatResults(request.query(), results);
        };
    }

    /**
     * 检索研报
     */
    public Function<SearchReportsRequest, String> searchReports() {
        return request -> {
            List<DocumentChunkEntity> results = ragSearchService.search(request.stockCode(), 3);
            if (results.isEmpty()) {
                return String.format("关于 %s 的研报：暂无数据，请先上传研报文档。", request.stockCode());
            }
            return formatResults(request.stockCode(), results);
        };
    }

    private String formatResults(String query, List<DocumentChunkEntity> results) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("【知识库检索结果】查询：%s，共找到 %d 条相关文档片段：\n", query, results.size()));
        for (int i = 0; i < results.size(); i++) {
            DocumentChunkEntity result = results.get(i);
            sb.append(String.format("\n%d. 文档ID：%s\n", i + 1, result.getDocId()));
            if (result.getSimilarity() != null) {
                sb.append(String.format("   向量距离：%.4f\n", result.getSimilarity()));
            }
            sb.append("   内容片段：").append(result.getContent()).append("\n");
        }
        return sb.toString();
    }
}
