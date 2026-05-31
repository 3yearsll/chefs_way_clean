package com.yupi.springbootinit.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * Token使用记录表
 * @TableName token_usage_record
 */
@TableName(value = "token_usage_record")
@Data
public class TokenUsageRecord implements Serializable {
    
    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 用户ID
     */
    @TableField("user_id")
    private Long userId;

    /**
     * 会话ID
     */
    @TableField("conversation_id")
    private String conversationId;

    /**
     * 服务类型：cook_assistant/menu_suggest/image_generate
     */
    @TableField("service_type")
    private String serviceType;

    /**
     * 业务关联ID（如菜谱ID、图片ID等）
     */
    @TableField("business_id")
    private Long businessId;

    /**
     * 输入Token数量
     */
    @TableField("prompt_tokens")
    private Integer promptTokens;

    /**
     * 输出Token数量
     */
    @TableField("completion_tokens")
    private Integer completionTokens;

    /**
     * 总Token数量
     */
    @TableField("total_tokens")
    private Integer totalTokens;

    /**
     * 使用前可用余额
     */
    @TableField("before_balance")
    private Long beforeBalance;

    /**
     * 使用后可用余额
     */
    @TableField("after_balance")
    private Long afterBalance;

    /**
     * 请求内容（可截断）
     */
    @TableField("request_text")
    private String requestText;

    /**
     * 响应内容（可截断）
     */
    @TableField("response_text")
    private String responseText;

    /**
     * 请求耗时（毫秒）
     */
    @TableField("elapsed_ms")
    private Long elapsedMs;

    /**
     * 本次调用成本（元）
     */
    @TableField("cost_amount")
    private BigDecimal costAmount;

    /**
     * 状态：1-成功 0-失败 2-已退款
     */
    private Integer status;

    /**
     * 错误信息（失败时记录）
     */
    @TableField("error_msg")
    private String errorMsg;

    /**
     * 用户代理信息
     */
    @TableField("user_agent")
    private String userAgent;

    /**
     * IP地址
     */
    @TableField("ip_address")
    private String ipAddress;

    /**
     * 创建时间
     */
    @TableField("created_at")
    private Date createdAt;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}
