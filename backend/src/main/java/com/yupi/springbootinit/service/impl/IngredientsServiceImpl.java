package com.yupi.springbootinit.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yupi.springbootinit.common.ErrorCode;
import com.yupi.springbootinit.constant.CommonConstant;
import com.yupi.springbootinit.constant.IngredientConstant;
import com.yupi.springbootinit.exception.BusinessException;
import com.yupi.springbootinit.exception.ThrowUtils;
import com.yupi.springbootinit.mapper.IngredientsMapper;
import com.yupi.springbootinit.model.dto.ingredients.IngredientAddRequest;
import com.yupi.springbootinit.model.dto.ingredients.IngredientQueryRequest;
import com.yupi.springbootinit.model.dto.ingredients.IngredientUpdateRequest;
import com.yupi.springbootinit.model.entity.Ingredients;
import com.yupi.springbootinit.model.entity.User;
import com.yupi.springbootinit.model.vo.IngredientVO;
import com.yupi.springbootinit.service.IngredientsService;
import com.yupi.springbootinit.service.RecipeIngredientsService;
import com.yupi.springbootinit.utils.SqlUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 食材服务实现类
 */
@Service
@Slf4j
public class IngredientsServiceImpl extends ServiceImpl<IngredientsMapper, Ingredients>
        implements IngredientsService {

    @Resource
    private RecipeIngredientsService recipeIngredientsService;

    @Override
    public IngredientVO createIngredient(IngredientAddRequest ingredientAddRequest, User loginUser) {
        ThrowUtils.throwIf(ingredientAddRequest == null, ErrorCode.PARAMS_ERROR);
        
        // 创建食材实体
        Ingredients ingredients = new Ingredients();
        BeanUtils.copyProperties(ingredientAddRequest, ingredients);
        
        // 校验数据
        validIngredient(ingredients);
        
        // 检查食材名称是否已存在
        if (checkIngredientExists(ingredients.getName())) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "食材名称已存在");
        }
        
        // 保存
        boolean result = this.save(ingredients);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        
        return getIngredientVO(ingredients);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateIngredient(IngredientUpdateRequest ingredientUpdateRequest, User loginUser) {
        ThrowUtils.throwIf(ingredientUpdateRequest == null || ingredientUpdateRequest.getId() == null, ErrorCode.PARAMS_ERROR);
        
        // 检查食材是否存在
        Ingredients oldIngredients = this.getById(ingredientUpdateRequest.getId());
        ThrowUtils.throwIf(oldIngredients == null, ErrorCode.NOT_FOUND_ERROR);
        
        // 更新数据
        Ingredients updateObj = new Ingredients();
        BeanUtils.copyProperties(ingredientUpdateRequest, updateObj);
        
        // 校验数据
        validIngredient(updateObj);
        
        boolean result = this.updateById(updateObj);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteIngredient(Long id, User loginUser) {
        ThrowUtils.throwIf(id == null, ErrorCode.PARAMS_ERROR);
        
        // 检查食材是否存在
        Ingredients ingredient = this.getById(id);
        ThrowUtils.throwIf(ingredient == null, ErrorCode.NOT_FOUND_ERROR);
        
        // 检查是否可以删除
        if (!canDeleteIngredient(id)) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "该食材正在被菜谱使用，无法删除");
        }
        
        // 执行逻辑删除
        boolean result = this.removeById(id);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
    }

    @Override
    public IngredientVO getIngredientVO(Long id) {
        ThrowUtils.throwIf(id == null, ErrorCode.PARAMS_ERROR);
        Ingredients ingredients = this.getById(id);
        return getIngredientVO(ingredients);
    }

    @Override
    public IngredientVO getIngredientVO(Ingredients ingredients) {
        if (ingredients == null) {
            return null;
        }
        return IngredientVO.objToVo(ingredients);
    }

    @Override
    public void validIngredient(Ingredients ingredients) {
        if (ingredients == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        String name = ingredients.getName();
        String category = ingredients.getCategory();
        String defaultUnit = ingredients.getDefaultUnit();

        // 必填字段校验
        ThrowUtils.throwIf(StringUtils.isAnyBlank(name, category, defaultUnit), ErrorCode.PARAMS_ERROR);
        
        // 有参数则校验
        if (StringUtils.isNotBlank(name) && name.length() > 50) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "食材名称过长");
        }
        if (StringUtils.isNotBlank(category) && !IngredientConstant.VALID_CATEGORIES.contains(category)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "食材分类不合法");
        }
        if (StringUtils.isNotBlank(defaultUnit) && defaultUnit.length() > 20) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "默认单位过长");
        }
    }

    @Override
    public QueryWrapper<Ingredients> getQueryWrapper(IngredientQueryRequest ingredientQueryRequest) {
        QueryWrapper<Ingredients> queryWrapper = new QueryWrapper<>();
        if (ingredientQueryRequest == null) {
            return queryWrapper;
        }
        String searchText = ingredientQueryRequest.getSearchText();
        String sortField = ingredientQueryRequest.getSortField();
        String sortOrder = ingredientQueryRequest.getSortOrder();
        String name = ingredientQueryRequest.getName();
        String category = ingredientQueryRequest.getCategory();
        Long id = ingredientQueryRequest.getId();

        // 拼接查询条件
        if (StringUtils.isNotBlank(searchText)) {
            queryWrapper.and(qw -> qw.like("name", searchText).or().like("category", searchText));
        }
        queryWrapper.like(StringUtils.isNotBlank(name), "name", name);
        queryWrapper.eq(StringUtils.isNotBlank(category), "category", category);
        queryWrapper.eq(ObjectUtils.isNotEmpty(id), "id", id);
        queryWrapper.eq("isDelete", false);
        queryWrapper.orderBy(SqlUtils.validSortField(sortField), sortOrder.equals(CommonConstant.SORT_ORDER_ASC),
                sortField);
        return queryWrapper;
    }

    @Override
    public Page<IngredientVO> getIngredientVOPage(Page<Ingredients> ingredientPage) {
        List<Ingredients> ingredientList = ingredientPage.getRecords();
        Page<IngredientVO> ingredientVOPage = new Page<>(ingredientPage.getCurrent(), ingredientPage.getSize(), ingredientPage.getTotal());
        if (ingredientList.isEmpty()) {
            return ingredientVOPage;
        }
        // 填充信息
        List<IngredientVO> ingredientVOList = ingredientList.stream()
                .map(this::getIngredientVO)
                .collect(Collectors.toList());
        ingredientVOPage.setRecords(ingredientVOList);
        return ingredientVOPage;
    }

    @Override
    public List<IngredientVO> searchIngredientsByName(String name) {
        if (StringUtils.isBlank(name)) {
            return Collections.emptyList();
        }
        QueryWrapper<Ingredients> queryWrapper = new QueryWrapper<>();
        queryWrapper.like("name", name);
        queryWrapper.eq("isDelete", false);
        List<Ingredients> ingredients = this.list(queryWrapper);
        return ingredients.stream().map(this::getIngredientVO).collect(Collectors.toList());
    }

    @Override
    public List<IngredientVO> getIngredientsByCategory(String category) {
        if (StringUtils.isBlank(category) || !IngredientConstant.VALID_CATEGORIES.contains(category)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "食材分类不合法");
        }
        QueryWrapper<Ingredients> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("category", category);
        queryWrapper.eq("isDelete", false);
        List<Ingredients> ingredients = this.list(queryWrapper);
        return ingredients.stream().map(this::getIngredientVO).collect(Collectors.toList());
    }

    public boolean checkIngredientExists(String name) {
        if (StringUtils.isBlank(name)) {
            return false;
        }
        QueryWrapper<Ingredients> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("name", name);
        queryWrapper.eq("isDelete", false);
        return this.count(queryWrapper) > 0;
    }

    public Ingredients getIngredientByName(String name) {
        if (StringUtils.isBlank(name)) {
            return null;
        }
        QueryWrapper<Ingredients> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("name", name);
        queryWrapper.eq("isDelete", false);
        return this.getOne(queryWrapper);
    }

    @Override
    public boolean canDeleteIngredient(Long ingredientId) {
        if (ingredientId == null) {
            return false;
        }
        // 检查是否有菜谱在使用该食材
        int usageCount = recipeIngredientsService.countRecipesByIngredient(ingredientId);
        return usageCount == 0;
    }

    @Override
    public List<String> getAllCategories() {
        return IngredientConstant.VALID_CATEGORIES;
    }

    @Override
    public List<String> getAllUnits() {
        return IngredientConstant.VALID_UNITS;
    }

    @Override
    public long getIngredientsCount() {
        QueryWrapper<Ingredients> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("isDelete", false);
        return this.count(queryWrapper);
    }

    @Override
    public List<IngredientVO> getAllIngredients() {
        QueryWrapper<Ingredients> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("isDelete", false);
        queryWrapper.orderByAsc("name"); // 按名称排序，便于前端搜索
        List<Ingredients> ingredients = this.list(queryWrapper);
        return ingredients.stream().map(this::getIngredientVO).collect(Collectors.toList());
    }
}