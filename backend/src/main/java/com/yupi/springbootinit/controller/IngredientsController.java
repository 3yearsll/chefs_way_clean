package com.yupi.springbootinit.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yupi.springbootinit.annotation.AuthCheck;
import com.yupi.springbootinit.common.BaseResponse;
import com.yupi.springbootinit.common.DeleteRequest;
import com.yupi.springbootinit.common.ErrorCode;
import com.yupi.springbootinit.common.ResultUtils;
import com.yupi.springbootinit.constant.UserConstant;
import com.yupi.springbootinit.exception.BusinessException;
import com.yupi.springbootinit.exception.ThrowUtils;
import com.yupi.springbootinit.model.dto.ingredients.IngredientAddRequest;
import com.yupi.springbootinit.model.dto.ingredients.IngredientQueryRequest;
import com.yupi.springbootinit.model.dto.ingredients.IngredientUpdateRequest;
import com.yupi.springbootinit.model.entity.Ingredients;
import com.yupi.springbootinit.model.entity.User;
import com.yupi.springbootinit.model.vo.IngredientVO;
import com.yupi.springbootinit.service.IngredientsService;
import com.yupi.springbootinit.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * 食材接口
 */
@RestController
@RequestMapping("/ingredients")
@Slf4j
public class IngredientsController {

    @Resource
    private IngredientsService ingredientsService;

    @Resource
    private UserService userService;

    /**
     * 创建食材
     *
     * @param ingredientAddRequest 创建请求
     * @param request HTTP请求
     * @return 食材VO
     */
    @PostMapping("/add")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<IngredientVO> addIngredient(@RequestBody IngredientAddRequest ingredientAddRequest,
                                                   HttpServletRequest request) {
        if (ingredientAddRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userService.getLoginUser(request);
        IngredientVO ingredientVO = ingredientsService.createIngredient(ingredientAddRequest, loginUser);
        return ResultUtils.success(ingredientVO);
    }

    /**
     * 删除食材
     *
     * @param deleteRequest 删除请求
     * @param request HTTP请求
     * @return 删除结果
     */
    @PostMapping("/delete")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Boolean> deleteIngredient(@RequestBody DeleteRequest deleteRequest,
                                                 HttpServletRequest request) {
        if (deleteRequest == null || deleteRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userService.getLoginUser(request);
        long id = deleteRequest.getId();
        
        // 检查食材是否可以删除
        if (!ingredientsService.canDeleteIngredient(id)) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "该食材正在被菜谱使用，无法删除");
        }
        
        ingredientsService.deleteIngredient(id, loginUser);
        return ResultUtils.success(true);
    }

    /**
     * 更新食材
     *
     * @param ingredientUpdateRequest 更新请求
     * @param request HTTP请求
     * @return 更新结果
     */
    @PostMapping("/update")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Boolean> updateIngredient(@RequestBody IngredientUpdateRequest ingredientUpdateRequest,
                                                 HttpServletRequest request) {
        if (ingredientUpdateRequest == null || ingredientUpdateRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userService.getLoginUser(request);
        ingredientsService.updateIngredient(ingredientUpdateRequest, loginUser);
        return ResultUtils.success(true);
    }

    /**
     * 根据 id 获取食材
     *
     * @param id 食材ID
     * @return 食材VO
     */
    @GetMapping("/get")
    public BaseResponse<IngredientVO> getIngredientById(long id) {
        if (id <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        IngredientVO ingredientVO = ingredientsService.getIngredientVO(id);
        if (ingredientVO == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
        }
        return ResultUtils.success(ingredientVO);
    }

    /**
     * 分页获取食材列表（仅管理员）
     *
     * @param ingredientQueryRequest 查询请求
     * @param request HTTP请求
     * @return 分页结果
     */
    @PostMapping("/list/page")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Page<IngredientVO>> listIngredientByPage(@RequestBody IngredientQueryRequest ingredientQueryRequest,
                                                                HttpServletRequest request) {
        long current = ingredientQueryRequest.getCurrent();
        long size = ingredientQueryRequest.getPageSize();
        // 限制爬虫
        ThrowUtils.throwIf(size > 20, ErrorCode.PARAMS_ERROR);
        Page<Ingredients> ingredientPage = ingredientsService.page(new Page<>(current, size),
                ingredientsService.getQueryWrapper(ingredientQueryRequest));
        return ResultUtils.success(ingredientsService.getIngredientVOPage(ingredientPage));
    }

    /**
     * 分页获取食材列表（给用户）
     *
     * @param ingredientQueryRequest 查询请求
     * @return 分页结果
     */
    @PostMapping("/list/page/vo")
    public BaseResponse<Page<IngredientVO>> listIngredientVOByPage(@RequestBody IngredientQueryRequest ingredientQueryRequest) {
        long current = ingredientQueryRequest.getCurrent();
        long size = ingredientQueryRequest.getPageSize();
        // 限制爬虫
        ThrowUtils.throwIf(size > 20, ErrorCode.PARAMS_ERROR);
        Page<Ingredients> ingredientPage = ingredientsService.page(new Page<>(current, size),
                ingredientsService.getQueryWrapper(ingredientQueryRequest));
        return ResultUtils.success(ingredientsService.getIngredientVOPage(ingredientPage));
    }

    /**
     * 根据分类获取食材列表
     *
     * @param category 食材分类
     * @return 食材列表
     */
    @GetMapping("/list/category")
    public BaseResponse<List<IngredientVO>> getIngredientsByCategory(@RequestParam String category) {
        List<IngredientVO> ingredients = ingredientsService.getIngredientsByCategory(category);
        return ResultUtils.success(ingredients);
    }

    /**
     * 根据名称搜索食材
     *
     * @param name 食材名称关键词
     * @return 食材列表
     */
    @GetMapping("/search")
    public BaseResponse<List<IngredientVO>> searchIngredientsByName(@RequestParam String name) {
        List<IngredientVO> ingredients = ingredientsService.searchIngredientsByName(name);
        return ResultUtils.success(ingredients);
    }

    /**
     * 获取所有食材分类
     *
     * @return 分类列表
     */
    @GetMapping("/categories")
    public BaseResponse<List<String>> getAllCategories() {
        List<String> categories = ingredientsService.getAllCategories();
        return ResultUtils.success(categories);
    }

    /**
     * 获取所有计量单位
     *
     * @return 单位列表
     */
    @GetMapping("/units")
    public BaseResponse<List<String>> getAllUnits() {
        List<String> units = ingredientsService.getAllUnits();
        return ResultUtils.success(units);
    }

    /**
     * 检查食材是否可以删除
     *
     * @param id 食材ID
     * @return 是否可以删除
     */
    @GetMapping("/can-delete")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Boolean> canDeleteIngredient(@RequestParam Long id) {
        if (id == null || id <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        boolean canDelete = ingredientsService.canDeleteIngredient(id);
        return ResultUtils.success(canDelete);
    }

    /**
     * 获取食材总数量（用于缓存同步检查）
     *
     * @return 食材总数量
     */
    @GetMapping("/count")
    public BaseResponse<Long> getIngredientsCount() {
        long count = ingredientsService.getIngredientsCount();
        return ResultUtils.success(count);
    }

    /**
     * 获取所有食材列表（用于缓存同步）
     *
     * @return 所有食材列表
     */
    @GetMapping("/all")
    public BaseResponse<List<IngredientVO>> getAllIngredients() {
        List<IngredientVO> ingredients = ingredientsService.getAllIngredients();
        return ResultUtils.success(ingredients);
    }
}