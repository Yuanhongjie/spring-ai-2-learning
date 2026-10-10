package com.bkbtbs.springai2learning.service;

import java.util.Map;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

/**
 * 工具调用（Tool Calling）示例：把 Java 方法暴露给大模型。
 * 模型根据 @Tool/@ToolParam 的描述自行决定何时调用、传什么参数，
 * Spring AI 负责执行方法并把结果回传给模型，最终生成自然语言回答。
 */
@Component
public class OrderTools {

    // 模拟数据库
    private final Map<String, String> ORDERS = Map.of(
            "A1001", "已发货，顺丰 SF1234567890",
            "A1002", "待支付，30 分钟后自动取消"
    );

    /**
     * 查询订单状态。
     *
     * @param orderId 订单号
     * @return 订单状态描述
     */
    @Tool(description = "根据订单号查询订单状态和物流信息") // 核心告诉模型这个方法干什么
    public String getOrderStatus(
            @ToolParam(description = "订单号，格式如A1001") String orderId) { // 告诉模型参数含义
        return ORDERS.getOrDefault(orderId, "订单号不存在");
    }
}
