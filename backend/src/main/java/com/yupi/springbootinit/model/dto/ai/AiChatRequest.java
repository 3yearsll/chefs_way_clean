package com.yupi.springbootinit.model.dto.ai;

import lombok.Data;

import java.io.Serializable;

/**
 * AI厨房助手对话请求
 *
 * @author cxw
 */
@Data
public class AiChatRequest implements Serializable {

    /**
     * 用户问题（必填，≤500字）
     */
    private String question;

    /**
     * 上下文（可选，如当前菜谱名称、正在处理的食材等）
     */
    private String context;

    /**
     * 会话ID（可选，不传则创建新会话）
     */
    private String sessionId;

    /**
     * 是否清空历史记录（可选，默认false）
     */
    private Boolean clearHistory;

    private static final long serialVersionUID = 1L;
}
