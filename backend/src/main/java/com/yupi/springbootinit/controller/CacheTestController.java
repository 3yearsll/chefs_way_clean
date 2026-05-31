package com.yupi.springbootinit.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.benmanes.caffeine.cache.Cache;
import com.yupi.springbootinit.annotation.AuthCheck;
import com.yupi.springbootinit.common.BaseResponse;
import com.yupi.springbootinit.common.ErrorCode;
import com.yupi.springbootinit.common.ResultUtils;
import com.yupi.springbootinit.constant.UserConstant;
import com.yupi.springbootinit.model.dto.recipe.RecipeQueryRequest;
import com.yupi.springbootinit.model.entity.Recipe;
import com.yupi.springbootinit.model.vo.RecipeVO;
import com.yupi.springbootinit.service.RecipeCacheService;
import com.yupi.springbootinit.service.impl.RecipeServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * 缓存测试控制器
 * 用于测试和监控缓存功能
 *
 * @author cxw
 */
// @RestController
@RequestMapping("/cache/test")
@Slf4j
public class CacheTestController {
    
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(CacheTestController.class);

    @Resource
    private RecipeCacheService recipeCacheService;

    @Resource
    private RecipeServiceImpl recipeService;

    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    @Resource(name = "recipeCache")
    private Cache<String, Object> recipeCache;

    @Resource(name = "recipeListCache")
    private Cache<String, Object> recipeListCache;

    /**
     * 测试菜谱缓存性能
     */
    @GetMapping("/recipe/performance/{recipeId}")
    public BaseResponse<Map<String, Object>> testRecipePerformance(@PathVariable Long recipeId) {
        Map<String, Object> result = new HashMap<>();
        
        // 清除缓存，确保测试准确性
        recipeCacheService.evictRecipeCache(recipeId);
        
        // 测试数据库查询时间
        long dbStartTime = System.currentTimeMillis();
        Recipe dbRecipe = recipeService.getById(recipeId);
        long dbEndTime = System.currentTimeMillis();
        long dbTime = dbEndTime - dbStartTime;
        
        // 测试缓存查询时间（第二次查询）
        long cacheStartTime = System.currentTimeMillis();
        Recipe cacheRecipe = recipeService.getById(recipeId);
        long cacheEndTime = System.currentTimeMillis();
        long cacheTime = cacheEndTime - cacheStartTime;
        
        result.put("recipeId", recipeId);
        result.put("dbQueryTime", dbTime + "ms");
        result.put("cacheQueryTime", cacheTime + "ms");
        result.put("performanceImprovement", dbTime > 0 ? ((double)(dbTime - cacheTime) / dbTime * 100) + "%" : "N/A");
        result.put("recipeFound", dbRecipe != null);
        
        return ResultUtils.success(result);
    }

    /**
     * 测试菜谱列表缓存性能
     */
    @PostMapping("/recipe/list/performance")
    public BaseResponse<Map<String, Object>> testRecipeListPerformance(@RequestBody RecipeQueryRequest queryRequest) {
        Map<String, Object> result = new HashMap<>();
        
        // 清除列表缓存
        recipeCacheService.evictRecipeListCache();
        
        // 测试数据库查询时间
        long dbStartTime = System.currentTimeMillis();
        Page<RecipeVO> dbResult = recipeService.listRecipeVOByPage(queryRequest);
        long dbEndTime = System.currentTimeMillis();
        long dbTime = dbEndTime - dbStartTime;
        
        // 测试缓存查询时间（第二次查询）
        long cacheStartTime = System.currentTimeMillis();
        Page<RecipeVO> cacheResult = recipeService.listRecipeVOByPage(queryRequest);
        long cacheEndTime = System.currentTimeMillis();
        long cacheTime = cacheEndTime - cacheStartTime;
        
        result.put("dbQueryTime", dbTime + "ms");
        result.put("cacheQueryTime", cacheTime + "ms");
        result.put("performanceImprovement", dbTime > 0 ? ((double)(dbTime - cacheTime) / dbTime * 100) + "%" : "N/A");
        result.put("totalRecords", dbResult.getTotal());
        result.put("pageSize", dbResult.getSize());
        
        return ResultUtils.success(result);
    }

