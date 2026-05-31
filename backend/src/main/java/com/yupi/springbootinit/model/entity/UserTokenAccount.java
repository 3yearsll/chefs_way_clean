package com.yupi.springbootinit.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 用户Token账户表
 * @TableName user_token_account
 */
@TableName(value = "user_token_account")
@Data
public class UserTokenAccount implements Serializable {
    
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
     * 总获得Token数
     */
    @TableField("total_tokens")
    private Long totalTokens;

    /**
     * 已使用Token数
     */
    @TableField("used_tokens")
    private Long usedTokens;

    /**
     * 可用Token数 = total - used - frozen
     */
    @TableField("available_tokens")
    private Long availableTokens;

    /**
     * 冻结Token数（预扣减用）
     */
    @TableField("frozen_tokens")
    private Long frozenTokens;

    /**
     * 套餐类型：free/basic/premium
     */
    @TableField("package_type")
    private String packageType;

    /**
     * 每日Token限额
     */
    @TableField("daily_limit")
    private Integer dailyLimit;

    /**
     * 每月Token限额
     */
    @TableField("monthly_limit")
    private Integer monthlyLimit;

    /**
     * 总对话次数
     */
    @TableField("total_conversations")
    private Integer totalConversations;

    /**
     * 最后使用时间
     */
    @TableField("last_used_at")
    private Date lastUsedAt;

    /**
     * Token过期时间（NULL表示永久有效）
     */
    @TableField("expire_at")
    private Date expireAt;

    /**
     * 版本号，用于乐观锁并发控制
     */
    @Version
    private Integer version;

    /**
     * 创建时间
     */
    @TableField("created_at")
    private Date createdAt;

    /**
     * 更新时间
     */
    @TableField("updated_at")
    private Date updatedAt;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}
