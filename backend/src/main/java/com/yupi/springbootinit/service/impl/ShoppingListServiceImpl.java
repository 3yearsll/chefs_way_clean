package com.yupi.springbootinit.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yupi.springbootinit.common.ErrorCode;
import com.yupi.springbootinit.constant.CommonConstant;
import com.yupi.springbootinit.exception.BusinessException;
import com.yupi.springbootinit.exception.ThrowUtils;
import com.yupi.springbootinit.mapper.ShoppingListMapper;
import com.yupi.springbootinit.model.dto.shoppinglist.ShoppingListAddRequest;
import com.yupi.springbootinit.model.dto.shoppinglist.ShoppingListBatchAddRequest;
import com.yupi.springbootinit.model.dto.shoppinglist.ShoppingListQueryRequest;
import com.yupi.springbootinit.model.dto.shoppinglist.ShoppingListUpdateRequest;
import com.yupi.springbootinit.model.entity.Ingredients;
import com.yupi.springbootinit.model.entity.Recipe;
import com.yupi.springbootinit.model.entity.RecipeIngredients;
import com.yupi.springbootinit.model.entity.ShoppingList;
import com.yupi.springbootinit.model.entity.User;
import com.yupi.springbootinit.model.vo.ShoppingListStatisticsVO;
import com.yupi.springbootinit.model.vo.ShoppingListStatisticsResult;
import com.yupi.springbootinit.model.vo.ShoppingListVO;
import com.yupi.springbootinit.service.IngredientsService;
import com.yupi.springbootinit.service.RecipeIngredientsService;
import com.yupi.springbootinit.service.RecipeService;
import com.yupi.springbootinit.service.ShoppingListService;
import com.yupi.springbootinit.utils.SqlUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 购物清单服务实现类
 */
