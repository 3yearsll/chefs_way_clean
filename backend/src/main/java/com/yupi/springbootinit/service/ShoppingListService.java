package com.yupi.springbootinit.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.yupi.springbootinit.model.dto.shoppinglist.ShoppingListAddRequest;
import com.yupi.springbootinit.model.dto.shoppinglist.ShoppingListBatchAddRequest;
import com.yupi.springbootinit.model.dto.shoppinglist.ShoppingListQueryRequest;
import com.yupi.springbootinit.model.dto.shoppinglist.ShoppingListUpdateRequest;
import com.yupi.springbootinit.model.entity.ShoppingList;
import com.yupi.springbootinit.model.entity.User;
import com.yupi.springbootinit.model.vo.ShoppingListStatisticsVO;
import com.yupi.springbootinit.model.vo.ShoppingListVO;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 购物清单管理服务
 *
 * - 负责购物清单的业务逻辑处理
 * - 提供购物清单的增删改查、状态管理、统计等功能
 */
public interface ShoppingListService extends IService<ShoppingList> {

    // ============ 基础CRUD操作 ============

    /**
     * 创建购物清单项
     * @param request 添加请求
     * @param loginUser 登录用户
     * @return 购物清单VO
     */
    ShoppingListVO createShoppingListItem(ShoppingListAddRequest request, User loginUser);

    /**
     * 从菜谱批量添加到购物清单
     * @param request 批量添加请求
     * @param loginUser 登录用户
     * @return 添加的商品数量
     */
    int batchAddFromRecipe(ShoppingListBatchAddRequest request, User loginUser);

    /**
     * 更新购物清单项
     * @param request 更新请求
     * @param loginUser 登录用户
     */
    void updateShoppingListItem(ShoppingListUpdateRequest request, User loginUser);

    /**
     * 删除购物清单项
     * @param id 购物清单项ID
     * @param loginUser 登录用户
     */
    void deleteShoppingListItem(Long id, User loginUser);

    /**
     * 批量删除购物清单项
     * @param ids 购物清单项ID列表
     * @param loginUser 登录用户
     */
    void batchDeleteShoppingListItems(List<Long> ids, User loginUser);

    // ============ 购买状态管理 ============

    /**
     * 切换购买状态
     * @param id 购物清单项ID
     * @param loginUser 登录用户
     */
    void togglePurchaseStatus(Long id, User loginUser);

    /**
     * 批量标记购买状态
     * @param ids 购物清单项ID列表
     * @param isPurchased 购买状态：0-未购买，1-已购买
     * @param loginUser 登录用户
     */
    void batchUpdatePurchaseStatus(List<Long> ids, Integer isPurchased, User loginUser);

    /**
     * 清除所有已购买项目
     * @param loginUser 登录用户
     * @return 清除的项目数量
     */
    int clearPurchasedItems(User loginUser);


    // ============ 查询功能 ============

    /**
     * 根据ID获取购物清单VO
     * @param id 购物清单项ID
     * @return 购物清单VO
     */
    ShoppingListVO getShoppingListVO(Long id);

    /**
     * 实体转VO
     * @param shoppingList 购物清单实体
     * @return 购物清单VO
     */
    ShoppingListVO getShoppingListVO(ShoppingList shoppingList);

    /**
     * 分页查询用户购物清单
     * @param request 查询请求
     * @param loginUser 登录用户
     * @return 分页数据
     */
    Page<ShoppingListVO> getShoppingListPage(ShoppingListQueryRequest request, User loginUser);

    /**
     * 根据用户ID分页查询购物清单（简化版）
     * @param userId 用户ID
     * @param current 当前页码
     * @param pageSize 每页大小
     * @return 分页数据
     */
    Page<ShoppingListVO> getShoppingListByUserId(Long userId, long current, long pageSize);

    /**
     * 获取用户购物清单（按状态分组）
     * @param loginUser 登录用户
     * @return 按状态分组的购物清单
     */
    Map<String, List<ShoppingListVO>> getShoppingListByStatus(User loginUser);

    /**
     * 按分类获取购物清单
     * @param loginUser 登录用户
     * @return 按分类分组的购物清单
     */
    Map<String, List<ShoppingListVO>> getShoppingListByCategory(User loginUser);

    // ============ 统计功能 ============

    /**
     * 获取购物清单统计信息
     * @param loginUser 登录用户
     * @return 统计信息VO
     */
    ShoppingListStatisticsVO getShoppingListStatistics(User loginUser);

    // ============ 辅助功能 ============

    /**
     * 获取查询条件
     * @param request 查询请求
     * @return 查询条件
     */
    QueryWrapper<ShoppingList> getQueryWrapper(ShoppingListQueryRequest request);

    /**
     * 分页获取购物清单VO列表
     * @param shoppingListPage 分页数据
     * @return VO分页数据
     */
    Page<ShoppingListVO> getShoppingListVOPage(Page<ShoppingList> shoppingListPage);

    /**
     * 校验购物清单数据
     * @param shoppingList 购物清单实体
     */
    void validShoppingListItem(ShoppingList shoppingList);

    /**
     * 单位转换（g ↔ kg）
     * @param quantity 原数量
     * @param fromUnit 原单位
     * @param toUnit 目标单位
     * @return 转换后的数量
     */
    BigDecimal convertUnit(BigDecimal quantity, String fromUnit, String toUnit);

    /**
     * 检查用户权限（是否为购物清单项的所有者）
     * @param shoppingListId 购物清单项ID
     * @param loginUser 登录用户
     * @return 购物清单实体
     */
    ShoppingList checkShoppingListOwnership(Long shoppingListId, User loginUser);
}
