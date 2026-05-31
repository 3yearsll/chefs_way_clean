package com.yupi.springbootinit.controller;

import com.yupi.springbootinit.common.BaseResponse;
import com.yupi.springbootinit.common.DeleteRequest;
import com.yupi.springbootinit.common.ErrorCode;
import com.yupi.springbootinit.common.ResultUtils;
import com.yupi.springbootinit.exception.BusinessException;
import com.yupi.springbootinit.model.dto.recipeingredients.RecipeIngredientAddRequest;
import com.yupi.springbootinit.model.dto.recipeingredients.RecipeIngredientBatchRequest;
import com.yupi.springbootinit.model.dto.recipeingredients.RecipeIngredientUpdateRequest;
import com.yupi.springbootinit.model.entity.User;
import com.yupi.springbootinit.model.vo.RecipeIngredientDetailVO;
import com.yupi.springbootinit.model.vo.RecipeIngredientVO;
import com.yupi.springbootinit.service.RecipeIngredientsService;
import com.yupi.springbootinit.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

/**
 * 菜谱食材关联接口
 */
@RestController
@RequestMapping("/recipe-ingredients")
@Slf4j
public class RecipeIngredientsController {

    @Resource
    private RecipeIngredientsService recipeIngredientsService;

    @Resource
    private UserService userService;

