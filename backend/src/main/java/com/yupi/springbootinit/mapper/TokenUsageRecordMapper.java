package com.yupi.springbootinit.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yupi.springbootinit.model.entity.TokenUsageRecord;
import com.yupi.springbootinit.model.vo.TokenUsageStatVO;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * Token使用记录 Mapper
 * @author cxw
 */
public interface TokenUsageRecordMapper extends BaseMapper<TokenUsageRecord> {

    /**
     * 查询用户今日已使用的Token总数
     * 
     * @param userId 用户ID
     * @return 今日已使用Token数
     */
    @Select("SELECT COALESCE(SUM(total_tokens), 0) " +
            "FROM token_usage_record " +
            "WHERE user_id = #{userId} " +
            "  AND status = 1 " +
            "  AND created_at >= CURRENT_DATE() " +
            "  AND created_at < CURRENT_DATE() + INTERVAL 1 DAY")
    Long getTodayUsedTokens(@Param("userId") Long userId);

    /**
     * 查询用户本月已使用的Token总数
     * 
     * @param userId 用户ID
     * @return 本月已使用Token数
     */
    @Select("SELECT COALESCE(SUM(total_tokens), 0) " +
            "FROM token_usage_record " +
            "WHERE user_id = #{userId} " +
            "  AND status = 1 " +
            "  AND created_at >= DATE_FORMAT(CURRENT_DATE(), '%Y-%m-01') " +
            "  AND created_at <  DATE_FORMAT(DATE_ADD(CURRENT_DATE(), INTERVAL 1 MONTH), '%Y-%m-01')")
    Long getMonthUsedTokens(@Param("userId") Long userId);

    /**
     * 查询最近 N 天的日用量（排除已淘汰的 recipe_optimize 类型）
     *
     * @param userId 用户ID
     * @param days   统计天数
     * @return 用量趋势
     */
            @Select("SELECT CAST(DATE(created_at) AS CHAR) AS statDate, " +
                    "       SUM(total_tokens) AS totalTokens " +
                    "FROM token_usage_record " +
                    "WHERE user_id = #{userId} " +
                    "  AND status = 1 " +
                    "  AND created_at >= CURRENT_DATE() - INTERVAL #{days} DAY " +
                    "  AND created_at <  CURRENT_DATE() + INTERVAL 1 DAY " +
                    "  AND service_type <> 'recipe_optimize' " +
                    "GROUP BY CAST(DATE(created_at) AS CHAR) " +
                    "ORDER BY statDate")
                List<TokenUsageStatVO> listUsageTrend(@Param("userId") Long userId, @Param("days") Integer days);
}