@Service
@Slf4j
public class ShoppingListServiceImpl extends ServiceImpl<ShoppingListMapper, ShoppingList>
        implements ShoppingListService {

    @Resource
    private IngredientsService ingredientsService;

    @Resource
    private RecipeService recipeService;

    @Resource
    private RecipeIngredientsService recipeIngredientsService;

    @Override
    @Transactional
    public ShoppingListVO createShoppingListItem(ShoppingListAddRequest request, User loginUser) {
        ThrowUtils.throwIf(request == null, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR);

        // 校验食材是否存在
        Ingredients ingredients = ingredientsService.getById(request.getIngredientId());
        ThrowUtils.throwIf(ingredients == null, ErrorCode.NOT_FOUND_ERROR, "食材不存在");

        // 检查是否已存在该食材
        ShoppingList existingItem = this.baseMapper.selectByUserIdAndIngredientId(
                loginUser.getId(), request.getIngredientId());

        if (existingItem != null) {
            // 如果已存在，则累加数量
            BigDecimal newQuantity = existingItem.getQuantity().add(request.getQuantity());
            existingItem.setQuantity(newQuantity);
            
            // 如果单位不同，需要处理单位转换或提示用户
            if (!existingItem.getUnit().equals(request.getUnit())) {
                // 尝试单位转换
                BigDecimal convertedQuantity = convertUnit(request.getQuantity(), request.getUnit(), existingItem.getUnit());
                newQuantity = existingItem.getQuantity().add(convertedQuantity);
                existingItem.setQuantity(newQuantity);
            }
            
            // 更新备注
            if (StringUtils.isNotBlank(request.getNote())) {
                String newNote = StringUtils.isBlank(existingItem.getNote()) ? 
                    request.getNote() : existingItem.getNote() + "；" + request.getNote();
                existingItem.setNote(newNote);
            }
            
            this.updateById(existingItem);
            return getShoppingListVO(existingItem);
        }

        // 创建新的购物清单项
        ShoppingList shoppingList = new ShoppingList();
        BeanUtils.copyProperties(request, shoppingList);
        shoppingList.setUserId(loginUser.getId());
        shoppingList.setIsPurchased(0); // 默认未购买

        // 校验数据
        validShoppingListItem(shoppingList);

        boolean result = this.save(shoppingList);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);

        return getShoppingListVO(shoppingList);
    }

    @Override
    @Transactional
    public int batchAddFromRecipe(ShoppingListBatchAddRequest request, User loginUser) {
        ThrowUtils.throwIf(request == null, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR);

        // 校验菜谱是否存在
        Recipe recipe = recipeService.getById(request.getRecipeId());
        ThrowUtils.throwIf(recipe == null, ErrorCode.NOT_FOUND_ERROR, "菜谱不存在");

        // 获取菜谱食材列表
        QueryWrapper<RecipeIngredients> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("recipeId", request.getRecipeId());
        queryWrapper.eq("isDelete", 0);
        List<RecipeIngredients> recipeIngredients = recipeIngredientsService.list(queryWrapper);

        if (recipeIngredients.isEmpty()) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "该菜谱没有配置食材");
        }

        // 设置默认倍数
        BigDecimal multiplier = request.getServingsMultiplier();
        if (multiplier == null || multiplier.compareTo(BigDecimal.ZERO) <= 0) {
            multiplier = BigDecimal.ONE;
        }

        int addedCount = 0;
        int skippedCount = 0;
        StringBuilder skippedReasons = new StringBuilder();
        
        for (RecipeIngredients recipeIngredient : recipeIngredients) {
            try {
                // 计算调整后的数量
                BigDecimal adjustedQuantity = recipeIngredient.getQuantity().multiply(multiplier);
                String originalUnit = recipeIngredient.getUnit();
                
                // 单位处理：购物清单只支持g和kg
                String targetUnit = originalUnit;
                BigDecimal targetQuantity = adjustedQuantity;
                
                if (!"g".equals(originalUnit) && !"kg".equals(originalUnit)) {
                    // 尝试单位转换或使用默认单位
                    if ("ml".equals(originalUnit)) {
                        // ml按1:1转换为g（适用于大部分液体调料）
                        targetUnit = "g";
                        targetQuantity = adjustedQuantity;
                    } else if ("个".equals(originalUnit) || "勺".equals(originalUnit) || "茶匙".equals(originalUnit) || "汤匙".equals(originalUnit)) {
                        // 对于个/勺等单位，跳过添加但记录原因
                        skippedCount++;
                        skippedReasons.append("食材").append(recipeIngredient.getIngredientId())
                                     .append("(单位:").append(originalUnit).append(")无法转换为重量单位; ");
                        continue;
                    } else {
                        // 其他未知单位，尝试转换为g
                        targetUnit = "g";
                        targetQuantity = adjustedQuantity;
                        log.warn("未知单位 {} 被转换为g，食材ID：{}", originalUnit, recipeIngredient.getIngredientId());
                    }
                }

                // 创建添加请求
                ShoppingListAddRequest addRequest = new ShoppingListAddRequest();
                addRequest.setIngredientId(recipeIngredient.getIngredientId());
                addRequest.setQuantity(targetQuantity);
                addRequest.setUnit(targetUnit);
                addRequest.setNote("来自菜谱：" + recipe.getName());

                // 添加到购物清单
                createShoppingListItem(addRequest, loginUser);
                addedCount++;
                
            } catch (BusinessException e) {
                // 业务异常（如食材不存在、数据验证失败等）
                skippedCount++;
                skippedReasons.append("食材").append(recipeIngredient.getIngredientId())
                             .append("添加失败:").append(e.getMessage()).append("; ");
                log.warn("添加食材到购物清单失败，食材ID：{}，业务错误：{}", 
                    recipeIngredient.getIngredientId(), e.getMessage());
            } catch (Exception e) {
                // 其他系统异常
                skippedCount++;
                skippedReasons.append("食材").append(recipeIngredient.getIngredientId())
                             .append("添加失败:系统错误; ");
                log.error("添加食材到购物清单时发生系统错误，食材ID：{}", 
                    recipeIngredient.getIngredientId(), e);
            }
        }
        
        // 记录处理结果
        if (skippedCount > 0) {
            log.info("批量添加完成：成功{}个，跳过{}个。跳过原因：{}", 
                addedCount, skippedCount, skippedReasons.toString());
        } else {
            log.info("批量添加完成：成功添加{}个食材到购物清单", addedCount);
        }

        return addedCount;
    }

    @Override
    public void updateShoppingListItem(ShoppingListUpdateRequest request, User loginUser) {
        ThrowUtils.throwIf(request == null || request.getId() == null, ErrorCode.PARAMS_ERROR);

        // 检查权限
        ShoppingList shoppingList = checkShoppingListOwnership(request.getId(), loginUser);

        // 更新字段
        if (request.getQuantity() != null) {
            shoppingList.setQuantity(request.getQuantity());
        }
        if (StringUtils.isNotBlank(request.getUnit())) {
            shoppingList.setUnit(request.getUnit());
        }
        if (request.getIsPurchased() != null) {
            shoppingList.setIsPurchased(request.getIsPurchased());
        }
        if (request.getNote() != null) {
            shoppingList.setNote(request.getNote());
        }

        // 校验数据
        validShoppingListItem(shoppingList);

        boolean result = this.updateById(shoppingList);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
    }

    @Override
    public void deleteShoppingListItem(Long id, User loginUser) {
        ThrowUtils.throwIf(id == null || id <= 0, ErrorCode.PARAMS_ERROR);

        // 检查权限
        checkShoppingListOwnership(id, loginUser);

        boolean result = this.removeById(id);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
    }

    @Override
    @Transactional
    public void batchDeleteShoppingListItems(List<Long> ids, User loginUser) {
        ThrowUtils.throwIf(ObjectUtils.isEmpty(ids), ErrorCode.PARAMS_ERROR);

        // 检查所有项目的权限
        for (Long id : ids) {
            checkShoppingListOwnership(id, loginUser);
        }

        boolean result = this.removeByIds(ids);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
    }

    @Override
    public void togglePurchaseStatus(Long id, User loginUser) {
        ThrowUtils.throwIf(id == null || id <= 0, ErrorCode.PARAMS_ERROR);

        // 检查权限
        ShoppingList shoppingList = checkShoppingListOwnership(id, loginUser);

        // 切换状态
        Integer newStatus = shoppingList.getIsPurchased() == 1 ? 0 : 1;
        shoppingList.setIsPurchased(newStatus);

        boolean result = this.updateById(shoppingList);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
    }

    @Override
    @Transactional
    public void batchUpdatePurchaseStatus(List<Long> ids, Integer isPurchased, User loginUser) {
        ThrowUtils.throwIf(ObjectUtils.isEmpty(ids), ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(isPurchased == null || (isPurchased != 0 && isPurchased != 1), ErrorCode.PARAMS_ERROR);

        // 检查权限
        for (Long id : ids) {
            checkShoppingListOwnership(id, loginUser);
        }

        // 批量更新
        UpdateWrapper<ShoppingList> updateWrapper = new UpdateWrapper<>();
        updateWrapper.in("id", ids);
        updateWrapper.eq("userId", loginUser.getId());
        updateWrapper.set("isPurchased", isPurchased);

        boolean result = this.update(updateWrapper);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
    }

    @Override
    public int clearPurchasedItems(User loginUser) {
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR);

        QueryWrapper<ShoppingList> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("userId", loginUser.getId());
        queryWrapper.eq("isPurchased", 1);

        List<ShoppingList> purchasedItems = this.list(queryWrapper);
        if (purchasedItems.isEmpty()) {
            return 0;
        }

        boolean result = this.remove(queryWrapper);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);

        return purchasedItems.size();
    }



    @Override
    public ShoppingListVO getShoppingListVO(Long id) {
        ThrowUtils.throwIf(id == null || id <= 0, ErrorCode.PARAMS_ERROR);

        ShoppingList shoppingList = this.getById(id);
        return getShoppingListVO(shoppingList);
    }

    @Override
    public ShoppingListVO getShoppingListVO(ShoppingList shoppingList) {
        if (shoppingList == null) {
            return null;
        }

        ShoppingListVO shoppingListVO = new ShoppingListVO();
        BeanUtils.copyProperties(shoppingList, shoppingListVO);

        // 获取食材信息
        Ingredients ingredients = ingredientsService.getById(shoppingList.getIngredientId());
        if (ingredients != null) {
            shoppingListVO.setIngredientName(ingredients.getName());
            shoppingListVO.setIngredientCategory(ingredients.getCategory());
            shoppingListVO.setIngredientDescription(ingredients.getDescription());
        }

        return shoppingListVO;
    }

    @Override
    public Page<ShoppingListVO> getShoppingListPage(ShoppingListQueryRequest request, User loginUser) {
        long current = request.getCurrent();
        long size = request.getPageSize();

        // 限制爬虫
        ThrowUtils.throwIf(size > 20, ErrorCode.PARAMS_ERROR);

        // 构建查询条件，强制添加用户ID条件
        QueryWrapper<ShoppingList> queryWrapper = getQueryWrapper(request);
        queryWrapper.eq("userId", loginUser.getId());

        Page<ShoppingList> shoppingListPage = this.page(new Page<>(current, size), queryWrapper);
        return getShoppingListVOPage(shoppingListPage);
    }

    @Override
    public Page<ShoppingListVO> getShoppingListByUserId(Long userId, long current, long pageSize) {
        ThrowUtils.throwIf(userId == null || userId <= 0, ErrorCode.PARAMS_ERROR, "用户ID不能为空");
        ThrowUtils.throwIf(current <= 0, ErrorCode.PARAMS_ERROR, "页码必须大于0");
        ThrowUtils.throwIf(pageSize <= 0 || pageSize > 20, ErrorCode.PARAMS_ERROR, "每页大小必须在1-20之间");

        // 构建查询条件
        QueryWrapper<ShoppingList> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("userId", userId);
        queryWrapper.eq("isDelete", false);
        queryWrapper.orderBy(true, true, "isPurchased", "createTime");

        Page<ShoppingList> shoppingListPage = this.page(new Page<>(current, pageSize), queryWrapper);
        return getShoppingListVOPage(shoppingListPage);
    }

    @Override
    public Map<String, List<ShoppingListVO>> getShoppingListByStatus(User loginUser) {
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR);

        List<ShoppingListVO> unpurchasedItems = this.baseMapper.selectByUserIdAndStatus(loginUser.getId(), 0);
        List<ShoppingListVO> purchasedItems = this.baseMapper.selectByUserIdAndStatus(loginUser.getId(), 1);

        Map<String, List<ShoppingListVO>> result = new HashMap<>();
        result.put("unpurchased", unpurchasedItems);
        result.put("purchased", purchasedItems);

        return result;
    }

    @Override
    public Map<String, List<ShoppingListVO>> getShoppingListByCategory(User loginUser) {
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR);

        List<ShoppingListVO> allItems = this.baseMapper.selectShoppingListWithIngredientsByUserId(loginUser.getId());

        return allItems.stream()
                .collect(Collectors.groupingBy(ShoppingListVO::getIngredientCategory));
    }

    @Override
    public ShoppingListStatisticsVO getShoppingListStatistics(User loginUser) {
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR);

        ShoppingListStatisticsResult stats = this.baseMapper.selectStatisticsByUserId(loginUser.getId());
        
        ShoppingListStatisticsVO statisticsVO = new ShoppingListStatisticsVO();
        if (stats != null) {
            Long totalItems = stats.getTotalItems() != null ? stats.getTotalItems() : 0L;
            Long unpurchasedItems = stats.getUnpurchasedItems() != null ? stats.getUnpurchasedItems() : 0L;
            Long purchasedItems = stats.getPurchasedItems() != null ? stats.getPurchasedItems() : 0L;
            Long mainIngredientCount = stats.getMainIngredientCount() != null ? stats.getMainIngredientCount() : 0L;
            Long auxiliaryIngredientCount = stats.getAuxiliaryIngredientCount() != null ? stats.getAuxiliaryIngredientCount() : 0L;
            Long seasoningIngredientCount = stats.getSeasoningIngredientCount() != null ? stats.getSeasoningIngredientCount() : 0L;

            statisticsVO.setTotalItems(totalItems);
            statisticsVO.setUnpurchasedItems(unpurchasedItems);
            statisticsVO.setPurchasedItems(purchasedItems);
            statisticsVO.setMainIngredientCount(mainIngredientCount);
            statisticsVO.setAuxiliaryIngredientCount(auxiliaryIngredientCount);
            statisticsVO.setSeasoningIngredientCount(seasoningIngredientCount);

            // 计算完成率
            if (totalItems > 0) {
                double completionRate = (purchasedItems.doubleValue() / totalItems.doubleValue()) * 100;
                statisticsVO.setCompletionRate(Math.round(completionRate * 100.0) / 100.0);
            } else {
                statisticsVO.setCompletionRate(0.0);
            }
        } else {
            // 设置默认值
            statisticsVO.setTotalItems(0L);
            statisticsVO.setUnpurchasedItems(0L);
            statisticsVO.setPurchasedItems(0L);
            statisticsVO.setMainIngredientCount(0L);
            statisticsVO.setAuxiliaryIngredientCount(0L);
            statisticsVO.setSeasoningIngredientCount(0L);
            statisticsVO.setCompletionRate(0.0);
        }

        return statisticsVO;
    }

    @Override
    public QueryWrapper<ShoppingList> getQueryWrapper(ShoppingListQueryRequest request) {
        QueryWrapper<ShoppingList> queryWrapper = new QueryWrapper<>();
        if (request == null) {
            return queryWrapper;
        }

        Long id = request.getId();
        Long userId = request.getUserId();
        Long ingredientId = request.getIngredientId();
        Integer isPurchased = request.getIsPurchased();
        String ingredientName = request.getIngredientName();
        String ingredientCategory = request.getIngredientCategory();
        String sortField = request.getSortField();
        String sortOrder = request.getSortOrder();

        queryWrapper.eq(ObjectUtils.isNotEmpty(id), "id", id);
        queryWrapper.eq(ObjectUtils.isNotEmpty(userId), "userId", userId);
        queryWrapper.eq(ObjectUtils.isNotEmpty(ingredientId), "ingredientId", ingredientId);
        queryWrapper.eq(ObjectUtils.isNotEmpty(isPurchased), "isPurchased", isPurchased);

        // 如果需要按食材名称或分类查询，需要关联查询
        if (StringUtils.isNotBlank(ingredientName) || StringUtils.isNotBlank(ingredientCategory)) {
            queryWrapper.exists("SELECT 1 FROM ingredients i WHERE i.id = shopping_list.ingredientId " +
                    "AND i.isDelete = 0 " +
                    (StringUtils.isNotBlank(ingredientName) ? 
                        "AND i.name LIKE CONCAT('%', '" + ingredientName + "', '%') " : "") +
                    (StringUtils.isNotBlank(ingredientCategory) ? 
                        "AND i.category = '" + ingredientCategory + "' " : ""));
        }

        queryWrapper.eq("isDelete", false);
        queryWrapper.orderBy(SqlUtils.validSortField(sortField), sortOrder.equals(CommonConstant.SORT_ORDER_ASC),
                sortField);
        return queryWrapper;
    }

    @Override
    public Page<ShoppingListVO> getShoppingListVOPage(Page<ShoppingList> shoppingListPage) {
        List<ShoppingList> shoppingListList = shoppingListPage.getRecords();
        Page<ShoppingListVO> shoppingListVOPage = new Page<>(shoppingListPage.getCurrent(), shoppingListPage.getSize(), shoppingListPage.getTotal());
        if (ObjectUtils.isEmpty(shoppingListList)) {
            return shoppingListVOPage;
        }

        List<ShoppingListVO> shoppingListVOList = shoppingListList.stream()
                .map(this::getShoppingListVO)
                .collect(Collectors.toList());

        shoppingListVOPage.setRecords(shoppingListVOList);
        return shoppingListVOPage;
    }

    @Override
    public void validShoppingListItem(ShoppingList shoppingList) {
        if (shoppingList == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }

        Long ingredientId = shoppingList.getIngredientId();
        BigDecimal quantity = shoppingList.getQuantity();
        String unit = shoppingList.getUnit();

        // 校验食材ID
        ThrowUtils.throwIf(ingredientId == null || ingredientId <= 0, ErrorCode.PARAMS_ERROR, "食材ID不能为空");

        // 校验数量
        ThrowUtils.throwIf(quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0, 
                ErrorCode.PARAMS_ERROR, "数量必须大于0");

        // 校验单位
        ThrowUtils.throwIf(StringUtils.isBlank(unit), ErrorCode.PARAMS_ERROR, "单位不能为空");
        if (!"g".equals(unit) && !"kg".equals(unit)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "单位只能是g或kg");
        }
    }

    @Override
    public BigDecimal convertUnit(BigDecimal quantity, String fromUnit, String toUnit) {
        if (quantity == null || StringUtils.isBlank(fromUnit) || StringUtils.isBlank(toUnit)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "转换参数不能为空");
        }

        if (fromUnit.equals(toUnit)) {
            return quantity;
        }

        // g -> kg
        if ("g".equals(fromUnit) && "kg".equals(toUnit)) {
            return quantity.divide(new BigDecimal("1000"), 3, RoundingMode.HALF_UP);
        }

        // kg -> g
        if ("kg".equals(fromUnit) && "g".equals(toUnit)) {
            return quantity.multiply(new BigDecimal("1000"));
        }

        throw new BusinessException(ErrorCode.PARAMS_ERROR, "不支持的单位转换");
    }

    @Override
    public ShoppingList checkShoppingListOwnership(Long shoppingListId, User loginUser) {
        ThrowUtils.throwIf(shoppingListId == null || shoppingListId <= 0, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR);

        ShoppingList shoppingList = this.getById(shoppingListId);
        ThrowUtils.throwIf(shoppingList == null, ErrorCode.NOT_FOUND_ERROR, "购物清单项不存在");

        // 检查是否为用户自己的购物清单
        if (!shoppingList.getUserId().equals(loginUser.getId())) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权访问该购物清单项");
        }

        return shoppingList;
    }

}
