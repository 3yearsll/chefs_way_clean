package com.yupi.springbootinit.model.dto.ai;

import lombok.Data;

@Data
public class CookAssistantResponse {
    private String conversationId;
    private String reply;

    // --- 新增字段 ---
    private Long promptTokens;      // 输入 Token 数量
    private Long completionTokens;  // 输出/完成 Token 数量
    private Long totalTokens;       // 总 Token 数量
}
