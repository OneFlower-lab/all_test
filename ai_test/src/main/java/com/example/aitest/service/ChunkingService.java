package com.example.aitest.service;

import com.example.aitest.entity.DocumentChunkEntity;
import com.example.aitest.entity.DocumentEntity;
import com.example.aitest.mapper.DocumentChunkMapper;
import com.example.aitest.mapper.DocumentMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 分块服务 - 将长文档分成小段落
 * 策略：按段落分割 + 重叠保留上下文
 */
@Slf4j
@Service
public class ChunkingService {

    private final DocumentChunkMapper documentChunkMapper;

    public ChunkingService(DocumentChunkMapper documentChunkMapper) {
        this.documentChunkMapper = documentChunkMapper;
    }

    /**
     * 对文档进行分块
     *
     * @param docId 文档ID
     * @param content 文档内容
     * @param chunkSize 每块大小（字符数）
     * @param overlapSize 重叠大小（字符数）
     * @return 分块列表
     */
    public List<DocumentChunkEntity> chunkDocument(String docId, String content, int chunkSize, int overlapSize) {
        log.info("╔═══════════════════════════════════════════════════════════════");
        log.info("║ [ChunkingService] 开始分块");
        log.info("║ 文档ID: {}", docId);
        log.info("║ 内容长度: {} 字符", content.length());
        log.info("║ 分块大小: {}, 重叠大小: {}", chunkSize, overlapSize);
        log.info("╚═══════════════════════════════════════════════════════════════");

        List<DocumentChunkEntity> chunks = new ArrayList<>();

        // 按段落分割（\n\n 表示段落分隔）
        String[] paragraphs = content.split("\n\n");
        log.info("  → 按段落分割，共 {} 个段落", paragraphs.length);

        StringBuilder currentChunk = new StringBuilder();
        int chunkIndex = 0;

        for (String para : paragraphs) {
            // 如果当前块加上新段落会超过大小限制，则保存当前块
            if ((currentChunk.length() + para.length()) > chunkSize && currentChunk.length() > 0) {
                // 保存当前块
                DocumentChunkEntity chunk = createChunk(docId, chunkIndex, currentChunk.toString());
                chunks.add(chunk);
                log.info("    - 块 {}: {} 字符", chunkIndex, currentChunk.length());

                // 新块从上一块的最后 overlapSize 字符开始（重叠）
                String overlap = currentChunk.substring(Math.max(0, currentChunk.length() - overlapSize));
                currentChunk = new StringBuilder(overlap);
                chunkIndex++;
            }

            currentChunk.append(para).append("\n\n");
        }

        // 保存最后一块
        if (currentChunk.length() > 0) {
            DocumentChunkEntity chunk = createChunk(docId, chunkIndex, currentChunk.toString());
            chunks.add(chunk);
            log.info("    - 块 {}: {} 字符", chunkIndex, currentChunk.length());
        }

        log.info("╔═══════════════════════════════════════════════════════════════");
        log.info("║ [ChunkingService] 分块完成");
        log.info("║ 总块数: {}", chunks.size());
        log.info("╚═══════════════════════════════════════════════════════════════");

        return chunks;
    }

    /**
     * 创建单个分块
     */
    private DocumentChunkEntity createChunk(String docId, int chunkIndex, String content) {
        return DocumentChunkEntity.builder()
                .chunkId(UUID.randomUUID().toString())
                .docId(docId)
                .chunkIndex(chunkIndex)
                .content(content)
                .contentLength(content.length())
                .vectorized(0)  // 未向量化
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    /**
     * 保存分块到数据库
     */
    public void saveChunks(List<DocumentChunkEntity> chunks) {
        log.info("  → 保存 {} 个分块到数据库", chunks.size());
        for (DocumentChunkEntity chunk : chunks) {
            documentChunkMapper.insert(chunk);
        }
        log.info("  ✓ 分块保存成功");
    }
}
