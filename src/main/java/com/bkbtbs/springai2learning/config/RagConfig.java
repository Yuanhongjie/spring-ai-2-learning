package com.bkbtbs.springai2learning.config;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RAG 相关配置。
 * SimpleVectorStore 是内存版向量库：文档向量化后存在 JVM 里，重启需重新摄取。
 * 生产环境可替换为 pgvector / Milvus / Redis 等持久化向量库。
 */
@Configuration
public class RagConfig {

    @Bean
    public VectorStore vectorStore(EmbeddingModel embeddingModel) {
        return SimpleVectorStore.builder(embeddingModel).build();
    }
}
