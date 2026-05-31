package com.yupi.springbootinit.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.benmanes.caffeine.cache.Cache;
import com.yupi.springbootinit.model.dto.recipe.RecipeQueryRequest;
import com.yupi.springbootinit.model.entity.Recipe;
import com.yupi.springbootinit.model.vo.RecipeDetailVO;
import com.yupi.springbootinit.model.vo.RecipeVO;
import com.yupi.springbootinit.service.RecipeCacheService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 菜谱缓存服务实现类
 * 实现Redis + Caffeine多级缓存
 *
 * @author cxw
 */
@Service
@Slf4j
public class RecipeCacheServiceImpl implements RecipeCacheService {

    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    @Resource(name = "recipeCache")
    private Cache<String, Object> recipeCache;

    @Resource(name = "recipeListCache")
    private Cache<String, Object> recipeListCache;

    /**
     * Redis缓存key前缀
     */
    private static final String RECIPE_INFO_KEY = "recipe:info:";
    private static final String RECIPE_DETAIL_KEY = "recipe:detail:";
    private static final String RECIPE_LIST_KEY = "recipe:list:";
    private static final String USER_RECIPE_KEY = "recipe:user:";

    /**
     * 缓存过期时间
     */
    private static final long RECIPE_INFO_EXPIRE_HOURS = 2; // 菜谱基本信息2小时
    private static final long RECIPE_DETAIL_EXPIRE_HOURS = 4; // 菜谱详情4小时
    private static final long RECIPE_LIST_EXPIRE_HOURS = 1; // 菜谱列表1小时
    private static final long USER_RECIPE_EXPIRE_HOURS = 2; // 用户菜谱2小时

    @Override
    public void cacheRecipeInfo(Recipe recipe) {
        if (recipe == null || recipe.getId() == null) {
            return;
        }

        Long recipeId = recipe.getId();
        
        try {
            // 1. 缓存到Redis
            String redisKey = RECIPE_INFO_KEY + recipeId;
            redisTemplate.opsForValue().set(redisKey, recipe, RECIPE_INFO_EXPIRE_HOURS, TimeUnit.HOURS);
            
            // 2. 缓存到本地缓存
            String localKey = "recipe_info_" + recipeId;
            recipeCache.put(localKey, recipe);
            
            log.debug("缓存菜谱基本信息成功，recipeId: {}", recipeId);
        } catch (Exception e) {
            log.error("缓存菜谱基本信息失败，recipeId: {}", recipeId, e);
        }
    }

    @Override
    public void cacheRecipeDetail(RecipeDetailVO recipeDetailVO) {
        if (recipeDetailVO == null || recipeDetailVO.getId() == null) {
            return;
        }

        Long recipeId = recipeDetailVO.getId();
        
        try {
            // 1. 缓存到Redis
            String redisKey = RECIPE_DETAIL_KEY + recipeId;
            redisTemplate.opsForValue().set(redisKey, recipeDetailVO, RECIPE_DETAIL_EXPIRE_HOURS, TimeUnit.HOURS);
            
            // 2. 缓存到本地缓存
            String localKey = "recipe_detail_" + recipeId;
            recipeCache.put(localKey, recipeDetailVO);
            
            log.debug("缓存菜谱详情成功，recipeId: {}", recipeId);
        } catch (Exception e) {
            log.error("缓存菜谱详情失败，recipeId: {}", recipeId, e);
        }
    }

    @Override
    public Recipe getRecipeInfoFromCache(Long recipeId) {
        if (recipeId == null) {
            return null;
        }
        
        try {
            // 1. 先从本地缓存获取
            String localKey = "recipe_info_" + recipeId;
            Recipe recipe = (Recipe) recipeCache.getIfPresent(localKey);
            if (recipe != null) {
                log.debug("从本地缓存获取菜谱信息成功，recipeId: {}", recipeId);
                return recipe;
            }
            
            // 2. 本地缓存未命中，从Redis获取
            String redisKey = RECIPE_INFO_KEY + recipeId;
            recipe = (Recipe) redisTemplate.opsForValue().get(redisKey);
            if (recipe != null) {
                // 写入本地缓存
                recipeCache.put(localKey, recipe);
                log.debug("从Redis缓存获取菜谱信息成功，recipeId: {}", recipeId);
                return recipe;
            }
            
            log.debug("缓存中未找到菜谱信息，recipeId: {}", recipeId);
            return null;
        } catch (Exception e) {
            log.error("从缓存获取菜谱信息失败，recipeId: {}", recipeId, e);
            return null;
        }
    }

