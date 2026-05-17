package com.example.aitest.service;

import com.example.aitest.entity.DocumentChunkEntity;
import com.example.aitest.mapper.DocumentChunkMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * RAG 检索服务 - 语义检索 + Rerank
 * 从向量库中检索最相关的文档片段
 */
@Slf4j
@Service
public class RagSearchService {

    private final StockDataService stockDataService;
    private final DocumentChunkMapper documentChunkMapper;

    public RagSearchService(StockDataService stockDataService, DocumentChunkMapper documentChunkMapper) {
        this.stockDataService = stockDataService;
        this.documentChunkMapper = documentChunkMapper;
    }

    /**
     * 语义检索 - 从知识库中检索相关文档
     *
     * @param query 查询文本
     * @param topK 返回前K个结果
     * @return 相关文档片段列表
     */
    public List<DocumentChunkEntity> search(String query, int topK) {
        try {
            log.info("╔═══════════════════════════════════════════════════════════════");
            log.info("║ [RagSearchService] 开始语义检索");
            log.info("║ 查询: {}", query);
            log.info("║ TopK: {}", topK);
            log.info("╚═══════════════════════════════════════════════════════════════");

            // Step 1: 对查询进行 Embedding
            log.info("  → [Step 1] 对查询进行 Embedding");
            String queryEmbedding = getQueryEmbedding(query);
            log.info("  ✓ 查询向量化成功");

            // Step 2: 向量检索（PostgreSQL pgvector）
            log.info("  → [Step 2] 向量检索（从 PostgreSQL 检索）");
            List<DocumentChunkEntity> candidates = documentChunkMapper.searchByVector(queryEmbedding, topK * 2);
            log.info("  ✓ 检索到 {} 个候选文档", candidates != null ? candidates.size() : 0);

            if (candidates == null || candidates.isEmpty()) {
                log.warn("  ⚠ 未找到相关文档");
                return new ArrayList<>();
            }

            // Step 3: Rerank 重排序（可选，提高精度）
            log.info("  → [Step 3] Rerank 重排序");
            List<DocumentChunkEntity> reranked = rerank(query, candidates, topK);
            log.info("  ✓ 重排序完成，返回 {} 个结果", reranked.size());

            log.info("╔═══════════════════════════════════════════════════════════════");
            log.info("║ [RagSearchService] 语义检索完成");
            log.info("║ 返回结果数: {}", reranked.size());
            log.info("╚═══════════════════════════════════════════════════════════════");

            return reranked;
        } catch (Exception e) {
            log.error("╔═══════════════════════════════════════════════════════════════");
            log.error("║ [RagSearchService] 检索异常");
            log.error("║ 错误: {}", e.getMessage());
            log.error("╚═══════════════════════════════════════════════════════════════");
            throw new RuntimeException("RAG 检索失败: " + e.getMessage());
        }
    }

    /**
     * 对查询进行 Embedding
     * TODO: 调用 Python 微服务获取真实向量
     */
    private String getQueryEmbedding(String query) {
        // 暂时返回 Mock 向量
        List<Double> mockVector = new ArrayList<>();
        for (int i = 0; i < 1536; i++) {
            mockVector.add(Math.random());
        }

        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < mockVector.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(String.format("%.6f", mockVector.get(i)));
        }
        sb.append("]");

        return sb.toString();
    }

    /**
     * Rerank 重排序
     * 当前简单实现：按相似度排序后取 topK
     */
    private List<DocumentChunkEntity> rerank(String query, List<DocumentChunkEntity> candidates, int topK) {
        return candidates.stream()
                .limit(topK)
                .collect(Collectors.toList());
    }
}
