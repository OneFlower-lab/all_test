package com.example.aitest.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 文档实体 - 存储上传的文档元数据
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("document")
public class DocumentEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String docId;              // 文档唯一标识
    private String fileName;           // 文件名
    private String fileType;           // 文件类型（pdf、docx、txt等）
    private Long fileSize;             // 文件大小（字节）
    private String fileHash;           // 文件 SHA-256 哈希，用于重复上传校验
    private String filePath;           // 文件存储路径
    private String status;             // 处理状态（uploading、processing、vectorized、failed）
    private Integer chunkCount;        // 分块数量
    private String errorMessage;       // 错误信息
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
