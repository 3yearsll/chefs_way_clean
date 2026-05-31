package com.yupi.springbootinit.model.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * AI厨房助手对话视图对象
 *
 * @author cxw
 */
@Data
public class AiChatVO implements Serializable {

    /**
     * AI回答
     */
    private String answer;

    /**
     * 会话ID
     */
    private String sessionId;

    /**
     * 响应时间（毫秒）
     */
    private Long responseTime;

    /**
     * 是否来自缓存
     */
    private Boolean fromCache;

    private static final long serialVersionUID = 1L;
}
