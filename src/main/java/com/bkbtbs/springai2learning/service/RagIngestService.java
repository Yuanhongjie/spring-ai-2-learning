package com.bkbtbs.springai2learning.service;

import java.util.List;

import org.springframework.ai.document.Document;
import org.springframework.ai.reader.markdown.MarkdownDocumentReader;
import org.springframework.ai.reader.markdown.config.MarkdownDocumentReaderConfig;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;

/**
 * RAG 数据摄取：应用启动时把 resources 下的接口文档
 * 读取 → 切分 → 向量化 → 存入向量库。
 */
@Service
public class RagIngestService {

    private final VectorStore vectorStore;

    public RagIngestService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    @PostConstruct
    public void ingest() {
        // 1. 读取 classpath 下的 Markdown 文档（按 # 标题切分成多个 Document，一个接口一块）
        var resource = new ClassPathResource("RAG测试极简知识库文档.md");
        var reader = new MarkdownDocumentReader(resource,
                MarkdownDocumentReaderConfig.builder().build());
        List<Document> documents = reader.get();

        // 2. 兜底切分：过大的块再按 token 细分，避免超出 embedding 长度限制
        TokenTextSplitter splitter = TokenTextSplitter.builder()
                .withChunkSize(800)
                .withMinChunkSizeChars(350)
                .build();
        List<Document> chunks = splitter.apply(documents);

        // 3. 向量化并写入向量库（内部自动调用 EmbeddingModel）
        vectorStore.add(chunks);

        System.out.println("[RAG] 文档摄取完成，共 " + chunks.size() + " 个片段");
    }
}
