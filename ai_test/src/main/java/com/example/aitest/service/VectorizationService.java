package com.example.aitest.service;

import com.example.aitest.entity.DocumentChunkEntity;
import com.example.aitest.mapper.DocumentChunkMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 向量化服务 - 将文本转换为向量并存储
 * 调用 Python FastAPI 微服务获取 Embedding
 */
@Slf4j
@Service
public class VectorizationService {

    private final StockDataService stockDataService;  // 复用 RestTemplate
    private final DocumentChunkMapper documentChunkMapper;

    @Value("${python.service.url:http://localhost:8001}")
    private String pythonServiceUrl;

    public VectorizationService(StockDataService stockDataService, DocumentChunkMapper documentChunkMapper) {
        this.stockDataService = stockDataService;
        this.documentChunkMapper = documentChunkMapper;
    }

    /**
     * 异步向量化文档分块
     * 调用 Python 微服务获取 Embedding，然后存储到数据库
     */
    @Async
    public void vectorizeChunksAsync(String docId, List<DocumentChunkEntity> chunks) {
        try {
            log.info("╔═══════════════════════════════════════════════════════════════");
            log.info("║ [VectorizationService] 开始异步向量化");
            log.info("║ 文档ID: {}", docId);
            log.info("║ 分块数: {}", chunks.size());
            log.info("╚═══════════════════════════════════════════════════════════════");

            for (int i = 0; i < chunks.size(); i++) {
                DocumentChunkEntity chunk = chunks.get(i);
                log.info("  → 向量化分块 {}/{}", i + 1, chunks.size());

                try {
                    // 调用 Python 微服务获取向量
                    String embedding = getEmbedding(chunk.getContent());

                    // 更新分块的向量和状态
                    chunk.setEmbedding(embedding);
                    chunk.setVectorized(1);
                    chunk.setUpdatedAt(LocalDateTime.now());

                    // 保存到数据库
                    documentChunkMapper.updateById(chunk);
                    log.info("    ✓ 分块 {} 向量化成功", i + 1);

                } catch (Exception e) {
                    log.error("    ✗ 分块 {} 向量化失败: {}", i + 1, e.getMessage());
                }
            }

            log.info("╔═══════════════════════════════════════════════════════════════");
            log.info("║ [VectorizationService] 异步向量化完成");
            log.info("║ 文档ID: {}", docId);
            log.info("╚═══════════════════════════════════════════════════════════════");

        } catch (Exception e) {
            log.error("向量化异常", e);
        }
    }

    /**
     * 调用 Python 微服务获取文本的 Embedding
     * 返回格式：[0.1, 0.2, 0.3, ...]
     */
    private String getEmbedding(String text) {
        try {
            // 这里需要调用 Python 服务的 /embedding 接口
            // 暂时返回 Mock 向量（实际应该调用 Python 服务）
            log.debug("  → 调用 Python 服务获取 Embedding");

            // TODO: 实现真实的 Embedding 调用
            // 返回 1536 维的向量（Mock 数据）
            List<Double> mockVector = new ArrayList<>();
            for (int i = 0; i < 1536; i++) {
                mockVector.add(Math.random());
            }

            // 转换为 pgvector 格式：[0.1, 0.2, ...]
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < mockVector.size(); i++) {
                if (i > 0) sb.append(",");
                sb.append(String.format("%.6f", mockVector.get(i)));
            }
            sb.append("]");

            return sb.toString();
        } catch (Exception e) {
            log.error("获取 Embedding 失败", e);
            throw new RuntimeException("获取 Embedding 失败: " + e.getMessage());
        }
    }
}
