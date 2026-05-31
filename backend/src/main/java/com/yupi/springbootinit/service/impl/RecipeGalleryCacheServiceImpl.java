package com.yupi.springbootinit.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yupi.springbootinit.model.dto.recipe.RecipeQueryRequest;
import com.yupi.springbootinit.model.entity.Recipe;
import com.yupi.springbootinit.model.vo.RecipeVO;
import com.yupi.springbootinit.service.ImageCacheService;
import com.yupi.springbootinit.service.RecipeGalleryCacheService;
import com.yupi.springbootinit.service.RecipeService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * 食谱画廊缓存服务实现
 * 
 * @author CodeBuddy
 */
@Slf4j
@Service
public class RecipeGalleryCacheServiceImpl implements RecipeGalleryCacheService {
    
    @Resource
    private RecipeService recipeService;
    
    @Resource
    private ImageCacheService imageCacheService;
    
    @Resource
    private RedisTemplate<String, Object> redisTemplate;
    
    // 缓存键前缀
    private static final String GALLERY_CACHE_KEY = "recipe:gallery:";
    private static final String POPULAR_CACHE_KEY = "recipe:popular:";
    private static final String LATEST_CACHE_KEY = "recipe:latest:";
    private static final String CATEGORY_CACHE_KEY = "recipe:category:";
    
    // 缓存过期时间
    private static final long GALLERY_CACHE_EXPIRE_MINUTES = 10; // 画廊列表缓存10分钟
    private static final long POPULAR_CACHE_EXPIRE_MINUTES = 30; // 热门食谱缓存30分钟
    private static final long LATEST_CACHE_EXPIRE_MINUTES = 5;   // 最新食谱缓存5分钟
    private static final long CATEGORY_CACHE_EXPIRE_MINUTES = 15; // 分类食谱缓存15分钟
    
    @Override
    @Cacheable(value = "recipeGallery", key = "#queryRequest.toString() + '_' + (#userId != null ? #userId.toString() : 'public')")
    public Page<RecipeVO> getRecipeGalleryPage(RecipeQueryRequest queryRequest, Long userId) {
        log.info("从数据库获取食谱画廊列表 - 查询条件: {}, 用户ID: {}", queryRequest, userId);
        
        // 构建查询条件
        QueryWrapper<Recipe> queryWrapper = recipeService.getRecipeQueryWrapper(queryRequest);
        
        // 如果指定了用户ID，添加用户过滤条件
        if (userId != null) {
            queryWrapper.eq("userId", userId);
        }
        
        // 按创建时间倒序排列
        queryWrapper.orderByDesc("createTime");
        
        // 分页查询
        long current = queryRequest.getCurrent();
        long size = queryRequest.getPageSize();
        Page<Recipe> recipePage = recipeService.page(new Page<>(current, size), queryWrapper);
        
        // 转换为VO并预热图片缓存
        Page<RecipeVO> recipeVOPage = recipeService.getRecipeVOPage(recipePage);
        
        // 异步预热封面图片缓存
        if (recipeVOPage.getRecords() != null && !recipeVOPage.getRecords().isEmpty()) {
            CompletableFuture.runAsync(() -> warmUpRecipeImages(recipeVOPage.getRecords()));
        }
        
        return recipeVOPage;
    }
    
    @Override
    @Cacheable(value = "popularRecipes", key = "T(String).valueOf(#limit)")
    public List<RecipeVO> getPopularRecipes(int limit) {
        log.info("从数据库获取热门食谱列表 - 限制数量: {}", limit);
        
        // 构建查询条件：按步骤数量和创建时间排序（模拟热门度）
        QueryWrapper<Recipe> queryWrapper = new QueryWrapper<>();
        queryWrapper.orderByDesc("stepCount", "createTime");
        queryWrapper.last("LIMIT " + limit);
        
        List<Recipe> recipes = recipeService.list(queryWrapper);
        List<RecipeVO> recipeVOs = recipes.stream()
                .map(RecipeVO::objToVo)
                .collect(Collectors.toList());
        
        // 异步预热封面图片缓存
        CompletableFuture.runAsync(() -> warmUpRecipeImages(recipeVOs));
        
        return recipeVOs;
    }
    
    @Override
    @Cacheable(value = "latestRecipes", key = "T(String).valueOf(#limit)")
    public List<RecipeVO> getLatestRecipes(int limit) {
        log.info("从数据库获取最新食谱列表 - 限制数量: {}", limit);
        
        QueryWrapper<Recipe> queryWrapper = new QueryWrapper<>();
        queryWrapper.orderByDesc("createTime");
        queryWrapper.last("LIMIT " + limit);
        
        List<Recipe> recipes = recipeService.list(queryWrapper);
        List<RecipeVO> recipeVOs = recipes.stream()
                .map(RecipeVO::objToVo)
                .collect(Collectors.toList());
        
        // 异步预热封面图片缓存
        CompletableFuture.runAsync(() -> warmUpRecipeImages(recipeVOs));
        
        return recipeVOs;
    }
    
    @Override
    @Cacheable(value = "categoryRecipes", key = "#category + '_' + T(String).valueOf(#limit)")
    public List<RecipeVO> getRecipesByCategory(String category, int limit) {
        log.info("从数据库获取分类食谱列表 - 分类: {}, 限制数量: {}", category, limit);
        
        QueryWrapper<Recipe> queryWrapper = new QueryWrapper<>();
        if (StringUtils.isNotBlank(category)) {
            queryWrapper.eq("category", category);
        }
        queryWrapper.orderByDesc("createTime");
        queryWrapper.last("LIMIT " + limit);
        
        List<Recipe> recipes = recipeService.list(queryWrapper);
        List<RecipeVO> recipeVOs = recipes.stream()
                .map(RecipeVO::objToVo)
                .collect(Collectors.toList());
        
        // 异步预热封面图片缓存
        CompletableFuture.runAsync(() -> warmUpRecipeImages(recipeVOs));
        
        return recipeVOs;
    }
    
