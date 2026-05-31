package com.yupi.springbootinit.utils;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.stats.CacheStats;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import jakarta.annotation.Resource;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * 缓存监控工具类
 * 提供缓存性能监控和统计功能
 *
 * @author cxw
 */
@Component
@Slf4j
public class CacheMonitorUtil {

    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    @Resource(name = "recipeCache")
    private Cache<String, Object> recipeCache;

    @Resource(name = "recipeListCache")
    private Cache<String, Object> recipeListCache;

    @Resource(name = "userInfoCache")
    private Cache<String, Object> userInfoCache;

    /**
     * 获取所有缓存的统计信息
     */
    public Map<String, Object> getAllCacheStats() {
        Map<String, Object> allStats = new HashMap<>();
        
        // Caffeine缓存统计
        Map<String, Object> caffeineStats = new HashMap<>();
        caffeineStats.put("recipeCache", getCaffeineStats(recipeCache, "菜谱缓存"));
        caffeineStats.put("recipeListCache", getCaffeineStats(recipeListCache, "菜谱列表缓存"));
        caffeineStats.put("userInfoCache", getCaffeineStats(userInfoCache, "用户信息缓存"));
        
        allStats.put("caffeine", caffeineStats);
        
        // Redis缓存统计
        allStats.put("redis", getRedisStats());
        
        return allStats;
    }

    /**
     * 获取Caffeine缓存统计信息
     */
    private Map<String, Object> getCaffeineStats(Cache<String, Object> cache, String cacheName) {
        Map<String, Object> stats = new HashMap<>();
        
        try {
            CacheStats cacheStats = cache.stats();
            
            stats.put("name", cacheName);
            stats.put("size", cache.estimatedSize());
            stats.put("hitCount", cacheStats.hitCount());
            stats.put("missCount", cacheStats.missCount());
            stats.put("hitRate", String.format("%.2f%%", cacheStats.hitRate() * 100));
            stats.put("evictionCount", cacheStats.evictionCount());
            stats.put("loadCount", cacheStats.loadCount());
            stats.put("averageLoadTime", String.format("%.2fms", cacheStats.averageLoadPenalty() / 1_000_000.0));
            
            // 计算缓存效率
            long totalRequests = cacheStats.hitCount() + cacheStats.missCount();
            if (totalRequests > 0) {
                stats.put("efficiency", String.format("%.2f%%", 
                    (double) cacheStats.hitCount() / totalRequests * 100));
            } else {
                stats.put("efficiency", "0.00%");
            }
            
        } catch (Exception e) {
            log.error("获取{}统计信息失败", cacheName, e);
            stats.put("error", "无法获取统计信息: " + e.getMessage());
        }
        
        return stats;
    }

    /**
     * 获取Redis缓存统计信息
     */
    private Map<String, Object> getRedisStats() {
        Map<String, Object> stats = new HashMap<>();
        
        try {
            // 统计不同类型的键数量
            Set<String> recipeInfoKeys = redisTemplate.keys("recipe:info:*");
            Set<String> recipeDetailKeys = redisTemplate.keys("recipe:detail:*");
            Set<String> recipeListKeys = redisTemplate.keys("recipe:list:*");
            Set<String> userRecipeKeys = redisTemplate.keys("recipe:user:*");
            Set<String> userTokenKeys = redisTemplate.keys("user:token:*");
            Set<String> allKeys = redisTemplate.keys("*");
            
            stats.put("recipeInfoKeys", recipeInfoKeys != null ? recipeInfoKeys.size() : 0);
            stats.put("recipeDetailKeys", recipeDetailKeys != null ? recipeDetailKeys.size() : 0);
            stats.put("recipeListKeys", recipeListKeys != null ? recipeListKeys.size() : 0);
            stats.put("userRecipeKeys", userRecipeKeys != null ? userRecipeKeys.size() : 0);
            stats.put("userTokenKeys", userTokenKeys != null ? userTokenKeys.size() : 0);
            stats.put("totalKeys", allKeys != null ? allKeys.size() : 0);
            
            // 计算各类型键的占比
            int totalKeys = allKeys != null ? allKeys.size() : 0;
            if (totalKeys > 0) {
                stats.put("recipeInfoRatio", String.format("%.1f%%", 
                    (recipeInfoKeys != null ? recipeInfoKeys.size() : 0) * 100.0 / totalKeys));
                stats.put("recipeListRatio", String.format("%.1f%%", 
                    (recipeListKeys != null ? recipeListKeys.size() : 0) * 100.0 / totalKeys));
                stats.put("userTokenRatio", String.format("%.1f%%", 
                    (userTokenKeys != null ? userTokenKeys.size() : 0) * 100.0 / totalKeys));
            }
            
        } catch (Exception e) {
            log.error("获取Redis统计信息失败", e);
            stats.put("error", "无法获取Redis统计信息: " + e.getMessage());
        }
        
        return stats;
    }

