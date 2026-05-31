package com.yupi.springbootinit.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yupi.springbootinit.model.entity.UserTokenAccount;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 用户Token账户 Mapper
 * @author cxw
 */
public interface UserTokenAccountMapper extends BaseMapper<UserTokenAccount> {

    /**
     * 扣减Token（使用乐观锁）
     * 
     * @param userId 用户ID
     * @param tokens Token数量
     * @param version 当前版本号
     * @return 影响行数（0表示更新失败，需要重试）
     */
    @Update("UPDATE user_token_account " +
            "SET used_tokens = used_tokens + #{tokens}, " +
            "    available_tokens = available_tokens - #{tokens}, " +
            "    total_conversations = total_conversations + 1, " +
            "    last_used_at = NOW(), " +
            "    version = version + 1, " +
            "    updated_at = NOW() " +
            "WHERE user_id = #{userId} " +
            "  AND version = #{version} " +
            "  AND available_tokens >= #{tokens}")
    int deductTokens(@Param("userId") Long userId, 
                     @Param("tokens") Long tokens, 
                     @Param("version") Integer version);

    /**
     * 增加Token（充值、退款等场景）
     * 
     * @param userId 用户ID
     * @param tokens Token数量
     * @return 影响行数
     */
    @Update("UPDATE user_token_account " +
            "SET total_tokens = total_tokens + #{tokens}, " +
            "    available_tokens = available_tokens + #{tokens}, " +
            "    version = version + 1, " +
            "    updated_at = NOW() " +
            "WHERE user_id = #{userId}")
    int addTokens(@Param("userId") Long userId, 
                  @Param("tokens") Long tokens);
}
