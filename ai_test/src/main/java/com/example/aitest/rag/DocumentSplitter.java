package com.example.aitest.rag;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 文档分块器 - 将长文档切分为适合 Embedding 的小块
 * 策略：按段落分块 + 滑动窗口保留上下文
 */
@Component
public class DocumentSplitter {

    private static final int CHUNK_SIZE = 500;
    private static final int OVERLAP_SIZE = 100;

    /**
     * 按固定大小 + 重叠窗口分块
     */
    public List<String> split(String document) {
        List<String> chunks = new ArrayList<>();
        if (document == null || document.isEmpty()) {
            return chunks;
        }

        int start = 0;
        while (start < document.length()) {
            int end = Math.min(start + CHUNK_SIZE, document.length());
            chunks.add(document.substring(start, end));
            start += (CHUNK_SIZE - OVERLAP_SIZE);
        }
        return chunks;
    }

    /**
     * 按段落分块
     */
    public List<String> splitByParagraph(String document) {
        List<String> chunks = new ArrayList<>();
        if (document == null || document.isEmpty()) {
            return chunks;
        }

        String[] paragraphs = document.split("\n\n");
        StringBuilder currentChunk = new StringBuilder();

        for (String paragraph : paragraphs) {
            if (currentChunk.length() + paragraph.length() > CHUNK_SIZE && currentChunk.length() > 0) {
                chunks.add(currentChunk.toString().trim());
                currentChunk = new StringBuilder();
            }
            currentChunk.append(paragraph).append("\n\n");
        }

        if (currentChunk.length() > 0) {
            chunks.add(currentChunk.toString().trim());
        }
        return chunks;
    }
}