    /**
     * 为菜谱添加食材
     *
     * @param addRequest 添加请求
     * @param request HTTP请求
     * @return 关联记录ID
     */
    @PostMapping("/add")
    public BaseResponse<Long> addIngredientToRecipe(@RequestBody RecipeIngredientAddRequest addRequest,
                                                   HttpServletRequest request) {
        if (addRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userService.getLoginUser(request);
        Long id = recipeIngredientsService.addIngredientToRecipe(addRequest, loginUser);
        return ResultUtils.success(id);
    }

    /**
     * 批量为菜谱添加食材
     *
     * @param batchRequest 批量添加请求
     * @param request HTTP请求
     * @return 添加成功的数量
     */
    @PostMapping("/batch-add")
    public BaseResponse<Integer> batchAddIngredientsToRecipe(@RequestBody RecipeIngredientBatchRequest batchRequest,
                                                            HttpServletRequest request) {
        if (batchRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userService.getLoginUser(request);
        int count = recipeIngredientsService.batchAddIngredientsToRecipe(batchRequest, loginUser);
        return ResultUtils.success(count);
    }

    /**
     * 更新菜谱食材信息
     *
     * @param updateRequest 更新请求
     * @param request HTTP请求
     * @return 更新结果
     */
    @PostMapping("/update")
    public BaseResponse<Boolean> updateRecipeIngredient(@RequestBody RecipeIngredientUpdateRequest updateRequest,
                                                       HttpServletRequest request) {
        if (updateRequest == null || updateRequest.getId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userService.getLoginUser(request);
        recipeIngredientsService.updateRecipeIngredient(updateRequest, loginUser);
        return ResultUtils.success(true);
    }

    /**
     * 删除菜谱中的食材
     *
     * @param deleteRequest 删除请求
     * @param request HTTP请求
     * @return 删除结果
     */
    @PostMapping("/delete")
    public BaseResponse<Boolean> removeIngredientFromRecipe(@RequestBody DeleteRequest deleteRequest,
                                                           HttpServletRequest request) {
        if (deleteRequest == null || deleteRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userService.getLoginUser(request);
        recipeIngredientsService.removeIngredientFromRecipe(deleteRequest.getId(), loginUser);
        return ResultUtils.success(true);
    }

    /**
     * 删除菜谱的所有食材
     *
     * @param recipeId 菜谱ID
     * @param request HTTP请求
     * @return 删除的数量
     */
    @PostMapping("/delete-all")
    public BaseResponse<Integer> removeAllIngredientsFromRecipe(@RequestParam Long recipeId,
                                                               HttpServletRequest request) {
        if (recipeId == null || recipeId <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userService.getLoginUser(request);
        int count = recipeIngredientsService.removeAllIngredientsFromRecipe(recipeId, loginUser);
        return ResultUtils.success(count);
    }

    /**
     * 获取菜谱的所有食材详情
     *
     * @param recipeId 菜谱ID
     * @return 食材详情列表
     */
    @GetMapping("/details")
    public BaseResponse<List<RecipeIngredientDetailVO>> getRecipeIngredientDetails(@RequestParam Long recipeId) {
        if (recipeId == null || recipeId <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        List<RecipeIngredientDetailVO> details = recipeIngredientsService.getRecipeIngredientDetails(recipeId);
        return ResultUtils.success(details);
    }

    /**
     * 获取菜谱的食材列表（简化版）
     *
     * @param recipeId 菜谱ID
     * @return 食材VO列表
     */
    @GetMapping("/list")
    public BaseResponse<List<RecipeIngredientVO>> getRecipeIngredients(@RequestParam Long recipeId) {
        if (recipeId == null || recipeId <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        List<RecipeIngredientVO> ingredients = recipeIngredientsService.getRecipeIngredients(recipeId);
        return ResultUtils.success(ingredients);
    }

    /**
     * 按分类获取菜谱食材
     *
     * @param recipeId 菜谱ID
     * @return 分类分组的食材Map
     */
    @GetMapping("/by-category")
    public BaseResponse<Map<String, List<RecipeIngredientDetailVO>>> getRecipeIngredientsByCategory(@RequestParam Long recipeId) {
        if (recipeId == null || recipeId <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        Map<String, List<RecipeIngredientDetailVO>> ingredientsByCategory = 
                recipeIngredientsService.getRecipeIngredientsByCategory(recipeId);
        return ResultUtils.success(ingredientsByCategory);
    }

    /**
     * 根据人数计算食材用量
     *
     * @param recipeId 菜谱ID
     * @param targetServings 目标人份数
     * @return 调整后的食材列表
     */
    @GetMapping("/calculate-servings")
    public BaseResponse<List<RecipeIngredientDetailVO>> calculateIngredientsForServings(@RequestParam Long recipeId,
                                                                                       @RequestParam Integer targetServings) {
        if (recipeId == null || recipeId <= 0 || targetServings == null || targetServings <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        List<RecipeIngredientDetailVO> adjustedIngredients = 
                recipeIngredientsService.calculateIngredientsForServings(recipeId, targetServings);
        return ResultUtils.success(adjustedIngredients);
    }

    /**
     * 复制菜谱的食材到另一个菜谱
     *
     * @param sourceRecipeId 源菜谱ID
     * @param targetRecipeId 目标菜谱ID
     * @param request HTTP请求
     * @return 复制的数量
     */
    @PostMapping("/copy")
    public BaseResponse<Integer> copyIngredientsToRecipe(@RequestParam Long sourceRecipeId,
                                                        @RequestParam Long targetRecipeId,
                                                        HttpServletRequest request) {
        if (sourceRecipeId == null || sourceRecipeId <= 0 || targetRecipeId == null || targetRecipeId <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        if (sourceRecipeId.equals(targetRecipeId)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "源菜谱和目标菜谱不能相同");
        }
        User loginUser = userService.getLoginUser(request);
        int count = recipeIngredientsService.copyIngredientsToRecipe(sourceRecipeId, targetRecipeId, loginUser);
        return ResultUtils.success(count);
    }

    /**
     * 使用存储过程批量添加食材
     *
     * @param recipeId 菜谱ID
     * @param batchRequest 批量请求
     * @param request HTTP请求
     * @return 操作结果
     */
    @PostMapping("/batch-add-sp")
    public BaseResponse<Boolean> batchAddUsingStoredProcedure(@RequestParam Long recipeId,
                                                             @RequestBody RecipeIngredientBatchRequest batchRequest,
                                                             HttpServletRequest request) {
        if (recipeId == null || recipeId <= 0 || batchRequest == null || batchRequest.getIngredients() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userService.getLoginUser(request);
        recipeIngredientsService.batchAddUsingStoredProcedure(recipeId, batchRequest.getIngredients(), loginUser);
        return ResultUtils.success(true);
    }

    /**
     * 统计食材在多少个菜谱中被使用
     *
     * @param ingredientId 食材ID
     * @return 使用数量
     */
    @GetMapping("/count-usage")
    public BaseResponse<Integer> countRecipesByIngredient(@RequestParam Long ingredientId) {
        if (ingredientId == null || ingredientId <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        int count = recipeIngredientsService.countRecipesByIngredient(ingredientId);
        return ResultUtils.success(count);
    }
}