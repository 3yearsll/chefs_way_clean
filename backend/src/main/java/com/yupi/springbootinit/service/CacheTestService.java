package com.yupi.springbootinit.service;

import com.yupi.springbootinit.model.entity.User;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;

/**
 * 缓存测试服务
 * 用于测试多级缓存功能
 *
 * @author cxw
 */
@Service
@Slf4j
public class CacheTestService {

    @Resource
    private UserCacheService userCacheService;

    @Resource
    private UserService userService;

    /**
     * 测试用户缓存性能
     *
     * @param userId 用户ID
     * @return 测试结果
     */
    public String testUserCachePerformance(Long userId) {
        StringBuilder result = new StringBuilder();
        
        // 清除缓存，确保测试准确性
        userCacheService.evictUserCache(userId);
        
        // 第一次查询（缓存未命中，从数据库查询）
        long start1 = System.currentTimeMillis();
        User user1 = userService.getById(userId);
        long time1 = System.currentTimeMillis() - start1;
        result.append("第一次查询（数据库）: ").append(time1).append("ms\n");
        
        if (user1 != null) {
            // 缓存用户信息
            userCacheService.refreshUserCache(user1);
            
            // 第二次查询（Redis缓存命中）
            long start2 = System.currentTimeMillis();
            User user2 = userCacheService.getUserFromCache(userId);
            long time2 = System.currentTimeMillis() - start2;
            result.append("第二次查询（Redis缓存）: ").append(time2).append("ms\n");
            
            // 第三次查询（Caffeine本地缓存命中）
            long start3 = System.currentTimeMillis();
            User user3 = userCacheService.getUserFromCache(userId);
            long time3 = System.currentTimeMillis() - start3;
            result.append("第三次查询（Caffeine缓存）: ").append(time3).append("ms\n");
            
            // 性能提升计算
            if (time1 > 0) {
                double improvement2 = ((double)(time1 - time2) / time1) * 100;
                double improvement3 = ((double)(time1 - time3) / time1) * 100;
                result.append("Redis缓存性能提升: ").append(String.format("%.1f", improvement2)).append("%\n");
                result.append("Caffeine缓存性能提升: ").append(String.format("%.1f", improvement3)).append("%\n");
            }
        } else {
            result.append("用户不存在，userId: ").append(userId);
        }
        
        return result.toString();
    }

    /**
     * 测试缓存一致性
     *
     * @param userId 用户ID
     * @return 测试结果
     */
    public String testCacheConsistency(Long userId) {
        StringBuilder result = new StringBuilder();
        
        // 获取原始用户信息
        User originalUser = userService.getById(userId);
        if (originalUser == null) {
            return "用户不存在，userId: " + userId;
        }
        
        // 缓存用户信息
        userCacheService.refreshUserCache(originalUser);
        result.append("1. 缓存用户信息成功\n");
        
        // 从缓存获取用户信息
        User cachedUser = userCacheService.getUserFromCache(userId);
        boolean isConsistent = originalUser.getId().equals(cachedUser.getId()) 
                && originalUser.getUserName().equals(cachedUser.getUserName());
        result.append("2. 缓存一致性检查: ").append(isConsistent ? "通过" : "失败").append("\n");
        
        // 清除缓存
        userCacheService.evictUserCache(userId);
        User clearedUser = userCacheService.getUserFromCache(userId);
        result.append("3. 缓存清除检查: ").append(clearedUser == null ? "通过" : "失败").append("\n");
        
        return result.toString();
    }

    /**
     * 获取缓存统计信息
     *
     * @return 统计信息
     */
    public String getCacheStats() {
        // 这里可以添加缓存统计信息的获取逻辑
        // 例如：命中率、缓存大小、过期时间等
        return "缓存统计功能待实现";
    }
}