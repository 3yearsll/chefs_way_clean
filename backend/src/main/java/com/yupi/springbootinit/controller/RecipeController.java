package com.yupi.springbootinit.controller;

import cn.hutool.core.util.ObjUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yupi.springbootinit.annotation.AuthCheck;
import com.yupi.springbootinit.common.BaseResponse;
import com.yupi.springbootinit.common.DeleteRequest;
import com.yupi.springbootinit.common.ErrorCode;
import com.yupi.springbootinit.common.ResultUtils;
import com.yupi.springbootinit.constant.UserConstant;
import com.yupi.springbootinit.exception.BusinessException;
import com.yupi.springbootinit.exception.ThrowUtils;
import com.yupi.springbootinit.model.dto.recipe.*;
import com.yupi.springbootinit.model.entity.Recipe;
import com.yupi.springbootinit.model.entity.User;
import com.yupi.springbootinit.model.vo.RecipeVO;
import com.yupi.springbootinit.model.vo.RecipeDetailVO;
import com.yupi.springbootinit.model.vo.RecipeStepVO;
import com.yupi.springbootinit.service.RecipeService;
import com.yupi.springbootinit.service.RecipeStepService;
import com.yupi.springbootinit.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.List;

/**
 * 菜谱接口 (MVP版本 - 本地编辑 + 批量保存)
 *
 * @author cxw
 */
@RestController
@RequestMapping("/recipe")
@Slf4j
public class RecipeController {

    @Resource
    private RecipeService recipeService;

    @Resource
    private RecipeStepService recipeStepService;

    @Resource
    private UserService userService;

    // region 菜谱 CRUD

