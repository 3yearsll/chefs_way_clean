package com.yupi.springbootinit.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yupi.springbootinit.annotation.AuthCheck;
import com.yupi.springbootinit.common.BaseResponse;
import com.yupi.springbootinit.common.DeleteRequest;
import com.yupi.springbootinit.common.ErrorCode;
import com.yupi.springbootinit.common.ResultUtils;
import com.yupi.springbootinit.exception.BusinessException;
import com.yupi.springbootinit.exception.ThrowUtils;
import com.yupi.springbootinit.model.dto.shoppinglist.ShoppingListAddRequest;
import com.yupi.springbootinit.model.dto.shoppinglist.ShoppingListBatchAddRequest;
import com.yupi.springbootinit.model.dto.shoppinglist.ShoppingListBatchDeleteRequest;
import com.yupi.springbootinit.model.dto.shoppinglist.ShoppingListBatchStatusRequest;
import com.yupi.springbootinit.model.dto.shoppinglist.ShoppingListQueryRequest;
import com.yupi.springbootinit.model.dto.shoppinglist.ShoppingListUpdateRequest;
import com.yupi.springbootinit.model.entity.User;
import com.yupi.springbootinit.model.vo.ShoppingListStatisticsVO;
import com.yupi.springbootinit.model.vo.ShoppingListVO;
import com.yupi.springbootinit.service.ShoppingListService;
import com.yupi.springbootinit.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

/**
 * 购物清单接口
 */
@RestController
@RequestMapping("/shopping-list")
@Slf4j
public class ShoppingListController {

    @Resource
    private ShoppingListService shoppingListService;

    @Resource
    private UserService userService;

    // ============ 基础CRUD操作 ============

