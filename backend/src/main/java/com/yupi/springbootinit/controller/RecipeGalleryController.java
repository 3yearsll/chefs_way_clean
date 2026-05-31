package com.yupi.springbootinit.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yupi.springbootinit.common.BaseResponse;
import com.yupi.springbootinit.common.ErrorCode;
import com.yupi.springbootinit.common.ResultUtils;
import com.yupi.springbootinit.exception.BusinessException;
import com.yupi.springbootinit.model.dto.recipe.RecipeQueryRequest;
import com.yupi.springbootinit.model.entity.User;
import com.yupi.springbootinit.model.vo.RecipeVO;
import com.yupi.springbootinit.service.RecipeGalleryCacheService;
import com.yupi.springbootinit.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * 食谱画廊控制器
 * 提供食谱画廊相关的API接口，包括缓存优化
 * 
 * @author CodeBuddy
 */
@Slf4j
@RestController
@RequestMapping("/recipe/gallery")
public class RecipeGalleryController {
    
    @Resource
    private RecipeGalleryCacheService recipeGalleryCacheService;
    
    @Resource
    private UserService userService;
    
    /**
     * 获取食谱画廊列表（带缓存优化）
     * 支持分页、搜索、分类过滤等功能
     * 
     * @param queryRequest 查询请求
     * @param request HTTP请求
     * @return 食谱画廊分页列表
     */
    @PostMapping("/list")
    public BaseResponse<Page<RecipeVO>> getRecipeGallery(@RequestBody RecipeQueryRequest queryRequest,
                                                        HttpServletRequest request) {
        if (queryRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        
        // 获取当前登录用户（可能为空）
        User loginUser = null;
        try {
            loginUser = userService.getLoginUser(request);
        } catch (Exception e) {
            // 未登录用户也可以访问公开食谱画廊
            log.debug("用户未登录，显示公开食谱画廊");
        }
        
        Long userId = loginUser != null ? loginUser.getId() : null;
        
        // 使用缓存服务获取食谱画廊
        Page<RecipeVO> recipeGalleryPage = recipeGalleryCacheService.getRecipeGalleryPage(queryRequest, userId);
        
        return ResultUtils.success(recipeGalleryPage);
    }
    
    /**
     * 获取我的食谱画廊（需要登录）
     * 
     * @param queryRequest 查询请求
     * @param request HTTP请求
     * @return 我的食谱画廊分页列表
     */
    @PostMapping("/my")
    public BaseResponse<Page<RecipeVO>> getMyRecipeGallery(@RequestBody RecipeQueryRequest queryRequest,
                                                          HttpServletRequest request) {
        if (queryRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        
        // 获取当前登录用户
        User loginUser = userService.getLoginUser(request);
        
        // 使用缓存服务获取我的食谱画廊
        Page<RecipeVO> myRecipeGalleryPage = recipeGalleryCacheService.getRecipeGalleryPage(queryRequest, loginUser.getId());
        
        return ResultUtils.success(myRecipeGalleryPage);
    }
    
    /**
     * 获取热门食谱列表
     * 
     * @param limit 限制数量（默认10，最大50）
     * @return 热门食谱列表
     */
    @GetMapping("/popular")
    public BaseResponse<List<RecipeVO>> getPopularRecipes(@RequestParam(defaultValue = "10") int limit) {
        if (limit <= 0 || limit > 50) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "限制数量必须在1-50之间");
        }
        
        List<RecipeVO> popularRecipes = recipeGalleryCacheService.getPopularRecipes(limit);
        
        return ResultUtils.success(popularRecipes);
    }
    
    /**
     * 获取最新食谱列表
     * 
     * @param limit 限制数量（默认10，最大50）
     * @return 最新食谱列表
     */
    @GetMapping("/latest")
    public BaseResponse<List<RecipeVO>> getLatestRecipes(@RequestParam(defaultValue = "10") int limit) {
        if (limit <= 0 || limit > 50) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "限制数量必须在1-50之间");
        }
        
        List<RecipeVO> latestRecipes = recipeGalleryCacheService.getLatestRecipes(limit);
        
        return ResultUtils.success(latestRecipes);
    }
    
    /**
     * 获取分类食谱列表
     * 
     * @param category 分类名称
     * @param limit 限制数量（默认10，最大50）
     * @return 分类食谱列表
     */
    @GetMapping("/category/{category}")
    public BaseResponse<List<RecipeVO>> getRecipesByCategory(@PathVariable String category,
                                                           @RequestParam(defaultValue = "10") int limit) {
        if (limit <= 0 || limit > 50) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "限制数量必须在1-50之间");
        }
        
        List<RecipeVO> categoryRecipes = recipeGalleryCacheService.getRecipesByCategory(category, limit);
        
        return ResultUtils.success(categoryRecipes);
    }
    
    // region 缓存管理接口
    
    /**
     * 预热食谱画廊缓存
     * 
     * @return 预热结果
     */
    @PostMapping("/cache/warmup")
    public BaseResponse<String> warmUpGalleryCache() {
        String result = recipeGalleryCacheService.warmUpGalleryCache();
        return ResultUtils.success(result);
    }
    
    /**
     * 清除食谱画廊缓存
     * 
     * @param recipeId 食谱ID（可选）
     * @return 清除结果
     */
    @DeleteMapping("/cache")
    public BaseResponse<String> evictGalleryCache(@RequestParam(required = false) Long recipeId) {
        recipeGalleryCacheService.evictGalleryCache(recipeId);
        return ResultUtils.success("缓存清除成功");
    }
    
    /**
     * 获取食谱画廊缓存统计信息
     * 
     * @return 缓存统计信息
     */
    @GetMapping("/cache/stats")
    public BaseResponse<String> getGalleryCacheStats() {
        String stats = recipeGalleryCacheService.getGalleryCacheStats();
        return ResultUtils.success(stats);
    }
    
    // endregion
}