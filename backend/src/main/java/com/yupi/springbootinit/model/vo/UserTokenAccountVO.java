package com.yupi.springbootinit.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 用户Token账户信息 VO
 *
 * @author cxw
 */
@Data
@Schema(description = "用户Token账户信息")
public class UserTokenAccountVO implements Serializable {

    /**
     * 用户ID
     */
    @Schema(description = "用户ID")
    private Long userId;

    /**
     * 总获得Token数
     */
    @Schema(description = "总获得Token数")
    private Long totalTokens;

    /**
     * 已使用Token数
     */
    @Schema(description = "已使用Token数")
    private Long usedTokens;

    /**
     * 可用Token数
     */
    @Schema(description = "可用Token数")
    private Long availableTokens;

    /**
     * 套餐类型
     */
    @Schema(description = "套餐类型：free/basic/premium")
    private String packageType;

    /**
     * 每日限额
     */
    @Schema(description = "每日Token限额")
    private Integer dailyLimit;

    /**
     * 今日已使用
     */
    @Schema(description = "今日已使用Token数")
    private Long todayUsed;

    /**
     * 本月已使用
     */
    @Schema(description = "本月已使用Token数")
    private Long monthUsed;

    /**
     * 总对话次数
     */
    @Schema(description = "总对话次数")
    private Integer totalConversations;

    /**
     * 最后使用时间
     */
    @Schema(description = "最后使用时间")
    private Date lastUsedAt;

    /**
     * Token过期时间
     */
    @Schema(description = "Token过期时间")
    private Date expireAt;

    private static final long serialVersionUID = 1L;
}
