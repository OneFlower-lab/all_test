package com.example.aitest.rag;

import org.springframework.stereotype.Component;

/**
 * 文档加载器 - 负责解析上传的文档（PDF/Word/TXT）
 * 后续会集成 Apache Tika 或 Spring AI 的 DocumentReader
 */
@Component
public class DocumentLoader {

    /**
     * 加载文本文件
     */
    public String loadText(String content) {
        return content;
    }

    /**
     * 加载PDF文件（骨架，后续实现）
     */
    public String loadPdf(byte[] fileBytes) {
        // TODO: 集成 Apache Tika 或 PDFBox 解析 PDF
        return "PDF解析功能待实现";
    }
}