    @Override
    public RecipeDetailVO getRecipeDetailFromCache(Long recipeId) {
        if (recipeId == null) {
            return null;
        }
        
        try {
            // 1. 先从本地缓存获取
            String localKey = "recipe_detail_" + recipeId;
            RecipeDetailVO recipeDetail = (RecipeDetailVO) recipeCache.getIfPresent(localKey);
            if (recipeDetail != null) {
                log.debug("从本地缓存获取菜谱详情成功，recipeId: {}", recipeId);
                return recipeDetail;
            }
            
            // 2. 本地缓存未命中，从Redis获取
            String redisKey = RECIPE_DETAIL_KEY + recipeId;
            recipeDetail = (RecipeDetailVO) redisTemplate.opsForValue().get(redisKey);
            if (recipeDetail != null) {
                // 写入本地缓存
                recipeCache.put(localKey, recipeDetail);
                log.debug("从Redis缓存获取菜谱详情成功，recipeId: {}", recipeId);
                return recipeDetail;
            }
            
            log.debug("缓存中未找到菜谱详情，recipeId: {}", recipeId);
            return null;
        } catch (Exception e) {
            log.error("从缓存获取菜谱详情失败，recipeId: {}", recipeId, e);
            return null;
        }
    }

    @Override
    public void cacheRecipeList(String cacheKey, Page<RecipeVO> recipePage) {
        if (StringUtils.isBlank(cacheKey) || recipePage == null) {
            return;
        }
        
        try {
            // 1. 缓存到Redis
            String redisKey = RECIPE_LIST_KEY + cacheKey;
            redisTemplate.opsForValue().set(redisKey, recipePage, RECIPE_LIST_EXPIRE_HOURS, TimeUnit.HOURS);
            
            // 2. 缓存到本地缓存
            String localKey = "recipe_list_" + cacheKey;
            recipeListCache.put(localKey, recipePage);
            
            log.debug("缓存菜谱列表成功，cacheKey: {}", cacheKey);
        } catch (Exception e) {
            log.error("缓存菜谱列表失败，cacheKey: {}", cacheKey, e);
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public Page<RecipeVO> getRecipeListFromCache(String cacheKey) {
        if (StringUtils.isBlank(cacheKey)) {
            return null;
        }
        
        try {
            // 1. 先从本地缓存获取
            String localKey = "recipe_list_" + cacheKey;
            Page<RecipeVO> recipePage = (Page<RecipeVO>) recipeListCache.getIfPresent(localKey);
            if (recipePage != null) {
                log.debug("从本地缓存获取菜谱列表成功，cacheKey: {}", cacheKey);
                return recipePage;
            }
            
            // 2. 本地缓存未命中，从Redis获取
            String redisKey = RECIPE_LIST_KEY + cacheKey;
            recipePage = (Page<RecipeVO>) redisTemplate.opsForValue().get(redisKey);
            if (recipePage != null) {
                // 写入本地缓存
                recipeListCache.put(localKey, recipePage);
                log.debug("从Redis缓存获取菜谱列表成功，cacheKey: {}", cacheKey);
                return recipePage;
            }
            
            log.debug("缓存中未找到菜谱列表，cacheKey: {}", cacheKey);
            return null;
        } catch (Exception e) {
            log.error("从缓存获取菜谱列表失败，cacheKey: {}", cacheKey, e);
            return null;
        }
    }

    @Override
    public void cacheUserRecipeList(Long userId, Page<RecipeVO> recipePage, long page, long size) {
        if (userId == null || recipePage == null) {
            return;
        }
        
        String cacheKey = userId + ":" + page + ":" + size;
        
        try {
            // 1. 缓存到Redis
            String redisKey = USER_RECIPE_KEY + cacheKey;
            redisTemplate.opsForValue().set(redisKey, recipePage, USER_RECIPE_EXPIRE_HOURS, TimeUnit.HOURS);
            
            // 2. 缓存到本地缓存
            String localKey = "user_recipe_" + cacheKey;
            recipeListCache.put(localKey, recipePage);
            
            log.debug("缓存用户菜谱列表成功，userId: {}, page: {}, size: {}", userId, page, size);
        } catch (Exception e) {
            log.error("缓存用户菜谱列表失败，userId: {}, page: {}, size: {}", userId, page, size, e);
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public Page<RecipeVO> getUserRecipeListFromCache(Long userId, long page, long size) {
        if (userId == null) {
            return null;
        }
        
        String cacheKey = userId + ":" + page + ":" + size;
        
        try {
            // 1. 先从本地缓存获取
            String localKey = "user_recipe_" + cacheKey;
            Page<RecipeVO> recipePage = (Page<RecipeVO>) recipeListCache.getIfPresent(localKey);
            if (recipePage != null) {
                log.debug("从本地缓存获取用户菜谱列表成功，userId: {}, page: {}, size: {}", userId, page, size);
                return recipePage;
            }
            
            // 2. 本地缓存未命中，从Redis获取
            String redisKey = USER_RECIPE_KEY + cacheKey;
            recipePage = (Page<RecipeVO>) redisTemplate.opsForValue().get(redisKey);
            if (recipePage != null) {
                // 写入本地缓存
                recipeListCache.put(localKey, recipePage);
                log.debug("从Redis缓存获取用户菜谱列表成功，userId: {}, page: {}, size: {}", userId, page, size);
                return recipePage;
            }
            
            log.debug("缓存中未找到用户菜谱列表，userId: {}, page: {}, size: {}", userId, page, size);
            return null;
        } catch (Exception e) {
            log.error("从缓存获取用户菜谱列表失败，userId: {}, page: {}, size: {}", userId, page, size, e);
            return null;
        }
    }

    @Override
    public void evictRecipeCache(Long recipeId) {
        if (recipeId == null) {
            return;
        }
        
        try {
            // 1. 清除本地缓存
            String infoLocalKey = "recipe_info_" + recipeId;
            String detailLocalKey = "recipe_detail_" + recipeId;
            recipeCache.invalidate(infoLocalKey);
            recipeCache.invalidate(detailLocalKey);
            
            // 2. 清除Redis缓存
            String infoRedisKey = RECIPE_INFO_KEY + recipeId;
            String detailRedisKey = RECIPE_DETAIL_KEY + recipeId;
            redisTemplate.delete(infoRedisKey);
            redisTemplate.delete(detailRedisKey);
            
            log.info("清除菜谱缓存成功，recipeId: {}", recipeId);
        } catch (Exception e) {
            log.error("清除菜谱缓存失败，recipeId: {}", recipeId, e);
        }
    }

    @Override
    public void evictUserRecipeCache(Long userId) {
        if (userId == null) {
            return;
        }
        
        try {
            // 清除用户相关的菜谱列表缓存
            // 这里简化处理，实际可以使用模式匹配删除
            String pattern = USER_RECIPE_KEY + userId + ":*";
            redisTemplate.delete(redisTemplate.keys(pattern));
            
            // 清除本地缓存（需要遍历清除，这里简化处理）
            recipeListCache.invalidateAll();
            
            log.info("清除用户菜谱缓存成功，userId: {}", userId);
        } catch (Exception e) {
            log.error("清除用户菜谱缓存失败，userId: {}", userId, e);
        }
    }

    @Override
    public void evictRecipeListCache() {
        try {
            // 清除所有菜谱列表缓存
            String pattern = RECIPE_LIST_KEY + "*";
            redisTemplate.delete(redisTemplate.keys(pattern));
            
            // 清除本地缓存
            recipeListCache.invalidateAll();
            
            log.info("清除菜谱列表缓存成功");
        } catch (Exception e) {
            log.error("清除菜谱列表缓存失败", e);
        }
    }

    @Override
    public String generateRecipeListCacheKey(RecipeQueryRequest queryRequest) {
        if (queryRequest == null) {
            return "default";
        }
        
        StringBuilder keyBuilder = new StringBuilder();
        
        // 添加基本查询参数
        keyBuilder.append("page:").append(queryRequest.getCurrent())
                  .append(":size:").append(queryRequest.getPageSize());
        
        // 添加用户ID
        if (queryRequest.getUserId() != null) {
            keyBuilder.append(":userId:").append(queryRequest.getUserId());
        }
        
        // 添加分类
        if (StringUtils.isNotBlank(queryRequest.getCategory())) {
            keyBuilder.append(":category:").append(queryRequest.getCategory());
        }
        
        // 添加标签（计算hash避免key过长）
        if (queryRequest.getTags() != null && !queryRequest.getTags().isEmpty()) {
            int tagsHash = queryRequest.getTags().hashCode();
            keyBuilder.append(":tags:").append(tagsHash);
        }
        
        // 添加搜索文本
        if (StringUtils.isNotBlank(queryRequest.getSearchText())) {
            int searchHash = queryRequest.getSearchText().hashCode();
            keyBuilder.append(":search:").append(searchHash);
        }
        
        // 添加排序
        if (StringUtils.isNotBlank(queryRequest.getSortField())) {
            keyBuilder.append(":sort:").append(queryRequest.getSortField())
                      .append(":").append(queryRequest.getSortOrder());
        }
        
        return keyBuilder.toString();
    }

    @Override
    public void warmUpRecipeCache(List<Long> recipeIds) {
        if (recipeIds == null || recipeIds.isEmpty()) {
            return;
        }
        
        log.info("开始预热菜谱缓存，数量: {}", recipeIds.size());
        
        // 这里可以异步预热缓存
        // 实际实现中可以从数据库批量查询并缓存
        for (Long recipeId : recipeIds) {
            try {
                // 预热逻辑：从数据库查询并缓存
                // 这里暂时只记录日志，具体实现需要注入RecipeService
                log.debug("预热菜谱缓存，recipeId: {}", recipeId);
            } catch (Exception e) {
                log.error("预热菜谱缓存失败，recipeId: {}", recipeId, e);
            }
        }
        
        log.info("菜谱缓存预热完成");
    }
}