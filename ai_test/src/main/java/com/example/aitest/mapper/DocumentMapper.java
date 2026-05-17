package com.example.aitest.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.aitest.entity.Document;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 文档元数据 Mapper
 */
@Mapper
public interface DocumentMapper extends BaseMapper<Document> {

    /**
     * 根据文件哈希查询（用于去重）
     */
    @Select("SELECT * FROM document WHERE file_hash = #{fileHash} AND deleted = 0 LIMIT 1")
    Document selectByFileHash(@Param("fileHash") String fileHash);

    /**
     * 查询已向量化的文档
     */
    @Select("SELECT * FROM document WHERE vectorized = 1 AND status = 'completed' AND deleted = 0")
    List<Document> selectVectorized();
}
