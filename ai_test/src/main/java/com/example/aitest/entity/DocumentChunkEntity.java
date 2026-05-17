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
 * 文档分块实体 - 存储文档分块和向量
 * 使用 pgvector 扩展存储向量数据
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("document_chunk")
public class DocumentChunkEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String chunkId;            // 分块唯一标识
    private String docId;              // 文档ID
    private Integer chunkIndex;        // 第几块（从0开始）
    private String content;            // 文本内容
    private Integer contentLength;     // 文本长度
    private String embedding;          // 向量（pgvector格式，1536维）
    private Integer vectorized;        // 是否已向量化（0/1）
    private Double similarity;         // 相似度（查询时使用）
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
