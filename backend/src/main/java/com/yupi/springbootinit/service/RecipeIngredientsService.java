package com.yupi.springbootinit.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.yupi.springbootinit.model.dto.recipeingredients.RecipeIngredientAddRequest;
import com.yupi.springbootinit.model.dto.recipeingredients.RecipeIngredientBatchRequest;
import com.yupi.springbootinit.model.dto.recipeingredients.RecipeIngredientUpdateRequest;
import com.yupi.springbootinit.model.entity.RecipeIngredients;
import com.yupi.springbootinit.model.entity.User;
import com.yupi.springbootinit.model.vo.RecipeIngredientDetailVO;
import com.yupi.springbootinit.model.vo.RecipeIngredientVO;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 菜谱食材关联服务
 *
 * - 负责菜谱与食材关联关系的业务逻辑处理
 * - 提供食材添加、删除、用量计算等功能
 */
public interface RecipeIngredientsService extends IService<RecipeIngredients> {

    /**
     * 为菜谱添加单个食材
     * @param addRequest 添加请求
     * @param loginUser 登录用户
     * @return 关联记录ID
     */
    Long addIngredientToRecipe(RecipeIngredientAddRequest addRequest, User loginUser);

    /**
     * 批量为菜谱添加食材
     * @param batchRequest 批量添加请求
     * @param loginUser 登录用户
     * @return 添加成功的数量
     */
    int batchAddIngredientsToRecipe(RecipeIngredientBatchRequest batchRequest, User loginUser);

    /**
     * 更新菜谱食材信息
     * @param updateRequest 更新请求
     * @param loginUser 登录用户
     */
    void updateRecipeIngredient(RecipeIngredientUpdateRequest updateRequest, User loginUser);

    /**
     * 删除菜谱中的食材
     * @param id 关联记录ID
     * @param loginUser 登录用户
     */
    void removeIngredientFromRecipe(Long id, User loginUser);

    /**
     * 删除菜谱的所有食材
     * @param recipeId 菜谱ID
     * @param loginUser 登录用户
     * @return 删除的数量
     */
    int removeAllIngredientsFromRecipe(Long recipeId, User loginUser);

    /**
     * 获取菜谱的所有食材详情
     * @param recipeId 菜谱ID
     * @return 食材详情列表
     */
    List<RecipeIngredientDetailVO> getRecipeIngredientDetails(Long recipeId);

    /**
     * 获取菜谱的食材列表（简化版）
     * @param recipeId 菜谱ID
     * @return 食材VO列表
     */
    List<RecipeIngredientVO> getRecipeIngredients(Long recipeId);

    /**
     * 按分类获取菜谱食材
     * @param recipeId 菜谱ID
     * @return 分类分组的食材Map
     */
    Map<String, List<RecipeIngredientDetailVO>> getRecipeIngredientsByCategory(Long recipeId);

    /**
     * 根据人数计算食材用量
     * @param recipeId 菜谱ID
     * @param targetServings 目标人份数
     * @return 调整后的食材列表
     */
    List<RecipeIngredientDetailVO> calculateIngredientsForServings(Long recipeId, Integer targetServings);

    /**
     * 计算单个食材的调整用量
     * @param originalQuantity 原始用量
     * @param originalServings 原始人份数
     * @param targetServings 目标人份数
     * @return 调整后的用量
     */
    BigDecimal calculateIngredientQuantity(BigDecimal originalQuantity, Integer originalServings, Integer targetServings);

    /**
     * 使用存储过程批量添加食材
     * @param recipeId 菜谱ID
     * @param ingredients 食材列表
     * @param loginUser 登录用户
     */
    void batchAddUsingStoredProcedure(Long recipeId, List<RecipeIngredientAddRequest> ingredients, User loginUser);

    /**
     * 校验菜谱食材数据
     * @param recipeIngredients 菜谱食材实体
     */
    void validRecipeIngredient(RecipeIngredients recipeIngredients);

    /**
     * 检查菜谱权限
     * @param recipeId 菜谱ID
     * @param loginUser 登录用户
     */
    void checkRecipeAuth(Long recipeId, User loginUser);

    /**
     * 统计食材在多少个菜谱中被使用
     * @param ingredientId 食材ID
     * @return 使用数量
     */
    int countRecipesByIngredient(Long ingredientId);

    /**
     * 复制菜谱的食材到另一个菜谱
     * @param sourceRecipeId 源菜谱ID
     * @param targetRecipeId 目标菜谱ID
     * @param loginUser 登录用户
     * @return 复制的数量
     */
    int copyIngredientsToRecipe(Long sourceRecipeId, Long targetRecipeId, User loginUser);
}