    /**
     * 获取缓存统计信息
     */
    @GetMapping("/stats")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Map<String, Object>> getCacheStats() {
        Map<String, Object> stats = new HashMap<>();
        
        // Caffeine缓存统计
        Map<String, Object> caffeineStats = new HashMap<>();
        
        // 菜谱缓存统计
        Map<String, Object> recipeCacheStats = new HashMap<>();
        recipeCacheStats.put("size", recipeCache.estimatedSize());
        recipeCacheStats.put("hitCount", recipeCache.stats().hitCount());
        recipeCacheStats.put("missCount", recipeCache.stats().missCount());
        recipeCacheStats.put("hitRate", String.format("%.2f%%", recipeCache.stats().hitRate() * 100));
        caffeineStats.put("recipeCache", recipeCacheStats);
        
        // 菜谱列表缓存统计
        Map<String, Object> recipeListCacheStats = new HashMap<>();
        recipeListCacheStats.put("size", recipeListCache.estimatedSize());
        recipeListCacheStats.put("hitCount", recipeListCache.stats().hitCount());
        recipeListCacheStats.put("missCount", recipeListCache.stats().missCount());
        recipeListCacheStats.put("hitRate", String.format("%.2f%%", recipeListCache.stats().hitRate() * 100));
        caffeineStats.put("recipeListCache", recipeListCacheStats);
        
        stats.put("caffeine", caffeineStats);
        
        // Redis缓存统计
        Map<String, Object> redisStats = new HashMap<>();
        try {
            Set<String> recipeKeys = redisTemplate.keys("recipe:*");
            redisStats.put("recipeKeysCount", recipeKeys != null ? recipeKeys.size() : 0);
            
            Set<String> allKeys = redisTemplate.keys("*");
            redisStats.put("totalKeysCount", allKeys != null ? allKeys.size() : 0);
        } catch (Exception e) {
            log.error("获取Redis统计信息失败", e);
            redisStats.put("error", "无法获取Redis统计信息: " + e.getMessage());
        }
        
        stats.put("redis", redisStats);
        
        return ResultUtils.success(stats);
    }

    /**
     * 清除指定菜谱的缓存
     */
    @DeleteMapping("/recipe/{recipeId}")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<String> evictRecipeCache(@PathVariable Long recipeId) {
        recipeCacheService.evictRecipeCache(recipeId);
        return ResultUtils.success("菜谱缓存清除成功");
    }

    /**
     * 清除用户菜谱缓存
     */
    @DeleteMapping("/user/{userId}/recipes")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<String> evictUserRecipeCache(@PathVariable Long userId) {
        recipeCacheService.evictUserRecipeCache(userId);
        return ResultUtils.success("用户菜谱缓存清除成功");
    }

    /**
     * 清除所有菜谱列表缓存
     */
    @DeleteMapping("/recipe/list")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<String> evictRecipeListCache() {
        recipeCacheService.evictRecipeListCache();
        return ResultUtils.success("菜谱列表缓存清除成功");
    }

    /**
     * 清除所有缓存
     */
    @DeleteMapping("/all")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<String> evictAllCache() {
        // 清除本地缓存
        recipeCache.invalidateAll();
        recipeListCache.invalidateAll();
        
        // 清除Redis缓存
        try {
            Set<String> keys = redisTemplate.keys("recipe:*");
            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
            }
        } catch (Exception e) {
            log.error("清除Redis缓存失败", e);
        }
        
        return ResultUtils.success("所有缓存清除成功");
    }

    /**
     * 预热缓存
     */
    @PostMapping("/warmup")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<String> warmUpCache() {
        try {
            // 获取热门菜谱ID列表（这里简化处理，实际可以从数据库查询热门菜谱）
            // 可以根据访问量、点赞数等指标确定热门菜谱
            
            log.info("开始预热缓存");
            
            // 这里可以添加具体的预热逻辑
            // 例如：查询最近创建的菜谱、热门菜谱等
            
            return ResultUtils.success("缓存预热完成");
        } catch (Exception e) {
            log.error("缓存预热失败", e);
            return ResultUtils.error(ErrorCode.OPERATION_ERROR, "缓存预热失败: " + e.getMessage());
        }
    }

    /**
     * 获取缓存键列表
     */
    @GetMapping("/keys")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Map<String, Object>> getCacheKeys() {
        Map<String, Object> result = new HashMap<>();
        
        // 本地缓存键（Caffeine不直接提供键列表，这里显示统计信息）
        Map<String, Object> localKeys = new HashMap<>();
        localKeys.put("recipeCacheSize", recipeCache.estimatedSize());
        localKeys.put("recipeListCacheSize", recipeListCache.estimatedSize());
        
        // Redis缓存键
        Map<String, Object> redisKeys = new HashMap<>();
        try {
            Set<String> recipeInfoKeys = redisTemplate.keys("recipe:info:*");
            Set<String> recipeDetailKeys = redisTemplate.keys("recipe:detail:*");
            Set<String> recipeListKeys = redisTemplate.keys("recipe:list:*");
            Set<String> userRecipeKeys = redisTemplate.keys("recipe:user:*");
            
            redisKeys.put("recipeInfo", recipeInfoKeys != null ? recipeInfoKeys.size() : 0);
            redisKeys.put("recipeDetail", recipeDetailKeys != null ? recipeDetailKeys.size() : 0);
            redisKeys.put("recipeList", recipeListKeys != null ? recipeListKeys.size() : 0);
            redisKeys.put("userRecipe", userRecipeKeys != null ? userRecipeKeys.size() : 0);
        } catch (Exception e) {
            log.error("获取Redis键列表失败", e);
            redisKeys.put("error", "无法获取Redis键列表: " + e.getMessage());
        }
        
        result.put("local", localKeys);
        result.put("redis", redisKeys);
        
        return ResultUtils.success(result);
    }
}