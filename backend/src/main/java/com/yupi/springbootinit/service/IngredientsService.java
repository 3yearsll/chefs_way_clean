package com.yupi.springbootinit.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.yupi.springbootinit.model.dto.ingredients.IngredientAddRequest;
import com.yupi.springbootinit.model.dto.ingredients.IngredientQueryRequest;
import com.yupi.springbootinit.model.dto.ingredients.IngredientUpdateRequest;
import com.yupi.springbootinit.model.entity.Ingredients;
import com.yupi.springbootinit.model.entity.User;
import com.yupi.springbootinit.model.vo.IngredientVO;

import java.util.List;

/**
 * 食材管理服务
 *
 * - 负责食材基础信息的业务逻辑处理
 * - 提供食材的增删改查、分类管理等功能
 */
public interface IngredientsService extends IService<Ingredients> {

    /**
     * 创建食材
     * @param ingredientAddRequest 添加请求
     * @param loginUser 登录用户
     * @return 食材VO
     */
    IngredientVO createIngredient(IngredientAddRequest ingredientAddRequest, User loginUser);

    /**
     * 更新食材
     * @param ingredientUpdateRequest 更新请求
     * @param loginUser 登录用户
     */
    void updateIngredient(IngredientUpdateRequest ingredientUpdateRequest, User loginUser);

    /**
     * 删除食材
     * @param id 食材ID
     * @param loginUser 登录用户
     */
    void deleteIngredient(Long id, User loginUser);

    /**
     * 根据ID获取食材VO
     * @param id 食材ID
     * @return 食材VO
     */
    IngredientVO getIngredientVO(Long id);

    /**
     * 实体转VO
     * @param ingredients 食材实体
     * @return 食材VO
     */
    IngredientVO getIngredientVO(Ingredients ingredients);

    /**
     * 获取查询条件
     * @param ingredientQueryRequest 查询请求
     * @return 查询条件
     */
    QueryWrapper<Ingredients> getQueryWrapper(IngredientQueryRequest ingredientQueryRequest);

    /**
     * 分页获取食材VO列表
     * @param ingredientPage 分页数据
     * @return VO分页数据
     */
    Page<IngredientVO> getIngredientVOPage(Page<Ingredients> ingredientPage);

    /**
     * 根据分类获取食材列表
     * @param category 食材分类
     * @return 食材VO列表
     */
    List<IngredientVO> getIngredientsByCategory(String category);

    /**
     * 根据名称模糊查询食材
     * @param name 食材名称关键词
     * @return 食材VO列表
     */
    List<IngredientVO> searchIngredientsByName(String name);

    /**
     * 获取所有食材分类
     * @return 分类列表
     */
    List<String> getAllCategories();

    /**
     * 获取所有计量单位
     * @return 单位列表
     */
    List<String> getAllUnits();

    /**
     * 校验食材数据
     * @param ingredients 食材实体
     */
    void validIngredient(Ingredients ingredients);

    /**
     * 检查食材是否可以删除（是否被菜谱使用）
     * @param ingredientId 食材ID
     * @return 是否可以删除
     */
    boolean canDeleteIngredient(Long ingredientId);

    /**
     * 获取食材总数量（用于缓存同步检查）
     * @return 食材总数量
     */
    long getIngredientsCount();

    /**
     * 获取所有食材列表（用于缓存同步）
     * @return 所有食材VO列表
     */
    List<IngredientVO> getAllIngredients();
}