    /**
     * 创建购物清单项
     *
     * @param shoppingListAddRequest 创建请求
     * @param request HTTP请求
     * @return 购物清单VO
     */
    @PostMapping("/add")
    @AuthCheck
    public BaseResponse<ShoppingListVO> addShoppingListItem(@RequestBody ShoppingListAddRequest shoppingListAddRequest,
                                                           HttpServletRequest request) {
        if (shoppingListAddRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userService.getLoginUser(request);
        ShoppingListVO shoppingListVO = shoppingListService.createShoppingListItem(shoppingListAddRequest, loginUser);
        return ResultUtils.success(shoppingListVO);
    }

    /**
     * 从菜谱批量添加到购物清单
     *
     * @param batchAddRequest 批量添加请求
     * @param request HTTP请求
     * @return 添加的商品数量
     */
    @PostMapping("/batch-add-from-recipe")
    @AuthCheck
    public BaseResponse<Integer> batchAddFromRecipe(@RequestBody ShoppingListBatchAddRequest batchAddRequest,
                                                   HttpServletRequest request) {
        if (batchAddRequest == null || batchAddRequest.getRecipeId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userService.getLoginUser(request);
        int addedCount = shoppingListService.batchAddFromRecipe(batchAddRequest, loginUser);
        return ResultUtils.success(addedCount);
    }

    /**
     * 更新购物清单项
     *
     * @param shoppingListUpdateRequest 更新请求
     * @param request HTTP请求
     * @return 更新结果
     */
    @PostMapping("/update")
    @AuthCheck
    public BaseResponse<Boolean> updateShoppingListItem(@RequestBody ShoppingListUpdateRequest shoppingListUpdateRequest,
                                                       HttpServletRequest request) {
        if (shoppingListUpdateRequest == null || shoppingListUpdateRequest.getId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userService.getLoginUser(request);
        shoppingListService.updateShoppingListItem(shoppingListUpdateRequest, loginUser);
        return ResultUtils.success(true);
    }

    /**
     * 删除购物清单项
     *
     * @param deleteRequest 删除请求
     * @param request HTTP请求
     * @return 删除结果
     */
    @PostMapping("/delete")
    @AuthCheck
    public BaseResponse<Boolean> deleteShoppingListItem(@RequestBody DeleteRequest deleteRequest,
                                                       HttpServletRequest request) {
        if (deleteRequest == null || deleteRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userService.getLoginUser(request);
        long id = deleteRequest.getId();
        shoppingListService.deleteShoppingListItem(id, loginUser);
        return ResultUtils.success(true);
    }

    /**
     * 批量删除购物清单项
     *
     * @param batchDeleteRequest 批量删除请求
     * @param request HTTP请求
     * @return 删除结果
     */
    @PostMapping("/batch-delete")
    @AuthCheck
    public BaseResponse<Boolean> batchDeleteShoppingListItems(@RequestBody ShoppingListBatchDeleteRequest batchDeleteRequest,
                                                             HttpServletRequest request) {
        if (batchDeleteRequest == null || ObjectUtils.isEmpty(batchDeleteRequest.getIds())) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userService.getLoginUser(request);
        shoppingListService.batchDeleteShoppingListItems(batchDeleteRequest.getIds(), loginUser);
        return ResultUtils.success(true);
    }

    // ============ 购买状态管理 ============

    /**
     * 切换购买状态
     *
     * @param id 购物清单项ID
     * @param request HTTP请求
     * @return 操作结果
     */
    @PostMapping("/toggle-status/{id}")
    @AuthCheck
    public BaseResponse<Boolean> togglePurchaseStatus(@PathVariable Long id,
                                                     HttpServletRequest request) {
        if (id == null || id <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userService.getLoginUser(request);
        shoppingListService.togglePurchaseStatus(id, loginUser);
        return ResultUtils.success(true);
    }

    /**
     * 批量标记购买状态
     *
     * @param batchStatusRequest 批量状态更新请求
     * @param request HTTP请求
     * @return 操作结果
     */
    @PostMapping("/batch-update-status")
    @AuthCheck
    public BaseResponse<Boolean> batchUpdatePurchaseStatus(@RequestBody ShoppingListBatchStatusRequest batchStatusRequest,
                                                          HttpServletRequest request) {
        if (batchStatusRequest == null || ObjectUtils.isEmpty(batchStatusRequest.getIds()) 
            || batchStatusRequest.getIsPurchased() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        if (batchStatusRequest.getIsPurchased() != 0 && batchStatusRequest.getIsPurchased() != 1) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "购买状态只能是0或1");
        }
        User loginUser = userService.getLoginUser(request);
        shoppingListService.batchUpdatePurchaseStatus(batchStatusRequest.getIds(), 
                                                     batchStatusRequest.getIsPurchased(), loginUser);
        return ResultUtils.success(true);
    }

    /**
     * 清除所有已购买项目
     *
     * @param request HTTP请求
     * @return 清除的项目数量
     */
    @PostMapping("/clear-purchased")
    @AuthCheck
    public BaseResponse<Integer> clearPurchasedItems(HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        int clearedCount = shoppingListService.clearPurchasedItems(loginUser);
        return ResultUtils.success(clearedCount);
    }

    // ============ 查询功能 ============

    /**
     * 根据 id 获取购物清单项
     *
     * @param id 购物清单项ID
     * @param request HTTP请求
     * @return 购物清单VO
     */
    @GetMapping("/get")
    @AuthCheck
    public BaseResponse<ShoppingListVO> getShoppingListItemById(long id, HttpServletRequest request) {
        if (id <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userService.getLoginUser(request);
        // 检查权限并获取数据
        shoppingListService.checkShoppingListOwnership(id, loginUser);
        ShoppingListVO shoppingListVO = shoppingListService.getShoppingListVO(id);
        if (shoppingListVO == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
        }
        return ResultUtils.success(shoppingListVO);
    }

    /**
     * 分页获取用户购物清单
     *
     * @param shoppingListQueryRequest 查询请求
     * @param request HTTP请求
     * @return 分页结果
     */
    @PostMapping("/list/page")
    @AuthCheck
    public BaseResponse<Page<ShoppingListVO>> listShoppingListByPage(@RequestBody ShoppingListQueryRequest shoppingListQueryRequest,
                                                                    HttpServletRequest request) {
        long current = shoppingListQueryRequest.getCurrent();
        long size = shoppingListQueryRequest.getPageSize();
        // 限制爬虫
        ThrowUtils.throwIf(size > 20, ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getLoginUser(request);
        Page<ShoppingListVO> shoppingListVOPage = shoppingListService.getShoppingListPage(shoppingListQueryRequest, loginUser);
        return ResultUtils.success(shoppingListVOPage);
    }

    /**
     * 根据用户ID分页获取购物清单（简化版）
     *
     * @param userId 用户ID
     * @param current 当前页码
     * @param pageSize 每页大小
     * @return 分页结果
     */
    @GetMapping("/list/user/{userId}")
    @AuthCheck
    public BaseResponse<Page<ShoppingListVO>> listShoppingListByUserId(@PathVariable Long userId,
                                                                      @RequestParam(defaultValue = "1") long current,
                                                                      @RequestParam(defaultValue = "10") long pageSize) {
        if (userId == null || userId <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户ID不能为空");
        }
        Page<ShoppingListVO> shoppingListVOPage = shoppingListService.getShoppingListByUserId(userId, current, pageSize);
        return ResultUtils.success(shoppingListVOPage);
    }

    /**
     * 获取用户购物清单（按状态分组）
     *
     * @param request HTTP请求
     * @return 按状态分组的购物清单
     */
    @GetMapping("/list/by-status")
    @AuthCheck
    public BaseResponse<Map<String, List<ShoppingListVO>>> getShoppingListByStatus(HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        Map<String, List<ShoppingListVO>> result = shoppingListService.getShoppingListByStatus(loginUser);
        return ResultUtils.success(result);
    }

    /**
     * 按分类获取购物清单
     *
     * @param request HTTP请求
     * @return 按分类分组的购物清单
     */
    @GetMapping("/list/by-category")
    @AuthCheck
    public BaseResponse<Map<String, List<ShoppingListVO>>> getShoppingListByCategory(HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        Map<String, List<ShoppingListVO>> result = shoppingListService.getShoppingListByCategory(loginUser);
        return ResultUtils.success(result);
    }

    // ============ 统计功能 ============

    /**
     * 获取购物清单统计信息
     *
     * @param request HTTP请求
     * @return 统计信息VO
     */
    @GetMapping("/statistics")
    @AuthCheck
    public BaseResponse<ShoppingListStatisticsVO> getShoppingListStatistics(HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        ShoppingListStatisticsVO statisticsVO = shoppingListService.getShoppingListStatistics(loginUser);
        return ResultUtils.success(statisticsVO);
    }

    // ============ 辅助功能 ============

    /**
     * 单位转换
     *
     * @param quantity 数量
     * @param fromUnit 原单位
     * @param toUnit 目标单位
     * @return 转换后的数量
     */
    @GetMapping("/convert-unit")
    public BaseResponse<String> convertUnit(@RequestParam String quantity,
                                          @RequestParam String fromUnit,
                                          @RequestParam String toUnit) {
        try {
            java.math.BigDecimal quantityBd = new java.math.BigDecimal(quantity);
            java.math.BigDecimal result = shoppingListService.convertUnit(quantityBd, fromUnit, toUnit);
            return ResultUtils.success(result.toString());
        } catch (NumberFormatException e) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "数量格式错误");
        }
    }
}
