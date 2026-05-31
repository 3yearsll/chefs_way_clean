package com.yupi.springbootinit.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yupi.springbootinit.common.ErrorCode;
import com.yupi.springbootinit.exception.BusinessException;
import com.yupi.springbootinit.exception.ThrowUtils;
import com.yupi.springbootinit.mapper.RecipeStepMapper;
import com.yupi.springbootinit.model.dto.recipe.RecipeStepAddRequest;
import com.yupi.springbootinit.model.dto.recipe.RecipeStepUpdateRequest;
import com.yupi.springbootinit.model.dto.recipe.RecipeStepBulkSaveRequest;
import com.yupi.springbootinit.model.dto.recipe.RecipeStepUpsertItem;
import com.yupi.springbootinit.model.dto.recipe.RecipeStepMoveRequest;
import com.yupi.springbootinit.model.dto.recipe.RecipeStepReorderRequest;
import com.yupi.springbootinit.model.entity.Recipe;
import com.yupi.springbootinit.model.entity.RecipeStep;
import com.yupi.springbootinit.model.entity.User;
import com.yupi.springbootinit.model.dto.recipe.RecipeStepQueryRequest;
import com.yupi.springbootinit.model.vo.RecipeStepVO;
import com.yupi.springbootinit.service.RecipeStepService;
import com.yupi.springbootinit.service.UserService;

import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.Resource;
import java.util.List;
import java.util.ArrayList;

