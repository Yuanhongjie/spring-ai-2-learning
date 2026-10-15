package com.bkbtbs.springai2learning.controller;

import com.bkbtbs.springai2learning.model.Product;
import com.bkbtbs.springai2learning.service.OrderTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

/**
 * Spring AI 2.0 示例：以 ChatClient 作为统一调用入口。
 * 分别演示：同步返回、流式返回、Prompt 模板、结构化输出、工具调用、带记忆的多轮对话。
 */
@RestController
@RequestMapping("/ai")
public class ChatController {

    private final ChatClient chatClient;
    private final ChatClient memoryChatClient;
    private final OrderTools orderTools;

    public ChatController(ChatClient.Builder builder, OrderTools orderTools, ChatMemory chatMemory) {
        this.orderTools = orderTools;
        this.chatClient = builder.build();

        // 带记忆的客户端：chatMemory 由 Spring AI 自动配置，底层为 JDBC/MySQL 持久化存储
        // 注意：Spring AI 2.0 中 defaultAdvisors() 会就地修改 builder 内部的 advisor 列表，
        // 先 build() 出来的 chatClient 也会被污染（表现为 /chat/order 等报
        // "conversationId cannot be null"），所以用 clone() 派生独立 builder 再挂记忆 Advisor
        this.memoryChatClient = builder
                .clone()
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .build();
    }

    /**
     * 1. 同步返回：一次请求，等模型完整生成后一次性返回。
     */
    @GetMapping("/chat")
    public String chat(@RequestParam(defaultValue = "讲一个关于程序员的冷笑话") String message) {
        return chatClient.prompt()
                .user(message)
                .call()
                .content();
    }

    /**
     * 2a. 流式返回（SSE）：每个 token 包成一条 data: 事件，适合前端用 EventSource 消费。
     */
    @GetMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> chatStream(@RequestParam(defaultValue = "写一首关于春天的短诗") String message) {
        return chatClient.prompt()
                .user(message)
                .stream()
                .content();
    }

    /**
     * 2b. 流式返回（纯文本）：produces 为 text/html 时 Spring MVC 会逐元素写入响应体并 flush，
     * 浏览器直接访问即可看到逐字输出，无 data: 前缀。charset=UTF-8 防中文乱码。
     */
    @GetMapping(value = "/chat/stream/text", produces = "text/html;charset=UTF-8")
    public Flux<String> chatStreamText(@RequestParam(defaultValue = "写一首关于春天的短诗") String message) {
        return chatClient.prompt()
                .user(message)
                .stream()
                .content();
    }

    /**
     * 3. Prompt 模板：用 {占位符} + param 动态填充，避免字符串拼接。
     */
    @GetMapping("/chat/template")
    public String template(@RequestParam(defaultValue = "Spring AI") String topic) {
        return chatClient.prompt()
                .user(u -> u
                        .text("请用一句话介绍 {topic}，并列出三个学习要点")
                        .param("topic", topic))
                .call()
                .content();
    }

    /**
     * 4. 结构化输出：让模型按指定字段返回 JSON，并自动映射为 Java 对象。
     */
    @GetMapping("/chat/product")
    public Product product(@RequestParam(defaultValue = "智能手表") String name) {
        return chatClient.prompt()
                .user(u -> u
                        .text("请生成一款名为 {name} 的产品信息，只输出 JSON，字段为 name、description、price、tags")
                        .param("name", name))
                .call()
                .entity(Product.class);
    }

    /**
     * 5. 工具调用：模型根据用户问题自行决定调用 getOrderStatus 查询订单，
     * 拿到结果后再组织成自然语言回答。
     */
    @GetMapping("/chat/order")
    public String order(@RequestParam(defaultValue = "帮我查一下订单 A1001 到哪了") String message) {
        return chatClient.prompt()
                .user(message)
                .tools(orderTools) // 注册工具对象，@Tool 方法对模型可见
                .call()
                .content();
    }

    /**
     * 6. 带记忆的多轮对话：通过 conversationId 区分会话，模型能记住之前的上下文。
     * 同一 conversationId 的多次请求共享记忆；换一个 id 即开启全新会话。
     */
    @GetMapping("/chat/memory")
    public String memory(
            @RequestParam(defaultValue = "你好，我叫小明") String message,
            @RequestParam(defaultValue = "default") String conversationId) {
        return memoryChatClient.prompt()
                .user(message)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .call()
                .content();
    }
}
