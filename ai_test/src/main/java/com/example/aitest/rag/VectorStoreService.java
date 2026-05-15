package com.example.aitest.rag;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 向量存储服务 - 管理文档向量的存储与检索
 * 当前使用内存模拟，后续替换为 Redis Vector (RediSearch)
 */
@Service
public class VectorStoreService {

    // 简单的内存存储：文档ID -> 文档内容
    private final Map<String, String> documentStore = new ConcurrentHashMap<>();
    private int docIdCounter = 0;

    /**
     * 存储文档块
     */
    public void store(String chunk) {
        String docId = "doc_" + (++docIdCounter);
        documentStore.put(docId, chunk);
    }

    /**
     * 批量存储文档块
     */
    public void storeBatch(List<String> chunks) {
        for (String chunk : chunks) {
            store(chunk);
        }
    }

    /**
     * 简单关键词检索（后续替换为向量语义检索）
     */
    public List<String> search(String query, int topK) {
        List<String> results = new ArrayList<>();
        for (Map.Entry<String, String> entry : documentStore.entrySet()) {
            if (entry.getValue().contains(query) || containsAnyKeyword(entry.getValue(), query)) {
                results.add(entry.getValue());
                if (results.size() >= topK) break;
            }
        }
        return results;
    }

    private boolean containsAnyKeyword(String text, String query) {
        String[] keywords = query.split("[\\s，。、]+");
        for (String keyword : keywords) {
            if (keyword.length() >= 2 && text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 获取已存储的文档数量
     */
    public int getDocumentCount() {
        return documentStore.size();
    }
}
