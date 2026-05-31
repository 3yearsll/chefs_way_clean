package com.yupi.springbootinit.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yupi.springbootinit.common.ErrorCode;
import com.yupi.springbootinit.constant.IngredientConstant;
import com.yupi.springbootinit.exception.BusinessException;
import com.yupi.springbootinit.exception.ThrowUtils;
import com.yupi.springbootinit.mapper.RecipeIngredientsMapper;
import com.yupi.springbootinit.model.dto.recipeingredients.RecipeIngredientAddRequest;
import com.yupi.springbootinit.model.dto.recipeingredients.RecipeIngredientBatchRequest;
import com.yupi.springbootinit.model.dto.recipeingredients.RecipeIngredientUpdateRequest;
import com.yupi.springbootinit.model.entity.Recipe;
import com.yupi.springbootinit.model.entity.RecipeIngredients;
import com.yupi.springbootinit.model.entity.User;
import com.yupi.springbootinit.model.vo.RecipeIngredientDetailVO;
import com.yupi.springbootinit.model.vo.RecipeIngredientVO;
import com.yupi.springbootinit.service.RecipeIngredientsService;
import com.yupi.springbootinit.service.RecipeService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 菜谱食材关联服务实现类
 */
@Service
@Slf4j
public class RecipeIngredientsServiceImpl extends ServiceImpl<RecipeIngredientsMapper, RecipeIngredients>
        implements RecipeIngredientsService {

    @Resource
    private RecipeService recipeService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addIngredientToRecipe(RecipeIngredientAddRequest addRequest, User loginUser) {
        // 参数校验
        ThrowUtils.throwIf(addRequest == null, ErrorCode.PARAMS_ERROR);
        
        // 检查菜谱权限
        checkRecipeAuth(addRequest.getRecipeId(), loginUser);
        
        // 创建关联记录
        RecipeIngredients recipeIngredients = new RecipeIngredients();
        BeanUtils.copyProperties(addRequest, recipeIngredients);
        
        // 校验数据
        validRecipeIngredient(recipeIngredients);
        
        // 检查是否已存在相同食材
        QueryWrapper<RecipeIngredients> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("recipeId", addRequest.getRecipeId());
        queryWrapper.eq("ingredientId", addRequest.getIngredientId());
        queryWrapper.eq("isDelete", false);
        
        RecipeIngredients existing = this.getOne(queryWrapper);
        if (existing != null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "该食材已添加到菜谱中");
        }
        
        // 保存
        boolean result = this.save(recipeIngredients);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        
        return recipeIngredients.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchAddIngredientsToRecipe(RecipeIngredientBatchRequest batchRequest, User loginUser) {
        ThrowUtils.throwIf(batchRequest == null || batchRequest.getIngredients() == null, ErrorCode.PARAMS_ERROR);
        
        // 检查菜谱权限
        checkRecipeAuth(batchRequest.getRecipeId(), loginUser);
        
        List<RecipeIngredientAddRequest> ingredients = batchRequest.getIngredients();
        if (ingredients.isEmpty()) {
            return 0;
        }
        
        // 转换为实体列表
        List<RecipeIngredients> recipeIngredientsList = new ArrayList<>();
        for (RecipeIngredientAddRequest addRequest : ingredients) {
            RecipeIngredients recipeIngredients = new RecipeIngredients();
            BeanUtils.copyProperties(addRequest, recipeIngredients);
            recipeIngredients.setRecipeId(batchRequest.getRecipeId());
            
            // 校验数据
            validRecipeIngredient(recipeIngredients);
            recipeIngredientsList.add(recipeIngredients);
        }
        
        // 批量保存或更新（自动判断新增还是更新）
        boolean result = this.saveOrUpdateBatch(recipeIngredientsList);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        
        return recipeIngredientsList.size();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateRecipeIngredient(RecipeIngredientUpdateRequest updateRequest, User loginUser) {
        ThrowUtils.throwIf(updateRequest == null || updateRequest.getId() == null, ErrorCode.PARAMS_ERROR);
        
        // 检查记录是否存在
        RecipeIngredients oldRecipeIngredients = this.getById(updateRequest.getId());
        ThrowUtils.throwIf(oldRecipeIngredients == null, ErrorCode.NOT_FOUND_ERROR);
        
        // 检查菜谱权限
        checkRecipeAuth(oldRecipeIngredients.getRecipeId(), loginUser);
        
        // 更新数据
        RecipeIngredients updateObj = new RecipeIngredients();
        BeanUtils.copyProperties(updateRequest, updateObj);

        log.info("updateObj:"+updateObj.toString());
        // 校验数据
        if (!IngredientConstant.VALID_UNITS.contains(updateObj.getUnit())) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "单位不合法");
        }
        
        boolean result = this.updateById(updateObj);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeIngredientFromRecipe(Long id, User loginUser) {
        ThrowUtils.throwIf(id == null, ErrorCode.PARAMS_ERROR);
        
        // 检查记录是否存在
        RecipeIngredients recipeIngredients = this.getById(id);
        ThrowUtils.throwIf(recipeIngredients == null, ErrorCode.NOT_FOUND_ERROR);
        
        // 检查菜谱权限
        checkRecipeAuth(recipeIngredients.getRecipeId(), loginUser);
        
        boolean result = this.removeById(id);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int removeAllIngredientsFromRecipe(Long recipeId, User loginUser) {
        ThrowUtils.throwIf(recipeId == null, ErrorCode.PARAMS_ERROR);
        
        // 检查菜谱权限
        checkRecipeAuth(recipeId, loginUser);
        
        QueryWrapper<RecipeIngredients> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("recipeId", recipeId);
        
        List<RecipeIngredients> ingredients = this.list(queryWrapper);
        if (ingredients.isEmpty()) {
            return 0;
        }
        
        boolean result = this.remove(queryWrapper);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        
        return ingredients.size();
    }

    @Override
    public List<RecipeIngredientDetailVO> getRecipeIngredientDetails(Long recipeId) {
        ThrowUtils.throwIf(recipeId == null, ErrorCode.PARAMS_ERROR);
        return this.baseMapper.selectDetailsByRecipeId(recipeId);
    }

    @Override
    public List<RecipeIngredientVO> getRecipeIngredients(Long recipeId) {
        ThrowUtils.throwIf(recipeId == null, ErrorCode.PARAMS_ERROR);
        
        QueryWrapper<RecipeIngredients> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("recipeId", recipeId);
        queryWrapper.eq("isDelete", false);
        
        List<RecipeIngredients> ingredients = this.list(queryWrapper);
        return ingredients.stream()
                .map(RecipeIngredientVO::objToVo)
                .collect(Collectors.toList());
    }

    @Override
    public Map<String, List<RecipeIngredientDetailVO>> getRecipeIngredientsByCategory(Long recipeId) {
        List<RecipeIngredientDetailVO> details = getRecipeIngredientDetails(recipeId);
        return details.stream()
                .collect(Collectors.groupingBy(RecipeIngredientDetailVO::getCategory));
    }

    @Override
    public List<RecipeIngredientDetailVO> calculateIngredientsForServings(Long recipeId, Integer targetServings) {
        ThrowUtils.throwIf(recipeId == null || targetServings == null || targetServings <= 0, ErrorCode.PARAMS_ERROR);
        
        // 获取菜谱信息
        Recipe recipe = recipeService.getById(recipeId);
        ThrowUtils.throwIf(recipe == null, ErrorCode.NOT_FOUND_ERROR);
        
        Integer originalServings = recipe.getServings();
        if (originalServings == null || originalServings <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "菜谱未设置标准人份数");
        }
        
        // 获取食材详情
        List<RecipeIngredientDetailVO> ingredients = getRecipeIngredientDetails(recipeId);
        
        // 计算调整后的用量
        for (RecipeIngredientDetailVO ingredient : ingredients) {
            BigDecimal adjustedQuantity = calculateIngredientQuantity(
                    ingredient.getQuantity(), originalServings, targetServings);
            ingredient.setQuantity(adjustedQuantity);
        }
        
        return ingredients;
    }

    @Override
    public BigDecimal calculateIngredientQuantity(BigDecimal originalQuantity, Integer originalServings, Integer targetServings) {
        if (originalQuantity == null || originalServings == null || targetServings == null 
                || originalServings <= 0 || targetServings <= 0) {
            return originalQuantity;
        }
        
        // 计算比例
        BigDecimal ratio = new BigDecimal(targetServings).divide(new BigDecimal(originalServings), 4, RoundingMode.HALF_UP);
        
        // 计算调整后的用量，保留2位小数
        return originalQuantity.multiply(ratio).setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchAddUsingStoredProcedure(Long recipeId, List<RecipeIngredientAddRequest> ingredients, User loginUser) {
        ThrowUtils.throwIf(recipeId == null || ingredients == null, ErrorCode.PARAMS_ERROR);
        
        // 检查菜谱权限
        checkRecipeAuth(recipeId, loginUser);
        
        if (ingredients.isEmpty()) {
            return;
        }
        
        try {
            // 转换为JSON字符串（这里简化处理，实际项目中可以使用Jackson等工具）
            StringBuilder jsonBuilder = new StringBuilder("[");
            for (int i = 0; i < ingredients.size(); i++) {
                RecipeIngredientAddRequest ingredient = ingredients.get(i);
                if (i > 0) jsonBuilder.append(",");
                jsonBuilder.append("{")
                    .append("\"ingredientId\":").append(ingredient.getIngredientId()).append(",")
                    .append("\"quantity\":").append(ingredient.getQuantity()).append(",")
                    .append("\"unit\":\"").append(ingredient.getUnit()).append("\",")
                    .append("\"category\":\"").append(ingredient.getCategory()).append("\"")
                    .append("}");
            }
            jsonBuilder.append("]");
            
            // 调用存储过程
            this.baseMapper.batchAddRecipeIngredients(recipeId, jsonBuilder.toString());
        } catch (Exception e) {
            log.error("批量添加食材失败", e);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "批量添加食材失败");
        }
    }

    @Override
    public void validRecipeIngredient(RecipeIngredients recipeIngredients) {
        if (recipeIngredients == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        
        Long recipeId = recipeIngredients.getRecipeId();
        Long ingredientId = recipeIngredients.getIngredientId();
        BigDecimal quantity = recipeIngredients.getQuantity();
        String unit = recipeIngredients.getUnit();
        String category = recipeIngredients.getCategory();
        
        // 必填字段校验
        ThrowUtils.throwIf(recipeId == null || ingredientId == null, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0, ErrorCode.PARAMS_ERROR, "用量必须大于0");
        ThrowUtils.throwIf(StringUtils.isBlank(unit), ErrorCode.PARAMS_ERROR, "单位不能为空");
        
        // 单位校验
        if (!IngredientConstant.VALID_UNITS.contains(unit)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "单位不合法");
        }
        
        // 分类校验
        if (StringUtils.isNotBlank(category) && !IngredientConstant.VALID_CATEGORIES.contains(category)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "食材分类不合法");
        }
        
        // 用量精度校验（最多2位小数）
        if (quantity.scale() > 2) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用量最多保留2位小数");
        }
    }

    @Override
    public void checkRecipeAuth(Long recipeId, User loginUser) {
        ThrowUtils.throwIf(recipeId == null || loginUser == null, ErrorCode.PARAMS_ERROR);
        
        Recipe recipe = recipeService.getById(recipeId);
        ThrowUtils.throwIf(recipe == null, ErrorCode.NOT_FOUND_ERROR, "菜谱不存在");
        
        // 检查是否是菜谱作者或管理员
        if (!recipe.getUserId().equals(loginUser.getId()) && !"admin".equals(loginUser.getUserRole())) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
    }

    @Override
    public int countRecipesByIngredient(Long ingredientId) {
        if (ingredientId == null) {
            return 0;
        }
        
        return this.baseMapper.countRecipesByIngredientId(ingredientId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int copyIngredientsToRecipe(Long sourceRecipeId, Long targetRecipeId, User loginUser) {
        ThrowUtils.throwIf(sourceRecipeId == null || targetRecipeId == null, ErrorCode.PARAMS_ERROR);
        
        // 检查两个菜谱的权限
        checkRecipeAuth(sourceRecipeId, loginUser);
        checkRecipeAuth(targetRecipeId, loginUser);
        
        // 获取源菜谱的食材
        QueryWrapper<RecipeIngredients> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("recipeId", sourceRecipeId);
        queryWrapper.eq("isDelete", false);
        
        List<RecipeIngredients> sourceIngredients = this.list(queryWrapper);
        if (sourceIngredients.isEmpty()) {
            return 0;
        }
        
        // 复制到目标菜谱
        List<RecipeIngredients> targetIngredients = new ArrayList<>();
        for (RecipeIngredients source : sourceIngredients) {
            RecipeIngredients target = new RecipeIngredients();
            BeanUtils.copyProperties(source, target);
            target.setId(null); // 清空ID，让数据库自动生成
            target.setRecipeId(targetRecipeId);
            targetIngredients.add(target);
        }
        
        boolean result = this.saveBatch(targetIngredients);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        
        return targetIngredients.size();
    }
}