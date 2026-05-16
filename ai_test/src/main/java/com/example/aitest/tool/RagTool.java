package com.example.aitest.tool;

import com.example.aitest.rag.VectorStoreService;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Function;

/**
 * RAG检索工具 - 从向量知识库中检索相关文档片段
 * 通过 Spring AI Function Calling 机制注册，让大模型能自动调用
 */
@Component
public class RagTool {

    private final VectorStoreService vectorStoreService;

    public RagTool(VectorStoreService vectorStoreService) {
        this.vectorStoreService = vectorStoreService;
    }

    public record SearchRequest(String query) {}
    public record SearchReportsRequest(String stockCode) {}

    /**
     * 语义检索相关文档
     */
    public Function<SearchRequest, String> search() {
        return request -> {
            List<String> results = vectorStoreService.search(request.query(), 3);
            if (results.isEmpty()) {
                return String.format("检索到与【%s】相关的文档片段：暂无数据，请先上传研报文档。", request.query());
            }
            StringBuilder sb = new StringBuilder();
            sb.append(String.format("检索到与【%s】相关的 %d 条文档片段：\n", request.query(), results.size()));
            for (int i = 0; i < results.size(); i++) {
                sb.append(String.format("%d. %s\n", i + 1, results.get(i)));
            }
            return sb.toString();
        };
    }

    /**
     * 检索研报
     */
    public Function<SearchReportsRequest, String> searchReports() {
        return request -> {
            List<String> results = vectorStoreService.search(request.stockCode(), 3);
            if (results.isEmpty()) {
                return String.format("关于 %s 的研报：暂无数据，请先上传研报文档。", request.stockCode());
            }
            StringBuilder sb = new StringBuilder();
            sb.append(String.format("关于 %s 的研报摘要：\n", request.stockCode()));
            for (int i = 0; i < results.size(); i++) {
                sb.append(String.format("%d. %s\n", i + 1, results.get(i)));
            }
            return sb.toString();
        };
    }
}
