package com.yupi.springbootinit.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.yupi.springbootinit.common.ErrorCode;
import com.yupi.springbootinit.exception.BusinessException;
import com.yupi.springbootinit.mapper.TokenUsageRecordMapper;
import com.yupi.springbootinit.mapper.UserTokenAccountMapper;
import com.yupi.springbootinit.model.entity.TokenUsageRecord;
import com.yupi.springbootinit.model.entity.UserTokenAccount;
import com.yupi.springbootinit.model.vo.TokenUsageStatVO;
import com.yupi.springbootinit.model.vo.UserTokenAccountVO;
import com.yupi.springbootinit.service.UserTokenService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.Resource;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * 用户Token管理服务实现
 *
 * @author cxw
 */
@Service
@Slf4j
public class UserTokenServiceImpl implements UserTokenService {

    @Resource
    private UserTokenAccountMapper userTokenAccountMapper;

    @Resource
    private TokenUsageRecordMapper tokenUsageRecordMapper;

    /**
     * 乐观锁最大重试次数
     */
    private static final int MAX_RETRY_TIMES = 3;

    @Override
    public UserTokenAccount getUserTokenAccount(Long userId) {
        QueryWrapper<UserTokenAccount> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId);
        UserTokenAccount account = userTokenAccountMapper.selectOne(queryWrapper);
        