    /**
     * 打印缓存性能报告
     */
    public void printCacheReport() {
        log.info("=== 缓存性能报告 ===");
        
        Map<String, Object> allStats = getAllCacheStats();
        
        // 打印Caffeine缓存报告
        @SuppressWarnings("unchecked")
        Map<String, Object> caffeineStats = (Map<String, Object>) allStats.get("caffeine");
        
        log.info("--- Caffeine本地缓存 ---");
        caffeineStats.forEach((cacheName, stats) -> {
            @SuppressWarnings("unchecked")
            Map<String, Object> cacheStats = (Map<String, Object>) stats;
            log.info("{}: 大小={}, 命中率={}, 效率={}", 
                cacheStats.get("name"),
                cacheStats.get("size"),
                cacheStats.get("hitRate"),
                cacheStats.get("efficiency"));
        });
        
        // 打印Redis缓存报告
        @SuppressWarnings("unchecked")
        Map<String, Object> redisStats = (Map<String, Object>) allStats.get("redis");
        
        log.info("--- Redis分布式缓存 ---");
        log.info("总键数: {}", redisStats.get("totalKeys"));
        log.info("菜谱信息键: {} ({})", 
            redisStats.get("recipeInfoKeys"), 
            redisStats.getOrDefault("recipeInfoRatio", "0%"));
        log.info("菜谱列表键: {} ({})", 
            redisStats.get("recipeListKeys"), 
            redisStats.getOrDefault("recipeListRatio", "0%"));
        log.info("用户令牌键: {} ({})", 
            redisStats.get("userTokenKeys"), 
            redisStats.getOrDefault("userTokenRatio", "0%"));
        
        log.info("=== 缓存报告结束 ===");
    }

    /**
     * 检查缓存健康状态
     */
    public Map<String, Object> checkCacheHealth() {
        Map<String, Object> health = new HashMap<>();
        
        try {
            // 检查Caffeine缓存
            Map<String, String> caffeineHealth = new HashMap<>();
            
            // 检查菜谱缓存
            CacheStats recipeStats = recipeCache.stats();
            double recipeHitRate = recipeStats.hitRate();
            caffeineHealth.put("recipeCache", recipeHitRate > 0.7 ? "HEALTHY" : 
                (recipeHitRate > 0.5 ? "WARNING" : "POOR"));
            
            // 检查菜谱列表缓存
            CacheStats listStats = recipeListCache.stats();
            double listHitRate = listStats.hitRate();
            caffeineHealth.put("recipeListCache", listHitRate > 0.6 ? "HEALTHY" : 
                (listHitRate > 0.4 ? "WARNING" : "POOR"));
            
            health.put("caffeine", caffeineHealth);
            
            // 检查Redis连接
            try {
                redisTemplate.opsForValue().get("health_check");
                health.put("redis", "CONNECTED");
            } catch (Exception e) {
                health.put("redis", "DISCONNECTED");
                log.error("Redis连接检查失败", e);
            }
            
            // 整体健康状态
            boolean allHealthy = caffeineHealth.values().stream()
                .allMatch(status -> "HEALTHY".equals(status)) && 
                "CONNECTED".equals(health.get("redis"));
            
            health.put("overall", allHealthy ? "HEALTHY" : "WARNING");
            
        } catch (Exception e) {
            log.error("缓存健康检查失败", e);
            health.put("overall", "ERROR");
            health.put("error", e.getMessage());
        }
        
        return health;
    }

    /**
     * 获取缓存性能建议
     */
    public Map<String, String> getCacheRecommendations() {
        Map<String, String> recommendations = new HashMap<>();
        
        try {
            // 分析菜谱缓存
            CacheStats recipeStats = recipeCache.stats();
            if (recipeStats.hitRate() < 0.7) {
                recommendations.put("recipeCache", 
                    "菜谱缓存命中率较低(" + String.format("%.1f%%", recipeStats.hitRate() * 100) + 
                    ")，建议增加缓存大小或延长过期时间");
            }
            
            // 分析驱逐情况
            if (recipeStats.evictionCount() > recipeStats.hitCount() * 0.1) {
                recommendations.put("recipeCacheEviction", 
                    "菜谱缓存驱逐频繁，建议增加最大缓存大小");
            }
            
            // 分析列表缓存
            CacheStats listStats = recipeListCache.stats();
            if (listStats.hitRate() < 0.6) {
                recommendations.put("recipeListCache", 
                    "菜谱列表缓存命中率较低，建议优化查询参数或增加缓存时间");
            }
            
            // Redis键数量分析
            Set<String> allKeys = redisTemplate.keys("*");
            if (allKeys != null && allKeys.size() > 10000) {
                recommendations.put("redisKeys", 
                    "Redis键数量较多(" + allKeys.size() + ")，建议定期清理过期键");
            }
            
            if (recommendations.isEmpty()) {
                recommendations.put("overall", "缓存性能良好，无需优化");
            }
            
        } catch (Exception e) {
            log.error("生成缓存建议失败", e);
            recommendations.put("error", "无法生成建议: " + e.getMessage());
        }
        
        return recommendations;
    }
}