/**
* @author cxw
* @description 针对表【recipe_step(菜谱步骤)】的数据库操作Service实现
* @createDate 2025-08-08 19:02:33
*/
@Service
public class RecipeStepServiceImpl extends ServiceImpl<RecipeStepMapper, RecipeStep>
    implements RecipeStepService {

    @Resource
    private RecipeServiceImpl recipeServiceImpl;

    @Resource
    private UserService userService;

    /**
     * create recipe step
     * @param recipeStepAddRequest
     * @param loginUser
     * @return
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public RecipeStepVO createRecipeStep(RecipeStepAddRequest recipeStepAddRequest, User loginUser) {
        //check param exist and not null
        if (recipeStepAddRequest == null || loginUser == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数为空");
        }

        Long recipeId = recipeStepAddRequest.getRecipeId();
        Integer insertAtIndex = recipeStepAddRequest.getOrderIndex();

        // load recipe and check ownership
        Recipe recipe = recipeServiceImpl.getById(recipeId);
        if (recipe == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "菜谱不存在");
        }
        if (!loginUser.getId().equals(recipe.getUserId()) && !userService.isAdmin(loginUser)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权操作该菜谱");
        }

        //valid recipe step
        RecipeStep step = new RecipeStep();
        BeanUtil.copyProperties(recipeStepAddRequest, step);
        validateRecipeStep(step);
        //get count of steps
        int count = recipe.getStepCount();
        //resolve insert index
        int insertIndex = resolveInsertIndex(count, insertAtIndex);

        shiftOrderIndexesFrom(recipeId, insertIndex, 1);



        boolean result= this.save(step);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR, "创建失败");

        // maintain stepCount on recipe
        Recipe newRecipe = new Recipe();
        newRecipe.setId(recipe.getId());
        newRecipe.setStepCount(count + 1);
        recipeServiceImpl.updateById(newRecipe);
        return RecipeStepVO.objToVo(step);
    }

    @Override
    public QueryWrapper<RecipeStep> getRecipeStepQueryWrapper(RecipeStepQueryRequest recipeStepQueryRequest) {
        if (recipeStepQueryRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "请求参数为空");
        }
        QueryWrapper<RecipeStep> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq(ObjectUtils.isNotEmpty(recipeStepQueryRequest.getId()), "id", recipeStepQueryRequest.getId());
        queryWrapper.eq( ObjectUtils.isNotEmpty(recipeStepQueryRequest.getRecipeId()), "recipeId", recipeStepQueryRequest.getRecipeId());
        queryWrapper.like(StringUtils.isNotBlank(recipeStepQueryRequest.getTitle()),"title", recipeStepQueryRequest.getTitle().trim());
        queryWrapper.like(StringUtils.isNotBlank(recipeStepQueryRequest.getNote()),"note", recipeStepQueryRequest.getNote().trim());
        queryWrapper.ge(ObjectUtils.isNotEmpty(recipeStepQueryRequest.getMinOrderIndex()),"orderIndex", recipeStepQueryRequest.getMinOrderIndex());
        queryWrapper.le(ObjectUtils.isNotEmpty(recipeStepQueryRequest.getMaxOrderIndex()),"orderIndex", recipeStepQueryRequest.getMaxOrderIndex());
        queryWrapper.ge(ObjectUtils.isNotEmpty(recipeStepQueryRequest.getMinEstMinutes()),"estMinutes", recipeStepQueryRequest.getMinEstMinutes());
        queryWrapper.le(ObjectUtils.isNotEmpty(recipeStepQueryRequest.getMaxEstMinutes()),"estMinutes", recipeStepQueryRequest.getMaxEstMinutes());
        queryWrapper.eq( ObjectUtils.isNotEmpty(recipeStepQueryRequest.getParallelizable()), "parallelizable", recipeStepQueryRequest.getParallelizable()?1:0);
        // default order by orderIndex asc for deterministic results
        queryWrapper.orderByAsc("orderIndex");
        return queryWrapper;
    }

    @Override
    public boolean editRecipeStep(RecipeStepUpdateRequest recipeStepUpdateRequest, User loginUser) {
        // Validate parameters
        if (recipeStepUpdateRequest == null || loginUser == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数为空");
        }
        if (recipeStepUpdateRequest.getId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "步骤ID不能为空");
        }

        // Load existing step to get recipeId and verify existence
        RecipeStep existingStep = this.getById(recipeStepUpdateRequest.getId());
        if (existingStep == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "要修改的菜谱步骤不存在");
        }

        Long recipeId = existingStep.getRecipeId();
        
        // Load current steps and build the updated list
        List<RecipeStep> currentSteps = this.list(new QueryWrapper<RecipeStep>()
                .eq("recipeId", recipeId)
                .orderByAsc("orderIndex"));
        
        // Convert to upsert items, updating the target step
        List<RecipeStepUpsertItem> items = new java.util.ArrayList<>();
        for (RecipeStep step : currentSteps) {
            RecipeStepUpsertItem item = new RecipeStepUpsertItem();
            item.setId(step.getId());
            
            if (step.getId().equals(recipeStepUpdateRequest.getId())) {
                // This is the step being updated
                item.setTitle(StringUtils.isNotBlank(recipeStepUpdateRequest.getTitle()) 
                    ? recipeStepUpdateRequest.getTitle() : step.getTitle());
                item.setNote(recipeStepUpdateRequest.getNote() != null 
                    ? recipeStepUpdateRequest.getNote() : step.getNote());
                item.setEstMinutes(recipeStepUpdateRequest.getEstMinutes() != null 
                    ? recipeStepUpdateRequest.getEstMinutes() : step.getEstMinutes());
                item.setParallelizable(recipeStepUpdateRequest.getParallelizable() != null 
                    ? recipeStepUpdateRequest.getParallelizable() : (step.getParallelizable() != null && step.getParallelizable() == 1));
            } else {
                // Keep existing step unchanged
                item.setTitle(step.getTitle());
                item.setNote(step.getNote());
                item.setEstMinutes(step.getEstMinutes());
                item.setParallelizable(step.getParallelizable() != null && step.getParallelizable() == 1);
            }
            items.add(item);
        }
        
        // Delegate to saveRecipeSteps
        RecipeStepBulkSaveRequest bulkSaveRequest = new RecipeStepBulkSaveRequest();
        bulkSaveRequest.setRecipeId(recipeId);
        bulkSaveRequest.setItems(items);
        
        try {
            saveRecipeSteps(bulkSaveRequest, loginUser);
            return true;
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "更新菜谱步骤失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public java.util.List<RecipeStepVO> saveRecipeSteps(RecipeStepBulkSaveRequest request, User loginUser) {
        if (request == null || loginUser == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数为空");
        }
        Long recipeId = request.getRecipeId();
        if (recipeId == null || recipeId <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "recipeId 非法");
        }
        Recipe recipe = recipeServiceImpl.getById(recipeId);
        if (recipe == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "菜谱不存在");
        }
        if (!loginUser.getId().equals(recipe.getUserId()) && !userService.isAdmin(loginUser)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权操作该菜谱");
        }

        java.util.List<RecipeStepUpsertItem> items = request.getItems();
        if (items == null) {
            items = java.util.Collections.emptyList();
        }

        // 防误删保护：如果请求步骤列表为空但现存步骤非空，拒绝执行
        java.util.List<RecipeStep> existing = this.list(new QueryWrapper<RecipeStep>()
                .eq("recipeId", recipeId));
        if (items.isEmpty() && !existing.isEmpty()) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR,
                "请求步骤列表为空，但菜谱中存在 " + existing.size() + " 个步骤，疑似错误请求，拒绝执行清空操作");
        }
        // validate items and build final order
        java.util.Set<Long> seenIds = new java.util.HashSet<>();
        for (int i = 0; i < items.size(); i++) {
            RecipeStepUpsertItem it = items.get(i);
            if (it.getId() != null) {
                if (!seenIds.add(it.getId())) {
                    throw new BusinessException(ErrorCode.PARAMS_ERROR, "重复的步骤 id: " + it.getId());
                }
            }
            // basic field validation
            if (org.apache.commons.lang3.StringUtils.isBlank(it.getTitle()) || it.getTitle().trim().length() > 50) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "标题必填且≤50");
            }
            if (org.apache.commons.lang3.StringUtils.isNotBlank(it.getNote()) && it.getNote().trim().length() > 500) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "备注≤500");
            }
            if (it.getEstMinutes() != null && (it.getEstMinutes() < 0 || it.getEstMinutes() > 999)) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "预计分钟需在 0–999 之间");
            }
        }

        // existing steps already loaded above for safety check
        java.util.Map<Long, RecipeStep> existingById = new java.util.HashMap<>();
        for (RecipeStep s : existing) {
            existingById.put(s.getId(), s);
        }

        java.util.Set<Long> payloadIds = items.stream()
                .map(RecipeStepUpsertItem::getId)
                .filter(java.util.Objects::nonNull)
                .collect(java.util.stream.Collectors.toSet());

        // verify all provided ids belong to this recipe
        for (Long id : payloadIds) {
            if (!existingById.containsKey(id)) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "步骤不属于该菜谱: " + id);
            }
        }

        // free unique (recipeId, orderIndex) by shifting temporarily
        UpdateWrapper<RecipeStep> uwTmp = new UpdateWrapper<>();
        uwTmp.eq("recipeId", recipeId).setSql("orderIndex = orderIndex + 1000000");
        this.update(null, uwTmp);

        // deletes
        java.util.List<Long> toDelete = existing.stream()
                .map(RecipeStep::getId)
                .filter(id -> !payloadIds.contains(id))
                .collect(java.util.stream.Collectors.toList());
        if (!toDelete.isEmpty()) {
            this.removeByIds(toDelete);
        }

        // inserts and updates
        java.util.List<RecipeStep> toInsert = new java.util.ArrayList<>();
        java.util.List<RecipeStep> toUpdate = new java.util.ArrayList<>();
        for (int idx = 0; idx < items.size(); idx++) {
            RecipeStepUpsertItem it = items.get(idx);
            if (it.getId() == null) {
                RecipeStep s = new RecipeStep();
                s.setRecipeId(recipeId);
                s.setTitle(it.getTitle().trim());
                s.setNote(org.apache.commons.lang3.StringUtils.isBlank(it.getNote()) ? null : it.getNote().trim());
                s.setEstMinutes(it.getEstMinutes());
                s.setParallelizable(it.getParallelizable() == null ? null : (it.getParallelizable() ? 1 : 0));
                s.setOrderIndex(idx);
                // 持久化位置字段
                s.setPositionX(it.getPositionX() != null ? java.math.BigDecimal.valueOf(it.getPositionX()) : null);
                s.setPositionY(it.getPositionY() != null ? java.math.BigDecimal.valueOf(it.getPositionY()) : null);
                toInsert.add(s);
            } else {
                RecipeStep s = new RecipeStep();
                s.setId(it.getId());
                s.setTitle(it.getTitle().trim());
                s.setNote(org.apache.commons.lang3.StringUtils.isBlank(it.getNote()) ? null : it.getNote().trim());
                s.setEstMinutes(it.getEstMinutes());
                s.setParallelizable(it.getParallelizable() == null ? null : (it.getParallelizable() ? 1 : 0));
                s.setOrderIndex(idx);
                // 持久化位置字段
                s.setPositionX(it.getPositionX() != null ? java.math.BigDecimal.valueOf(it.getPositionX()) : null);
                s.setPositionY(it.getPositionY() != null ? java.math.BigDecimal.valueOf(it.getPositionY()) : null);
                toUpdate.add(s);
            }
        }
        if (!toInsert.isEmpty()) {
            this.saveBatch(toInsert);
        }
        if (!toUpdate.isEmpty()) {
            this.updateBatchById(toUpdate);
        }

        // 计算所有步骤的总耗时
        int totalTime = items.stream()
                .mapToInt(item -> item.getEstMinutes() != null ? item.getEstMinutes() : 0)
                .sum();

        // 同时更新 stepCount 和 totalTime
        Recipe upd = new Recipe();
        upd.setId(recipeId);
        upd.setStepCount(items.size());
        upd.setTotalTime(totalTime > 0 ? totalTime : null); // 如果总时间为0，设置为null
        recipeServiceImpl.updateById(upd);

        // return fresh list ordered
        java.util.List<RecipeStep> fresh = this.list(new QueryWrapper<RecipeStep>()
                .eq("recipeId", recipeId)
                .orderByAsc("orderIndex"));
        return fresh.stream().map(RecipeStepVO::objToVo).collect(java.util.stream.Collectors.toList());
    }

    @Override
    public boolean deleteRecipeStep(Long stepId, User loginUser) {
        if (stepId == null || stepId <= 0 || loginUser == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数错误");
        }

        // Load existing step to get recipeId
        RecipeStep existingStep = this.getById(stepId);
        if (existingStep == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "要删除的菜谱步骤不存在");
        }

        Long recipeId = existingStep.getRecipeId();
        
        // Load current steps and build list without the deleted step
        List<RecipeStep> currentSteps = this.list(new QueryWrapper<RecipeStep>()
                .eq("recipeId", recipeId)
                .orderByAsc("orderIndex"));
        
        // Convert to upsert items, excluding the deleted step
        List<RecipeStepUpsertItem> items = new ArrayList<>();
        for (RecipeStep step : currentSteps) {
            if (!step.getId().equals(stepId)) {
                items.add(convertToUpsertItem(step));
            }
        }
        
        // Delegate to saveRecipeSteps
        RecipeStepBulkSaveRequest bulkSaveRequest = new RecipeStepBulkSaveRequest();
        bulkSaveRequest.setRecipeId(recipeId);
        bulkSaveRequest.setItems(items);
        
        try {
            saveRecipeSteps(bulkSaveRequest, loginUser);
            return true;
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "删除菜谱步骤失败: " + e.getMessage());
        }
    }

    @Override
    public boolean moveRecipeStep(RecipeStepMoveRequest request, User loginUser) {
        if (request == null || loginUser == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数为空");
        }
        if (request.getRecipeId() == null || request.getStepId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "菜谱ID和步骤ID不能为空");
        }

        Long recipeId = request.getRecipeId();
        Long stepId = request.getStepId();
        Integer targetIndex = request.getTargetIndex();
        
        // Load current steps
        List<RecipeStep> currentSteps = this.list(new QueryWrapper<RecipeStep>()
                .eq("recipeId", recipeId)
                .orderByAsc("orderIndex"));
        
        if (currentSteps.isEmpty()) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "菜谱中没有步骤");
        }
        
        // Find the step to move
        RecipeStep stepToMove = null;
        int currentIndex = -1;
        for (int i = 0; i < currentSteps.size(); i++) {
            if (currentSteps.get(i).getId().equals(stepId)) {
                stepToMove = currentSteps.get(i);
                currentIndex = i;
                break;
            }
        }
        
        if (stepToMove == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "要移动的步骤不存在或不属于该菜谱");
        }
        
        // Resolve target index
        int finalTargetIndex = targetIndex != null ? targetIndex : currentSteps.size() - 1;
        if (finalTargetIndex < 0 || finalTargetIndex >= currentSteps.size()) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "目标位置不合法");
        }
        
        // If already at target position, no need to move
        if (currentIndex == finalTargetIndex) {
            return true;
        }
        
        // Remove from current position and insert at target position
        currentSteps.remove(currentIndex);
        currentSteps.add(finalTargetIndex, stepToMove);
        
        // Convert to upsert items
        List<RecipeStepUpsertItem> items = convertToUpsertItems(currentSteps);
        
        // Delegate to saveRecipeSteps
        RecipeStepBulkSaveRequest bulkSaveRequest = new RecipeStepBulkSaveRequest();
        bulkSaveRequest.setRecipeId(recipeId);
        bulkSaveRequest.setItems(items);
        
        try {
            saveRecipeSteps(bulkSaveRequest, loginUser);
            return true;
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "移动菜谱步骤失败: " + e.getMessage());
        }
    }

    @Override
    public boolean reorderRecipeSteps(RecipeStepReorderRequest request, User loginUser) {
        if (request == null || loginUser == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数为空");
        }
        if (request.getRecipeId() == null || request.getOrderedStepIds() == null || request.getOrderedStepIds().isEmpty()) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "菜谱ID和步骤ID列表不能为空");
        }

        Long recipeId = request.getRecipeId();
        List<Long> orderedStepIds = request.getOrderedStepIds();
        
        // Load current steps
        List<RecipeStep> currentSteps = this.list(new QueryWrapper<RecipeStep>()
                .eq("recipeId", recipeId)
                .orderByAsc("orderIndex"));
        
        // Verify that all provided step IDs belong to this recipe
        java.util.Set<Long> currentStepIds = currentSteps.stream()
                .map(RecipeStep::getId)
                .collect(java.util.stream.Collectors.toSet());
        
        java.util.Set<Long> providedStepIds = new java.util.HashSet<>(orderedStepIds);
        
        if (!currentStepIds.equals(providedStepIds)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "提供的步骤ID列表与菜谱中的步骤不匹配");
        }
        
        // Create a map for quick lookup
        java.util.Map<Long, RecipeStep> stepMap = currentSteps.stream()
                .collect(java.util.stream.Collectors.toMap(RecipeStep::getId, step -> step));
        
        // Build the reordered list
        List<RecipeStepUpsertItem> items = new ArrayList<>();
        for (Long stepId : orderedStepIds) {
            RecipeStep step = stepMap.get(stepId);
            items.add(convertToUpsertItem(step));
        }
        
        // Delegate to saveRecipeSteps
        RecipeStepBulkSaveRequest bulkSaveRequest = new RecipeStepBulkSaveRequest();
        bulkSaveRequest.setRecipeId(recipeId);
        bulkSaveRequest.setItems(items);
        
        try {
            saveRecipeSteps(bulkSaveRequest, loginUser);
            return true;
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "重新排序菜谱步骤失败: " + e.getMessage());
        }
    }

    @Override
    public List<RecipeStepVO> listRecipeSteps(Long recipeId, User loginUser) {
        if (recipeId == null || recipeId <= 0 || loginUser == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数错误");
        }
        
        // Verify recipe exists and check access (basic check, detailed auth in other operations)
        Recipe recipe = recipeServiceImpl.getById(recipeId);
        if (recipe == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "菜谱不存在");
        }
        
        // Load steps
        List<RecipeStep> steps = this.list(new QueryWrapper<RecipeStep>()
                .eq("recipeId", recipeId)
                .orderByAsc("orderIndex"));
        
        return steps.stream().map(RecipeStepVO::objToVo).collect(java.util.stream.Collectors.toList());
    }

    /**
     * Convert RecipeStep to RecipeStepUpsertItem
     * @param step the RecipeStep to convert
     * @return RecipeStepUpsertItem
     */
    private RecipeStepUpsertItem convertToUpsertItem(RecipeStep step) {
        RecipeStepUpsertItem item = new RecipeStepUpsertItem();
        item.setId(step.getId());
        item.setTitle(step.getTitle());
        item.setNote(step.getNote());
        item.setEstMinutes(step.getEstMinutes());
        item.setParallelizable(step.getParallelizable() != null && step.getParallelizable() == 1);
        // 返回位置字段
        item.setPositionX(step.getPositionX() != null ? step.getPositionX().doubleValue() : null);
        item.setPositionY(step.getPositionY() != null ? step.getPositionY().doubleValue() : null);
        return item;
    }

    /**
     * Convert list of RecipeStep to list of RecipeStepUpsertItem
     * @param steps the list of RecipeStep to convert
     * @return List of RecipeStepUpsertItem
     */
    private List<RecipeStepUpsertItem> convertToUpsertItems(List<RecipeStep> steps) {
        List<RecipeStepUpsertItem> items = new ArrayList<>();
        for (RecipeStep step : steps) {
            items.add(convertToUpsertItem(step));
        }
        return items;
    }

    /**
     * Resolve and validate insert index for a new step
     * - null means append to tail (index == count)
     * - valid range is [0, count]
     */
    private int resolveInsertIndex(int count, Integer insertAtIndex) {
        if (insertAtIndex == null) {
            return count;
        }
        if (insertAtIndex < 0 || insertAtIndex > count) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "插入位置不合法");
        }
        return insertAtIndex;
    }

    /**
     * Shift order indexes from a start index
     * @param recipeId
     * @param startInclusive
     * @param delta
     */
    private void shiftOrderIndexesFrom(Long recipeId, int startInclusive, int delta) {
        UpdateWrapper<RecipeStep> uw = new UpdateWrapper<>();
        uw.eq("recipeId", recipeId)
        .ge("orderIndex", startInclusive)
        .setSql("orderIndex = orderIndex + " + delta);
        this.update(null, uw);
    }


    private void validateRecipeStep(RecipeStep recipeStep) {
        //validate recipe id
        if (recipeStep.getRecipeId() == null || recipeStep.getRecipeId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "recipeId 非法");
        }

        //validate content
        if (StringUtils.isBlank(recipeStep.getTitle()) || recipeStep.getTitle().trim().length() > 50) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "标题必填且不超过 50 字");
        }
        if (StringUtils.isNotBlank(recipeStep.getNote()) && recipeStep.getNote().trim().length() > 500) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "备注不超过 500 字");
        }
        if (ObjectUtils.isNotEmpty(recipeStep.getEstMinutes())  && (recipeStep.getEstMinutes() < 0 ||  recipeStep.getEstMinutes()> 999)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "预计分钟范围应为 0-999");
        }
    }
}
