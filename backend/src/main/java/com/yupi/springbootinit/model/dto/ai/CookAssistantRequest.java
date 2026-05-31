package com.yupi.springbootinit.model.dto.ai;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.Serializable;

/**
 * 烹饪助手对话请求
 *
 * @author cxw
 */
@Data
@Schema(description = "烹饪助手对话请求")
public class CookAssistantRequest implements Serializable {

    /**
     * 会话ID（可选，不传则创建新会话）
     */
    @Schema(description = "会话ID，不传则创建新会话")
    private String conversationId;

    /**
     * 用户消息内容（必填）
     */
    @NotBlank(message = "消息内容不能为空")
    @Size(max = 500, message = "消息内容不能超过500字")
    @Schema(description = "用户消息内容", requiredMode = Schema.RequiredMode.REQUIRED, example = "煎牛排要几分熟比较好？")
    private String message;

    /**
     * 上下文信息（可选，如当前菜谱名称等）
     */
    @Schema(description = "上下文信息，如当前菜谱名称")
    private String context;

    private static final long serialVersionUID = 1L;
}
