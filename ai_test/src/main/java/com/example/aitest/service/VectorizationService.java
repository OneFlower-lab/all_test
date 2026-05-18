package com.example.aitest.service;

import com.example.aitest.entity.DocumentChunkEntity;
import com.example.aitest.mapper.DocumentChunkMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 向量化服务 - 将文本转换为向量并存储
 * 使用 Spring AI 的 EmbeddingModel 生成向量
 */
@Slf4j
@Service
public class VectorizationService {

    private final EmbeddingModel embeddingModel;
    private final DocumentChunkMapper documentChunkMapper;

    public VectorizationService(EmbeddingModel embeddingModel, DocumentChunkMapper documentChunkMapper) {
        this.embeddingModel = embeddingModel;
        this.documentChunkMapper = documentChunkMapper;
    }

    /**
     * 异步向量化文档分块
     * 使用 Spring AI EmbeddingModel 生成向量，然后存储到数据库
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
                    // 使用 Spring AI EmbeddingModel 生成向量
                    float[] embedding = embeddingModel.embed(chunk.getContent());
                    String embeddingStr = convertToVectorFormat(embedding);

                    // 保存到数据库，pgvector 字段需要在 SQL 中显式转换为 vector 类型
                    documentChunkMapper.updateEmbedding(chunk.getId(), embeddingStr);
                    log.info("    ✓ 分块 {} 向量化成功 (维度: {})", i + 1, embedding.length);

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
     * 将向量数组转换为 pgvector 格式
     * 输入：[0.1f, 0.2f, 0.3f, ...]
     * 输出："[0.1,0.2,0.3,...]"
     */
    private String convertToVectorFormat(float[] embedding) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < embedding.length; i++) {
            if (i > 0) sb.append(",");
            sb.append(String.format("%.6f", embedding[i]));
        }
        sb.append("]");
        return sb.toString();
    }
}
