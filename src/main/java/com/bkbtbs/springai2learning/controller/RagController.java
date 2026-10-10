package com.bkbtbs.springai2learning.controller;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * RAG 检索增强问答：提问时自动从向量库检索相关接口文档片段，
 * 拼进 prompt 后交给大模型回答，让回答基于文档事实。
 */
@RestController
@RequestMapping("/ai")
public class RagController {

    private final ChatClient ragChatClient;

    public RagController(ChatClient.Builder builder, VectorStore vectorStore, ChatMemory chatMemory) {
        this.ragChatClient = builder
                .defaultSystem("你是扫描服务端的接口文档助手，请根据检索到的接口文档内容回答问题；"
                        + "如果文档中没有相关内容，请直接说明文档中不存在该接口。")
                // 两个 Advisor 组合：记忆 + 检索增强，实现"带上下文的 RAG 多轮问答"
                .defaultAdvisors(
                        // 1. 记忆：把历史对话拼进 prompt（配合 conversationId 区分会话）
                        MessageChatMemoryAdvisor.builder(chatMemory).build(),
                        // 2. RAG：提问前自动做向量检索，把 topK 个相关片段拼进 prompt
                        QuestionAnswerAdvisor.builder(vectorStore)
                                .searchRequest(SearchRequest.builder()
                                        .similarityThreshold(0.5) // 相似度阈值
                                        .topK(4)                  // 最多取 4 个相关片段
                                        .build())
                                .build())
                .build();
    }

    /**
     * RAG 问答：基于《扫描服务端接口.md》回答接口相关问题。
     * 通过 conversationId 区分会话，同一 id 的多轮提问共享记忆。
     */
    @GetMapping("/rag")
    public String rag(@RequestParam(defaultValue = "如何上传图片") String message,
                      @RequestParam(defaultValue = "rag-default") String conversationId) {
        return ragChatClient.prompt()
                .user(message)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .call()
                .content();
    }
}
