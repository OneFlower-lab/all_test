package com.example.aitest.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.aitest.entity.DocumentChunkEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 文档分块 Mapper
 * 支持向量相似度查询
 */
@Mapper
public interface DocumentChunkMapper extends BaseMapper<DocumentChunkEntity> {

    /**
     * 向量相似度检索
     * 使用 pgvector 的 <=> 操作符计算余弦相似度
     *
     * @param queryVector 查询向量（格式：[0.1, 0.2, ...]）
     * @param limit 返回条数
     * @return 相似度最高的分块列表
     */
    @Select("SELECT id, chunk_id, doc_id, chunk_index, content, content_length, " +
            "embedding, vectorized, (embedding <=> #{queryVector}::vector) as similarity " +
            "FROM document_chunk " +
            "WHERE vectorized = 1 " +
            "ORDER BY embedding <=> #{queryVector}::vector " +
            "LIMIT #{limit}")
    List<DocumentChunkEntity> searchByVector(@Param("queryVector") String queryVector, @Param("limit") int limit);

    /**
     * 获取文档的所有分块
     */
    @Select("SELECT * FROM document_chunk WHERE doc_id = #{docId} ORDER BY chunk_index")
    List<DocumentChunkEntity> getChunksByDocId(@Param("docId") String docId);

    /**
     * 更新分块向量
     * pgvector 列不能通过 MyBatis-Plus 默认 updateById 直接写入字符串，需要显式转成 vector 类型
     */
    @Update("UPDATE document_chunk " +
            "SET embedding = #{embedding}::vector, vectorized = 1, updated_at = CURRENT_TIMESTAMP " +
            "WHERE id = #{id}")
    int updateEmbedding(@Param("id") Long id, @Param("embedding") String embedding);
}
