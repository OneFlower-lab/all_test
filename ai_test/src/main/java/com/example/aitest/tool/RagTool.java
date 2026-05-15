package com.example.aitest.tool;

import org.springframework.stereotype.Component;

/**
 * RAG检索工具 - 从向量知识库中检索相关文档片段
 * 后续会对接 Redis Vector 实现真正的语义检索
 */
@Component
public class RagTool {

    /**
     * 语义检索相关文档
     */
    public String search(String query) {
        // TODO: 对接向量数据库实现真正的语义检索
        return String.format("检索到与【%s】相关的文档片段：暂无数据，请先上传研报文档。", query);
    }

    /**
     * 检索研报
     */
    public String searchReports(String stockCode) {
        // TODO: 对接向量数据库
        return String.format("关于 %s 的研报：暂无数据，请先上传研报文档。", stockCode);
    }
}
