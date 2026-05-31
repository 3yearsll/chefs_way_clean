package com.yupi.springbootinit.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * 烹饪助手对话响应 VO
 *
 * @author cxw
 */
@Data
@Schema(description = "烹饪助手对话响应")
public class CookAssistantVO implements Serializable {

    /**
     * 会话ID
     */
    @Schema(description = "会话ID")
    private String conversationId;

    /**
     * AI回复内容
     */
    @Schema(description = "AI回复内容")
    private String reply;

    /**
     * 输入Token数量
     */
    @Schema(description = "输入Token数量")
    private Long promptTokens;

    /**
     * 输出Token数量
     */
    @Schema(description = "输出Token数量")
    private Long completionTokens;

    /**
     * 总Token数量
     */
    @Schema(description = "总Token数量")
    private Long totalTokens;

    /**
     * 用户剩余可用Token
     */
    @Schema(description = "用户剩余可用Token")
    private Long remainingTokens;

    /**
     * 本次对话耗时（毫秒）
     */
    @Schema(description = "本次对话耗时（毫秒）")
    private Long elapsedMs;

    /**
     * 剩余可用消息数（基于5条上限）
     */
    @Schema(description = "剩余可用消息数")
    private Integer remainingMessages;

    private static final long serialVersionUID = 1L;
}
