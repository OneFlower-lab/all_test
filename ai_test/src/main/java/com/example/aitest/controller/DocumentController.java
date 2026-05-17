package com.example.aitest.controller;

import com.example.aitest.entity.DocumentEntity;
import com.example.aitest.service.DocumentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * 文档管理接口 - 上传、查询文档
 */
@Slf4j
@Tag(name = "RAG 知识库", description = "文档上传、管理、检索接口")
@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @Operation(summary = "上传文档", description = "上传 PDF、Word、TXT 等文档，系统自动分块和向量化")
    @PostMapping("/upload")
    public ResponseEntity<?> uploadDocument(
            @Parameter(description = "要上传的文件") @RequestParam("file") MultipartFile file) {

        log.info("╔═══════════════════════════════════════════════════════════════");
        log.info("║ [DocumentController] 收到文档上传请求");
        log.info("║ 文件名: {}", file.getOriginalFilename());
        log.info("║ 文件大小: {} 字节", file.getSize());
        log.info("╚═══════════════════════════════════════════════════════════════");

        try {
            DocumentEntity doc = documentService.uploadDocument(file);

            log.info("╔═══════════════════════════════════════════════════════════════");
            log.info("║ [DocumentController] 文档上传完成");
            log.info("║ 文档ID: {}", doc.getDocId());
            log.info("║ 状态: {}", doc.getStatus());
            log.info("╚═══════════════════════════════════════════════════════════════");

            return ResponseEntity.ok(doc);
        } catch (Exception e) {
            log.error("文档上传失败", e);
            return ResponseEntity.badRequest().body("上传失败: " + e.getMessage());
        }
    }

    @Operation(summary = "查询文档状态", description = "根据文档ID查询文档的处理状态")
    @GetMapping("/{docId}")
    public ResponseEntity<?> getDocument(
            @Parameter(description = "文档ID") @PathVariable String docId) {

        log.info("查询文档状态: {}", docId);

        try {
            DocumentEntity doc = documentService.getDocument(docId);
            if (doc == null) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(doc);
        } catch (Exception e) {
            log.error("查询文档失败", e);
            return ResponseEntity.badRequest().body("查询失败: " + e.getMessage());
        }
    }
}