    /**
     * 创建菜谱
     *
     * @param recipeAddRequest 菜谱创建请求
     * @param request HTTP请求
     * @return 创建的菜谱信息
     */
    @PostMapping("/add")
    public BaseResponse<RecipeVO> addRecipe(@RequestBody RecipeAddRequest recipeAddRequest, 
                                           HttpServletRequest request) {
        if (recipeAddRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        
        // 获取当前登录用户
        User loginUser = userService.getLoginUser(request);
        
        // 创建菜谱
        RecipeVO recipeVO = recipeService.createRecipe(recipeAddRequest, loginUser);
        
        return ResultUtils.success(recipeVO);
    }

    /**
     * 更新菜谱（仅更新菜谱元信息，不包含步骤）
     *
     * @param recipeUpdateRequest 菜谱更新请求
     * @param request HTTP请求
     * @return 是否更新成功
     */
    @PostMapping("/update")
    public BaseResponse<Boolean> updateRecipe(@RequestBody RecipeUpdateRequest recipeUpdateRequest, 
                                             HttpServletRequest request) {
        if (recipeUpdateRequest == null || recipeUpdateRequest.getId() == null || recipeUpdateRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        
        // 获取当前登录用户
        User loginUser = userService.getLoginUser(request);
        
        // 更新菜谱
        recipeService.editRecipe(recipeUpdateRequest, loginUser);
        
        return ResultUtils.success(true);
    }

    /**
     * 删除菜谱（包括所有步骤）
     *
     * @param deleteRequest 删除请求
     * @param request HTTP请求
     * @return 是否删除成功
     */
    @PostMapping("/delete")
    public BaseResponse<Boolean> deleteRecipe(@RequestBody DeleteRequest deleteRequest, 
                                             HttpServletRequest request) {
        if (deleteRequest == null || deleteRequest.getId() == null || deleteRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        
        // 获取当前登录用户
        User loginUser = userService.getLoginUser(request);
        
        // 删除菜谱
        recipeService.deleteRecipe(deleteRequest.getId(), loginUser);
        
        return ResultUtils.success(true);
    }

    /**
     * 根据ID获取菜谱详情（包含步骤）- 使用缓存优化
     *
     * @param id 菜谱ID
     * @param request HTTP请求
     * @return 菜谱详情信息
     */
    @GetMapping("/get/{id}")
    public BaseResponse<RecipeDetailVO> getRecipe(@PathVariable Long id, HttpServletRequest request) {
        if (id == null || id <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        
        // 获取当前登录用户
        User loginUser = userService.getLoginUser(request);
        
        // 获取菜谱基本信息
        Recipe recipe = recipeService.getById(id);
        ThrowUtils.throwIf(recipe == null, ErrorCode.NOT_FOUND_ERROR);
        
        // 转换为VO
        RecipeVO recipeVO = recipeService.getRecipeVO(recipe);
        
        // 获取步骤列表
        List<RecipeStepVO> steps = recipeStepService.listRecipeSteps(id, loginUser);
        
        // 组装详情VO
        RecipeDetailVO recipeDetailVO = new RecipeDetailVO();
        BeanUtils.copyProperties(recipeVO, recipeDetailVO);
        recipeDetailVO.setSteps(steps);
        
        return ResultUtils.success(recipeDetailVO);
    }

    /**
     * 分页获取菜谱列表
     *
     * @param recipeQueryRequest 查询请求
     * @param request HTTP请求
     * @return 分页菜谱列表
     */
    @PostMapping("/list/page")
    public BaseResponse<Page<RecipeVO>> listRecipes(@RequestBody RecipeQueryRequest recipeQueryRequest, 
                                                   HttpServletRequest request) {
        if (recipeQueryRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        
        long current = recipeQueryRequest.getCurrent();
        long size = recipeQueryRequest.getPageSize();
        
        // 限制爬虫
        ThrowUtils.throwIf(size > 40, ErrorCode.PARAMS_ERROR);
        
        // 使用带缓存的分页查询方法
        Page<RecipeVO> recipeVOPage = recipeService.listRecipeVOByPage(recipeQueryRequest);
        
        return ResultUtils.success(recipeVOPage);
    }

    // endregion

    // region 菜谱步骤操作 (MVP - 批量保存)

    /**
     * 获取菜谱的所有步骤（用于编辑页面加载）
     *
     * @param recipeId 菜谱ID
     * @param request HTTP请求
     * @return 步骤列表
     */
    @GetMapping("/{recipeId}/steps")
    public BaseResponse<List<RecipeStepVO>> getRecipeSteps(@PathVariable Long recipeId, 
                                                          HttpServletRequest request) {
        if (recipeId == null || recipeId <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        
        // 获取当前登录用户
        User loginUser = userService.getLoginUser(request);
        
        // 获取步骤列表
        List<RecipeStepVO> steps = recipeStepService.listRecipeSteps(recipeId, loginUser);
        
        return ResultUtils.success(steps);
    }

    /**
     * 批量保存菜谱步骤（MVP核心功能）
     * - 前端本地编辑所有步骤后，一次性提交保存
     * - 支持新增、更新、删除、重排序操作
     *
     * @param recipeId 菜谱ID
     * @param request 批量保存请求
     * @param httpRequest HTTP请求
     * @return 保存后的步骤列表
     */
    @PostMapping("/{recipeId}/steps/save")
    public BaseResponse<List<RecipeStepVO>> saveRecipeSteps(@PathVariable Long recipeId,
                                                           @RequestBody RecipeStepBulkSaveRequest request,
                                                           HttpServletRequest httpRequest) {
        if (recipeId == null || recipeId <= 0 || request == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        
        // 验证请求中的recipeId与路径参数一致
        if (request.getRecipeId() == null) {
            request.setRecipeId(recipeId);
        } else if (!recipeId.equals(request.getRecipeId())) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "路径中的菜谱ID与请求体中的不一致");
        }
        
        // 获取当前登录用户
        User loginUser = userService.getLoginUser(httpRequest);

        // 调试日志：记录解析后的请求信息
        log.debug("批量保存步骤 - recipeId: {}, items数量: {}",
            recipeId, request.getItems() != null ? request.getItems().size() : 0);
        if (request.getItems() != null && !request.getItems().isEmpty()) {
            log.debug("首个步骤示例 - title: {}, parallelizable: {}, positionX: {}, positionY: {}",
                request.getItems().get(0).getTitle(),
                request.getItems().get(0).getParallelizable(),
                request.getItems().get(0).getPositionX(),
                request.getItems().get(0).getPositionY());
        }

        // 批量保存步骤
        List<RecipeStepVO> result = recipeStepService.saveRecipeSteps(request, loginUser);
        
        return ResultUtils.success(result);
    }

    // endregion

    // region 管理员功能

    /**
     * 分页获取菜谱列表（管理员）
     *
     * @param recipeQueryRequest 查询请求
     * @param request HTTP请求
     * @return 分页菜谱列表
     */
    @PostMapping("/list/page/admin")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Page<RecipeVO>> listRecipesByAdmin(@RequestBody RecipeQueryRequest recipeQueryRequest,
                                                          HttpServletRequest request) {
        if (recipeQueryRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        
        long current = recipeQueryRequest.getCurrent();
        long size = recipeQueryRequest.getPageSize();
        
        // 管理员可以查看更多
        ThrowUtils.throwIf(size > 100, ErrorCode.PARAMS_ERROR);
        
        // 使用带缓存的分页查询方法
        Page<RecipeVO> recipeVOPage = recipeService.listRecipeVOByPage(recipeQueryRequest);
        
        return ResultUtils.success(recipeVOPage);
    }

    /**
     * 删除菜谱（管理员）
     *
     * @param deleteRequest 删除请求
     * @param request HTTP请求
     * @return 是否删除成功
     */
    @PostMapping("/delete/admin")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Boolean> deleteRecipeByAdmin(@RequestBody DeleteRequest deleteRequest,
                                                    HttpServletRequest request) {
        if (deleteRequest == null || deleteRequest.getId() == null || deleteRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        
        // 获取当前登录用户
        User loginUser = userService.getLoginUser(request);
        
        // 删除菜谱（管理员权限在service层处理）
        recipeService.deleteRecipe(deleteRequest.getId(), loginUser);
        
        return ResultUtils.success(true);
    }

    // endregion

    /**
     * 用户上传菜谱封面
     * @param multipartFile
     * @param recipeCoverRequest
     * @param request
     * @return
     * @throws IOException
     */
    @PostMapping("/upload/cover")
    public BaseResponse<String> uploadRecipeCover(@RequestPart("file") MultipartFile multipartFile, RecipeCoverRequest recipeCoverRequest, HttpServletRequest request) throws IOException {
        ThrowUtils.throwIf(ObjUtil.isNull(recipeCoverRequest),ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getLoginUser(request);
        String result = recipeService.updateRecipeCover(multipartFile, recipeCoverRequest, loginUser);
        return ResultUtils.success(result);
    }

    /**
     * 获取包含食材信息的菜谱详情
     *
     * @param id 菜谱ID
     * @return 包含食材信息的菜谱VO
     */
    @GetMapping("/get/with-ingredients/{id}")
    public BaseResponse<RecipeVO> getRecipeWithIngredients(@PathVariable Long id) {
        if (id == null || id <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        
        RecipeVO recipeVO = recipeService.getRecipeVOWithIngredients(id);
        ThrowUtils.throwIf(recipeVO == null, ErrorCode.NOT_FOUND_ERROR);
        
        return ResultUtils.success(recipeVO);
    }

    /**
     * 获取所有菜谱的简化列表（用于菜单规划）
     * 注意：为简化实现，暂时返回所有菜谱。后续可根据用户ID过滤。
     *
     * @param request HTTP请求
     * @return 简化的菜谱列表
     */
    @GetMapping("/my-recipes/simple")
    public BaseResponse<List<RecipeVO>> getMyRecipesSimple(HttpServletRequest request) {
        // 获取当前登录用户（可选，MVP阶段可能不需要）
        // User loginUser = userService.getLoginUser(request);
        
        // 查询所有菜谱的简化信息
        List<RecipeVO> recipes = recipeService.getAllRecipesSimple();
        
        return ResultUtils.success(recipes);
    }
}
