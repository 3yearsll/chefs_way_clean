package com.yupi.springbootinit.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * Token 用量趋势（按天）
 */
@Data
@Schema(description = "Token用量趋势数据")
public class TokenUsageStatVO implements Serializable {

    @Schema(description = "统计日期")
    private LocalDate statDate;

    @Schema(description = "当日消耗的Token总数")
    private Long totalTokens;

    private static final long serialVersionUID = 1L;
}
