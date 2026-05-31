package com.yupi.springbootinit.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yupi.springbootinit.model.dto.recipe.RecipeQueryRequest;
import com.yupi.springbootinit.model.vo.RecipeVO;

import java.util.List;

/**
 * 食谱画廊缓存服务接口
 * 
 * @author CodeBuddy
 */
public interface RecipeGalleryCacheService {
    
    /**
     * 获取食谱画廊列表（带缓存）
     * 优先从本地缓存获取，然后Redis，最后数据库
     * 
     * @param queryRequest 查询请求
     * @param userId 用户ID（可为空，表示获取公开食谱）
     * @return 食谱列表分页
     */
    Page<RecipeVO> getRecipeGalleryPage(RecipeQueryRequest queryRequest, Long userId);
    
    /**
     * 获取热门食谱列表（带缓存）
     * 
     * @param limit 限制数量
     * @return 热门食谱列表
     */
    List<RecipeVO> getPopularRecipes(int limit);
    
    /**
     * 获取最新食谱列表（带缓存）
     * 
     * @param limit 限制数量
     * @return 最新食谱列表
     */
    List<RecipeVO> getLatestRecipes(int limit);
    
    /**
     * 获取分类食谱列表（带缓存）
     * 
     * @param category 分类
     * @param limit 限制数量
     * @return 分类食谱列表
     */
    List<RecipeVO> getRecipesByCategory(String category, int limit);
    
    /**
     * 预热食谱画廊缓存
     * 包括热门食谱、最新食谱、各分类食谱等
     * 
     * @return 预热结果统计
     */
    String warmUpGalleryCache();
    
    /**
     * 清除食谱画廊相关缓存
     * 
     * @param recipeId 食谱ID（可为空，表示清除所有）
     */
    void evictGalleryCache(Long recipeId);
    
    /**
     * 获取食谱画廊缓存统计信息
     * 
     * @return 缓存统计信息
     */
    String getGalleryCacheStats();
    
    /**
     * 批量预热食谱封面图片缓存
     * 
     * @param recipeVOs 食谱列表
     * @return 预热结果
     */
    String warmUpRecipeImages(List<RecipeVO> recipeVOs);
}