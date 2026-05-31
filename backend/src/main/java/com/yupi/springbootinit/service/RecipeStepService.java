package com.yupi.springbootinit.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.yupi.springbootinit.model.dto.recipe.RecipeStepAddRequest;
import com.yupi.springbootinit.model.dto.recipe.RecipeStepUpdateRequest;
import com.yupi.springbootinit.model.dto.recipe.RecipeStepQueryRequest;
import com.yupi.springbootinit.model.dto.recipe.RecipeStepBulkSaveRequest;
import com.yupi.springbootinit.model.dto.recipe.RecipeStepMoveRequest;
import com.yupi.springbootinit.model.dto.recipe.RecipeStepReorderRequest;
import com.yupi.springbootinit.model.entity.RecipeStep;
import com.yupi.springbootinit.model.entity.User;
import com.yupi.springbootinit.model.vo.RecipeStepVO;

/**
* @author cxw
* @description 针对表【recipe_step(菜谱步骤)】的数据库操作Service
* @createDate 2025-08-08 19:02:33
*/
public interface RecipeStepService extends IService<RecipeStep> {

    /**
     * 创建菜谱步骤（支持插入到指定位置，未指定则追加）
     * - 登录态校验与拥有者校验在服务内完成
     * - 维持 orderIndex 从 0 连续；插入位置及之后整体后移
     * - 更新 recipe.stepCount
     *
     * @param request  步骤创建请求
     * @param loginUser 当前登录用户
     * @return 新增后的步骤实体
     */
    RecipeStepVO createRecipeStep(RecipeStepAddRequest request, User loginUser);

    /**
     * 更新菜谱步骤
     * - 仅更新步骤内容字段，不改变orderIndex
     * - 拥有者校验在服务内完成
     *
     * @param request 步骤更新请求
     * @param loginUser 当前登录用户
     * @return 是否更新成功
     */
    boolean editRecipeStep(RecipeStepUpdateRequest request, User loginUser);

    /**
     * 删除菜谱步骤
     * - 删除后自动调整后续步骤的orderIndex
     * - 更新 recipe.stepCount
     *
     * @param stepId 步骤ID
     * @param loginUser 当前登录用户
     * @return 是否删除成功
     */
    boolean deleteRecipeStep(Long stepId, User loginUser);

    /**
     * 移动单个步骤到新位置
     * - 维持orderIndex连续性
     * - 通过内部调用saveRecipeSteps实现
     *
     * @param request 移动请求
     * @param loginUser 当前登录用户
     * @return 是否移动成功
     */
    boolean moveRecipeStep(RecipeStepMoveRequest request, User loginUser);

    /**
     * 批量重新排序步骤
     * - 按orderedStepIds的顺序重新分配orderIndex
     * - 通过内部调用saveRecipeSteps实现
     *
     * @param request 重排请求
     * @param loginUser 当前登录用户
     * @return 是否重排成功
     */
    boolean reorderRecipeSteps(RecipeStepReorderRequest request, User loginUser);

    /**
     * 查询菜谱的所有步骤（按orderIndex排序）
     *
     * @param recipeId 菜谱ID
     * @param loginUser 当前登录用户
     * @return 步骤列表
     */
    java.util.List<RecipeStepVO> listRecipeSteps(Long recipeId, User loginUser);

    /**
     * 生成步骤查询条件
     */
    QueryWrapper<RecipeStep> getRecipeStepQueryWrapper(RecipeStepQueryRequest recipeStepQueryRequest);
    
    /**
     * 全量保存步骤列表（本地编辑后一次性提交）
     * - 以前端 items 的顺序作为最终顺序（orderIndex 0..n-1）
     * - 新增：item.id 为空；更新：item.id 存在；删除：现有步骤中不存在于 items 的 id
     * - 这是所有步骤写操作的统一入口（其他单步操作最终都会调用此方法）
     */
    java.util.List<RecipeStepVO> saveRecipeSteps(RecipeStepBulkSaveRequest request, User loginUser);
    
}