    @Override
    public String warmUpGalleryCache() {
        log.info("开始预热食谱画廊缓存");
        
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger totalCount = new AtomicInteger(0);
        
        try {
            // 预热热门食谱
            CompletableFuture<Void> popularFuture = CompletableFuture.runAsync(() -> {
                try {
                    getPopularRecipes(20);
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    log.error("预热热门食谱缓存失败", e);
                }
                totalCount.incrementAndGet();
            });
            
            // 预热最新食谱
            CompletableFuture<Void> latestFuture = CompletableFuture.runAsync(() -> {
                try {
                    getLatestRecipes(20);
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    log.error("预热最新食谱缓存失败", e);
                }
                totalCount.incrementAndGet();
            });
            
            // 预热各分类食谱
            String[] categories = {"中式", "西式", "日式", "韩式", "甜品", "汤品", "素食"};
            List<CompletableFuture<Void>> categoryFutures = new ArrayList<>();
            
            for (String category : categories) {
                CompletableFuture<Void> categoryFuture = CompletableFuture.runAsync(() -> {
                    try {
                        getRecipesByCategory(category, 10);
                        successCount.incrementAndGet();
                    } catch (Exception e) {
                        log.error("预热分类食谱缓存失败 - 分类: {}", category, e);
                    }
                    totalCount.incrementAndGet();
                });
                categoryFutures.add(categoryFuture);
            }
            
            // 等待所有预热任务完成
            CompletableFuture.allOf(popularFuture, latestFuture)
                    .join();
            CompletableFuture.allOf(categoryFutures.toArray(new CompletableFuture[0]))
                    .join();
            
            String result = String.format("食谱画廊缓存预热完成 - 成功: %d/%d", 
                    successCount.get(), totalCount.get());
            log.info(result);
            return result;
            
        } catch (Exception e) {
            log.error("预热食谱画廊缓存异常", e);
            return "预热失败: " + e.getMessage();
        }
    }
    
    @Override
    @CacheEvict(value = {"recipeGallery", "popularRecipes", "latestRecipes", "categoryRecipes"}, allEntries = true)
    public void evictGalleryCache(Long recipeId) {
        log.info("清除食谱画廊缓存 - 食谱ID: {}", recipeId);
        
        try {
            // 清除Redis中的相关缓存
            java.util.Set<String> keys = redisTemplate.keys(GALLERY_CACHE_KEY + "*");
            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
            }
            
            keys = redisTemplate.keys(POPULAR_CACHE_KEY + "*");
            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
            }
            
            keys = redisTemplate.keys(LATEST_CACHE_KEY + "*");
            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
            }
            
            keys = redisTemplate.keys(CATEGORY_CACHE_KEY + "*");
            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
            }
            
        } catch (Exception e) {
            log.error("清除食谱画廊缓存失败", e);
        }
    }
    
    @Override
    public String getGalleryCacheStats() {
        StringBuilder stats = new StringBuilder();
        stats.append("食谱画廊缓存统计信息:\n");
        
        try {
            // 统计各类缓存数量
            java.util.Set<String> galleryKeys = redisTemplate.keys(GALLERY_CACHE_KEY + "*");
            java.util.Set<String> popularKeys = redisTemplate.keys(POPULAR_CACHE_KEY + "*");
            java.util.Set<String> latestKeys = redisTemplate.keys(LATEST_CACHE_KEY + "*");
            java.util.Set<String> categoryKeys = redisTemplate.keys(CATEGORY_CACHE_KEY + "*");
            
            stats.append("画廊列表缓存: ").append(galleryKeys != null ? galleryKeys.size() : 0).append(" 个\n");
            stats.append("热门食谱缓存: ").append(popularKeys != null ? popularKeys.size() : 0).append(" 个\n");
            stats.append("最新食谱缓存: ").append(latestKeys != null ? latestKeys.size() : 0).append(" 个\n");
            stats.append("分类食谱缓存: ").append(categoryKeys != null ? categoryKeys.size() : 0).append(" 个\n");
            
            // 显示缓存示例
            if (galleryKeys != null && !galleryKeys.isEmpty()) {
                String sampleKey = galleryKeys.iterator().next();
                Long ttl = redisTemplate.getExpire(sampleKey);
                stats.append("缓存示例: ").append(sampleKey).append(" (TTL: ").append(ttl).append("s)\n");
            }
            
        } catch (Exception e) {
            stats.append("获取缓存统计信息失败: ").append(e.getMessage());
        }
        
        return stats.toString();
    }
    
    @Override
    public String warmUpRecipeImages(List<RecipeVO> recipeVOs) {
        if (recipeVOs == null || recipeVOs.isEmpty()) {
            return "没有需要预热的食谱图片";
        }
        
        // 提取所有封面图片key
        List<String> coverKeys = recipeVOs.stream()
                .map(RecipeVO::getCoverKey)
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.toList());
        
        if (coverKeys.isEmpty()) {
            return "没有找到需要预热的封面图片";
        }
        
        // 使用图片缓存服务批量预热
        int successCount = imageCacheService.batchWarmUpImageCache(coverKeys);
        
        String result = String.format("食谱封面图片预热完成 - 成功: %d/%d", successCount, coverKeys.size());
        log.info(result);
        return result;
    }
}