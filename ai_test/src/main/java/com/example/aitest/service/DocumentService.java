package com.example.aitest.service;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.aitest.entity.DocumentChunkEntity;
import com.example.aitest.entity.DocumentEntity;
import com.example.aitest.mapper.DocumentChunkMapper;
import com.example.aitest.mapper.DocumentMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

/**
 * 文档服务 - 管理文档上传、处理、存储
 */
@Slf4j
@Service
public class DocumentService {

    private final DocumentMapper documentMapper;
    private final DocumentChunkMapper documentChunkMapper;
    private final ChunkingService chunkingService;
    private final VectorizationService vectorizationService;

    private static final String UPLOAD_DIR = "./uploads/documents/";
    private static final int CHUNK_SIZE = 500;  // 每块 500 字符
    private static final int OVERLAP_SIZE = 100;  // 重叠 100 字符

    public DocumentService(DocumentMapper documentMapper,
                          DocumentChunkMapper documentChunkMapper,
                          ChunkingService chunkingService,
                          VectorizationService vectorizationService) {
        this.documentMapper = documentMapper;
        this.documentChunkMapper = documentChunkMapper;
        this.chunkingService = chunkingService;
        this.vectorizationService = vectorizationService;

        // 创建上传目录
        new File(UPLOAD_DIR).mkdirs();
    }

    /**
     * 上传文档
     */
    public DocumentEntity uploadDocument(MultipartFile file) {
        try {
            log.info("╔═══════════════════════════════════════════════════════════════");
            log.info("║ [DocumentService] 开始上传文档");
            log.info("║ 文件名: {}", file.getOriginalFilename());
            log.info("║ 文件大小: {} 字节", file.getSize());
            log.info("╚═══════════════════════════════════════════════════════════════");

            // Step 0: 计算文件哈希并检查重复上传
            log.info("  → [Step 0] 计算文件 SHA-256 并检查重复上传");
            String fileHash = calculateFileHash(file);
            DocumentEntity existingDoc = documentMapper.selectOne(new QueryWrapper<DocumentEntity>()
                    .eq("file_hash", fileHash)
                    .ne("status", "failed")
                    .last("LIMIT 1"));
            if (existingDoc != null) {
                log.warn("  ✗ 检测到重复文档，已有文档ID: {}", existingDoc.getDocId());
                throw new IllegalArgumentException(String.format(
                        "重复文件：该文档已上传过，已有文档ID=%s，文件名=%s，状态=%s",
                        existingDoc.getDocId(), existingDoc.getFileName(), existingDoc.getStatus()));
            }
            log.info("  ✓ 文件未重复，SHA-256: {}", fileHash);

            // Step 1: 保存文件
            log.info("  → [Step 1] 保存文件到本地");
            String docId = UUID.randomUUID().toString();
            String filePath = saveFile(file, docId);
            log.info("  ✓ 文件保存成功: {}", filePath);

            // Step 2: 创建文档记录
            log.info("  → [Step 2] 创建文档记录");
            DocumentEntity doc = DocumentEntity.builder()
                    .docId(docId)
                    .fileName(file.getOriginalFilename())
                    .fileType(getFileType(file.getOriginalFilename()))
                    .fileSize(file.getSize())
                    .fileHash(fileHash)
                    .filePath(filePath)
                    .status("processing")
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build();
            documentMapper.insert(doc);
            log.info("  ✓ 文档记录创建成功: {}", docId);

            // Step 3: 异步处理（分块 + 向量化）
            log.info("  → [Step 3] 启动异步处理（分块 + 向量化）");
            processDocumentAsync(doc);

            log.info("╔═══════════════════════════════════════════════════════════════");
            log.info("║ [DocumentService] 文档上传完成");
            log.info("║ 文档ID: {}", docId);
            log.info("║ 状态: 处理中...");
            log.info("╚═══════════════════════════════════════════════════════════════");

            return doc;
        } catch (Exception e) {
            log.error("文档上传失败", e);
            throw new RuntimeException("文档上传失败: " + e.getMessage());
        }
    }

    /**
     * 异步处理文档（分块 + 向量化）
     */
    private void processDocumentAsync(DocumentEntity doc) {
        new Thread(() -> {
            try {
                // 读取文件内容
                String content = readFileContent(doc.getFilePath());
                log.info("  → 文件内容读取成功，长度: {} 字符", content.length());

                // 分块
                List<DocumentChunkEntity> chunks = chunkingService.chunkDocument(
                        doc.getDocId(), content, CHUNK_SIZE, OVERLAP_SIZE);
                log.info("  → 分块完成，共 {} 块", chunks.size());

                // 保存分块
                chunkingService.saveChunks(chunks);
                log.info("  → 分块保存成功");

                // 更新文档状态
                doc.setChunkCount(chunks.size());
                doc.setStatus("vectorizing");
                doc.setUpdatedAt(LocalDateTime.now());
                documentMapper.update(doc, new UpdateWrapper<DocumentEntity>()
                        .eq("doc_id", doc.getDocId()));

                // 异步向量化
                vectorizationService.vectorizeChunksAsync(doc.getDocId(), chunks);

                // 向量化完成后更新状态
                doc.setStatus("vectorized");
                doc.setUpdatedAt(LocalDateTime.now());
                documentMapper.update(doc, new UpdateWrapper<DocumentEntity>()
                        .eq("doc_id", doc.getDocId()));
                log.info("  ✓ 文档处理完成");

            } catch (Exception e) {
                log.error("文档处理异常", e);
                doc.setStatus("failed");
                doc.setErrorMessage(e.getMessage());
                doc.setUpdatedAt(LocalDateTime.now());
                documentMapper.update(doc, new UpdateWrapper<DocumentEntity>()
                        .eq("doc_id", doc.getDocId()));
            }
        }).start();
    }

    /**
     * 保存文件到本地
     */
    private String saveFile(MultipartFile file, String docId) throws IOException {
        String fileName = docId + "_" + file.getOriginalFilename();
        Path filePath = Paths.get(UPLOAD_DIR, fileName);
        Files.write(filePath, file.getBytes());
        return filePath.toString();
    }

    /**
     * 计算上传文件 SHA-256，用于重复文件校验
     */
    private String calculateFileHash(MultipartFile file) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(file.getBytes());
            return HexFormat.of().formatHex(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("当前 JDK 不支持 SHA-256 算法", e);
        }
    }

    /**
     * 读取文件内容
     */
    private String readFileContent(String filePath) throws IOException {
        return new String(Files.readAllBytes(Paths.get(filePath)));
    }

    /**
     * 获取文件类型
     */
    private String getFileType(String fileName) {
        if (fileName == null) return "unknown";
        int lastDot = fileName.lastIndexOf(".");
        if (lastDot == -1) return "unknown";
        return fileName.substring(lastDot + 1).toLowerCase();
    }

    /**
     * 获取文档详情
     */
    public DocumentEntity getDocument(String docId) {
        return documentMapper.selectOne(new QueryWrapper<DocumentEntity>()
                .eq("doc_id", docId));
    }
}
