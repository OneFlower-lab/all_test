package com.example.aitest.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.aitest.entity.DocumentEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 文档元数据 Mapper
 */
@Mapper
public interface DocumentMapper extends BaseMapper<DocumentEntity> {
}
