package com.yupi.springbootinit.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yupi.springbootinit.model.dto.recipe.RecipeQueryRequest;
import com.yupi.springbootinit.model.entity.Recipe;
import com.yupi.springbootinit.model.vo.RecipeDetailVO;
import com.yupi.springbootinit.model.vo.RecipeVO;

import java.util.List;

/**
 * 菜谱缓存服务接口
 *
 * @author cxw
 */
public interface RecipeCacheService {

    /**
     * 缓存菜谱基本信息
     *
     * @param recipe 菜谱信息
     */
    void cacheRecipeInfo(Recipe recipe);

    /**
     * 缓存菜谱详情信息（包含步骤）
     *
     * @param recipeDetailVO 菜谱详情
     */
    void cacheRecipeDetail(RecipeDetailVO recipeDetailVO);

    /**
     * 从缓存获取菜谱基本信息
     *
     * @param recipeId 菜谱ID
     * @return 菜谱信息
     */
    Recipe getRecipeInfoFromCache(Long recipeId);

    /**
     * 从缓存获取菜谱详情信息
     *
     * @param recipeId 菜谱ID
     * @return 菜谱详情
     */
    RecipeDetailVO getRecipeDetailFromCache(Long recipeId);

    /**
     * 缓存菜谱列表
     *
     * @param cacheKey 缓存键
     * @param recipePage 菜谱分页数据
     */
    void cacheRecipeList(String cacheKey, Page<RecipeVO> recipePage);

    /**
     * 从缓存获取菜谱列表
     *
     * @param cacheKey 缓存键
     * @return 菜谱分页数据
     */
    Page<RecipeVO> getRecipeListFromCache(String cacheKey);

    /**
     * 缓存用户菜谱列表
     *
     * @param userId 用户ID
     * @param recipePage 菜谱分页数据
     * @param page 页码
     * @param size 页大小
     */
    void cacheUserRecipeList(Long userId, Page<RecipeVO> recipePage, long page, long size);

    /**
     * 从缓存获取用户菜谱列表
     *
     * @param userId 用户ID
     * @param page 页码
     * @param size 页大小
     * @return 菜谱分页数据
     */
    Page<RecipeVO> getUserRecipeListFromCache(Long userId, long page, long size);

    /**
     * 清除菜谱相关缓存
     *
     * @param recipeId 菜谱ID
     */
    void evictRecipeCache(Long recipeId);

    /**
     * 清除用户菜谱缓存
     *
     * @param userId 用户ID
     */
    void evictUserRecipeCache(Long userId);

    /**
     * 清除菜谱列表缓存
     */
    void evictRecipeListCache();

    /**
     * 生成菜谱列表缓存键
     *
     * @param queryRequest 查询请求
     * @return 缓存键
     */
    String generateRecipeListCacheKey(RecipeQueryRequest queryRequest);

    /**
     * 预热菜谱缓存
     *
     * @param recipeIds 菜谱ID列表
     */
    void warmUpRecipeCache(List<Long> recipeIds);
}