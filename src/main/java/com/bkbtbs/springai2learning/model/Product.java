package com.bkbtbs.springai2learning.model;

import java.util.List;

/**
 * 结构化输出的目标对象：模型返回的 JSON 会自动反序列化到这个 record。
 * 字段名即 JSON 键，请保持与 Prompt 中要求的字段一致。
 */
public record Product(
        String name,
        String description,
        double price,
        List<String> tags
) {
}
