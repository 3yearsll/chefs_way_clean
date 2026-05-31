package com.yupi.springbootinit.service;

import com.yupi.springbootinit.model.entity.TokenUsageRecord;
import com.yupi.springbootinit.model.entity.UserTokenAccount;
import com.yupi.springbootinit.model.vo.TokenUsageStatVO;
import com.yupi.springbootinit.model.vo.UserTokenAccountVO;
import java.util.List;

/**
 * 用户Token管理服务
 *
 * @author cxw
 */
public interface UserTokenService {

    /**
     * 获取用户Token账户信息
     *
     * @param userId 用户ID
     * @return Token账户信息
     */
    UserTokenAccount getUserTokenAccount(Long userId);

    /**
     * 获取用户Token账户信息（包含今日/本月使用统计）
     *
     * @param userId 用户ID
     * @return Token账户VO
     */
    UserTokenAccountVO getUserTokenAccountVO(Long userId);

    /**
     * 按天获取最近 N 天的用量趋势
     *
     * @param userId 用户ID
     * @param days   统计天数
     * @return 用量趋势
     */
    List<TokenUsageStatVO> getUsageTrend(Long userId, int days);

    /**
     * 初始化用户Token账户（新用户注册时调用）
     *
     * @param userId 用户ID
     * @param initialTokens 初始Token数量
     * @return 是否成功
     */
    boolean initUserTokenAccount(Long userId, Long initialTokens);

    /**
     * 检查用户Token余额是否充足
     *
     * @param userId 用户ID
     * @param requiredTokens 需要的Token数量
     * @return 是否充足
     */
    boolean checkTokenBalance(Long userId, Long requiredTokens);

    /**
     * 检查用户今日使用量是否超限
     *
     * @param userId 用户ID
     * @return 是否超限
     */
    boolean checkDailyLimit(Long userId);

    /**
     * 扣减Token（带乐观锁重试）
     *
     * @param userId 用户ID
     * @param tokens Token数量
     * @return 扣减后的账户信息
     */
    UserTokenAccount deductTokens(Long userId, Long tokens);

    /**
     * 增加Token（充值、退款等场景）
     *
     * @param userId 用户ID
     * @param tokens Token数量
     * @param rechargeType 充值类型
     * @param remark 备注
     * @return 是否成功
     */
    boolean addTokens(Long userId, Long tokens, String rechargeType, String remark);

    /**
     * 记录Token使用详情
     *
     * @param record Token使用记录
     * @return 是否成功
     */
    boolean recordTokenUsage(TokenUsageRecord record);

    /**
     * 退款Token（调用失败时）
     *
     * @param userId 用户ID
     * @param tokens Token数量
     * @param recordId 原使用记录ID
     * @return 是否成功
     */
    boolean refundTokens(Long userId, Long tokens, Long recordId);
}