        if (account == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "Token账户不存在");
        }
        
        return account;
    }

    @Override
    public UserTokenAccountVO getUserTokenAccountVO(Long userId) {
        UserTokenAccount account = getUserTokenAccount(userId);
        
        UserTokenAccountVO vo = new UserTokenAccountVO();
        BeanUtils.copyProperties(account, vo);
        
        // 查询今日和本月使用量
        Long todayUsed = tokenUsageRecordMapper.getTodayUsedTokens(userId);
        Long monthUsed = tokenUsageRecordMapper.getMonthUsedTokens(userId);
        
        vo.setTodayUsed(todayUsed != null ? todayUsed : 0L);
        vo.setMonthUsed(monthUsed != null ? monthUsed : 0L);
        
        return vo;
    }

    @Override
    public List<TokenUsageStatVO> getUsageTrend(Long userId, int days) {
        // 固定返回最近 7 天，避免前端参数差异导致数据不一致
        int window = 7;
        // SQL 窗口与填充窗口保持一致：查询含今天在内的最近 window 天
        int queryWindow = Math.max(window - 1, 0);

        List<TokenUsageStatVO> rawStats = tokenUsageRecordMapper.listUsageTrend(userId, queryWindow);
        Map<LocalDate, Long> totalByDate = new TreeMap<>();

        if (rawStats != null) {
            for (TokenUsageStatVO stat : rawStats) {
                if (stat == null || stat.getStatDate() == null) {
                    continue;
                }
                totalByDate.merge(stat.getStatDate(), 
                        stat.getTotalTokens() == null ? 0L : stat.getTotalTokens(), Long::sum);
            }
        }

        List<TokenUsageStatVO> filled = new ArrayList<>();
        LocalDate today = LocalDate.now();

        // 与账户卡片的「今日用量」保持一致，如果存在差异则以统计查询为准
        Long todayUsed = tokenUsageRecordMapper.getTodayUsedTokens(userId);
        if (todayUsed != null) {
            totalByDate.put(today, todayUsed);
        }

        for (int i = window - 1; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            TokenUsageStatVO vo = new TokenUsageStatVO();
            vo.setStatDate(date);
            vo.setTotalTokens(totalByDate.getOrDefault(date, 0L));
            filled.add(vo);
        }

        return filled;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean initUserTokenAccount(Long userId, Long initialTokens) {
        // 检查是否已存在
        QueryWrapper<UserTokenAccount> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId);
        Long count = userTokenAccountMapper.selectCount(queryWrapper);
        
        if (count > 0) {
            log.warn("用户Token账户已存在，userId: {}", userId);
            return false;
        }
        
        // 创建新账户
        UserTokenAccount account = new UserTokenAccount();
        account.setUserId(userId);
        account.setTotalTokens(initialTokens);
        account.setUsedTokens(0L);
        account.setAvailableTokens(initialTokens);
        account.setFrozenTokens(0L);
        account.setPackageType("free");
        account.setDailyLimit(5000);
        account.setMonthlyLimit(100000);
        account.setTotalConversations(0);
        account.setVersion(0);
        account.setCreatedAt(new Date());
        account.setUpdatedAt(new Date());
        
        int result = userTokenAccountMapper.insert(account);
        
        log.info("初始化用户Token账户成功，userId: {}, initialTokens: {}", userId, initialTokens);
        return result > 0;
    }

    @Override
    public boolean checkTokenBalance(Long userId, Long requiredTokens) {
        UserTokenAccount account = getUserTokenAccount(userId);
        
        // 检查余额
        if (account.getAvailableTokens() < requiredTokens) {
            log.warn("用户Token余额不足，userId: {}, required: {}, available: {}", 
                    userId, requiredTokens, account.getAvailableTokens());
            return false;
        }
        
        // 检查是否过期
        if (account.getExpireAt() != null && account.getExpireAt().before(new Date())) {
            log.warn("用户Token已过期，userId: {}, expireAt: {}", userId, account.getExpireAt());
            return false;
        }
        
        return true;
    }

    @Override
    public boolean checkDailyLimit(Long userId) {
        UserTokenAccount account = getUserTokenAccount(userId);
        
        // 如果没有设置每日限额，则不限制
        if (account.getDailyLimit() == null || account.getDailyLimit() <= 0) {
            return true;
        }
        
        // 查询今日已使用量
        Long todayUsed = tokenUsageRecordMapper.getTodayUsedTokens(userId);
        if (todayUsed == null) {
            todayUsed = 0L;
        }
        
        if (todayUsed >= account.getDailyLimit()) {
            log.warn("用户今日Token使用已达上限，userId: {}, limit: {}, used: {}", 
                    userId, account.getDailyLimit(), todayUsed);
            return false;
        }
        
        return true;
    }

    @Override
    public UserTokenAccount deductTokens(Long userId, Long tokens) {
        // 使用乐观锁重试机制
        for (int i = 0; i < MAX_RETRY_TIMES; i++) {
            UserTokenAccount account = getUserTokenAccount(userId);
            
            // 再次检查余额（防止并发导致超扣）
            if (account.getAvailableTokens() < tokens) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "Token余额不足");
            }
            
            // 尝试扣减（乐观锁）
            int result = userTokenAccountMapper.deductTokens(userId, tokens, account.getVersion());
            
            if (result > 0) {
                // 扣减成功，重新查询并返回最新数据
                log.info("Token扣减成功，userId: {}, tokens: {}, retry: {}", userId, tokens, i);
                return getUserTokenAccount(userId);
            }
            
            // 扣减失败，等待后重试
            log.warn("Token扣减失败，准备重试，userId: {}, tokens: {}, retry: {}", userId, tokens, i);
            try {
                Thread.sleep(50 * (i + 1)); // 指数退避
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "Token扣减被中断");
            }
        }
        
        // 重试全部失败
        throw new BusinessException(ErrorCode.OPERATION_ERROR, "Token扣减失败，请稍后重试");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean addTokens(Long userId, Long tokens, String rechargeType, String remark) {
        int result = userTokenAccountMapper.addTokens(userId, tokens);
        
        if (result > 0) {
            log.info("Token充值成功，userId: {}, tokens: {}, type: {}", userId, tokens, rechargeType);
            // TODO: 记录充值记录到 token_recharge_record 表
            return true;
        }
        
        return false;
    }

    @Override
    public boolean recordTokenUsage(TokenUsageRecord record) {
        if (record.getCreatedAt() == null) {
            record.setCreatedAt(new Date());
        }
        
        int result = tokenUsageRecordMapper.insert(record);
        
        if (result > 0) {
            log.info("Token使用记录保存成功，userId: {}, tokens: {}, service: {}", 
                    record.getUserId(), record.getTotalTokens(), record.getServiceType());
            return true;
        }
        
        return false;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean refundTokens(Long userId, Long tokens, Long recordId) {
        // 1. 退还Token
        int result = userTokenAccountMapper.addTokens(userId, tokens);
        
        if (result <= 0) {
            return false;
        }
        
        // 2. 更新使用记录状态为"已退款"
        if (recordId != null) {
            TokenUsageRecord record = tokenUsageRecordMapper.selectById(recordId);
            if (record != null) {
                record.setStatus(2); // 2-已退款
                tokenUsageRecordMapper.updateById(record);
            }
        }
        
        log.info("Token退款成功，userId: {}, tokens: {}, recordId: {}", userId, tokens, recordId);
        return true;
    }
}
