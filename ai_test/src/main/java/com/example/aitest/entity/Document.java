package com.example.aitest.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 文档元数据实体
 * 对应表: document
 */
@Data
@TableName("document")
public class Document {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 文档唯一ID */
    private String docId;

    /** 原始文件名 */
    private String fileName;

    /** 文件类型: pdf, word, txt, md */
    private String fileType;

    /** 文件大小（字节） */
    private Long fileSize;

    /** 文件存储路径 */
    private String filePath;

    /** 文件MD5哈希 */
    private String fileHash;

    /** 文档标题 */
    private String title;

    /** 文档摘要 */
    private String summary;

    /** 来源: upload, crawl, api */
    private String sourceType;

    /** 来源URL */
    private String sourceUrl;

    /** 文档分类 */
    private String category;

    /** 标签 */
    private String tags;

    /** 分块数量 */
    private Integer chunkCount;

    /** 是否已向量化 */
    private Integer vectorized;

    /** 向量存储ID */
    private String vectorStoreId;

    /** 状态: processing, completed, failed */
    private String status;

    /** 处理错误信息 */
    private String errorMessage;

    /** 上传者ID */
    private String uploadedBy;

    /** 上传时间 */
    private LocalDateTime uploadedAt;

    /** 处理完成时间 */
    private LocalDateTime processedAt;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;

    /** 逻辑删除 */
    @TableLogic
    private Integer deleted;
}
