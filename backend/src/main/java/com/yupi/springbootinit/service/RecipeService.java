package com.yupi.springbootinit.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.yupi.springbootinit.model.dto.recipe.RecipeAddRequest;
import com.yupi.springbootinit.model.dto.recipe.RecipeCoverRequest;
import com.yupi.springbootinit.model.dto.recipe.RecipeQueryRequest;
import com.yupi.springbootinit.model.dto.recipe.RecipeUpdateRequest;
import com.yupi.springbootinit.model.entity.Recipe;
import com.yupi.springbootinit.model.entity.RecipeStep;
import com.yupi.springbootinit.model.entity.User;
import com.yupi.springbootinit.model.vo.RecipeVO;
import org.apache.poi.ss.usermodel.Picture;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.List;

/**
 * 菜谱领域服务
 *
 * - 负责 Recipe / RecipeStep / RecipeTag 的业务编排与数据一致性
 * - 仅接收必要入参，权限由调用方传入 ownerUserId 进行拥有者校验
 */
public interface RecipeService extends IService<Recipe> {

    /**
     * create a recipe
     * @param recipeAddRequest
     * @param loginUser
     * @return
     */
    RecipeVO createRecipe(RecipeAddRequest recipeAddRequest, User loginUser);

    /**
     * edit recipe
     * @param recipeUpdateRequest
     * @param loginUser
     */
    void editRecipe(RecipeUpdateRequest recipeUpdateRequest, User loginUser);

    /**
     * get recipe query  wrapper
     * @param recipeQueryRequest
     * @return
     */
    QueryWrapper<Recipe> getRecipeQueryWrapper(RecipeQueryRequest recipeQueryRequest);

    /**
     * delete recipe
     * @param id
     * @param loginUser
     */
    void deleteRecipe(Long id, User loginUser);

    /**
     * validate the recipe (name, description, introduction)
     * @param recipe
     */
    void validRecipe(Recipe recipe);

    /**
     * auth check
     * @param recipe
     * @param loginUser
     */
    void checkRecipeAuth(Recipe recipe, User loginUser);

    /**
     * recipe to recipevo
     * @param recipe
     * @return
     */
    RecipeVO getRecipeVO(Recipe recipe);

    /**
     * get vo list page
     * @param recipePage
     * @return
     */
    Page<RecipeVO> getRecipeVOPage(Page<Recipe> recipePage);

    String updateRecipeCover(@RequestPart("file") MultipartFile multipartFile, RecipeCoverRequest recipeCoverRequest, User loginUser) throws IOException;

    /**
     * 分页查询菜谱列表（带缓存）
     * @param queryRequest 查询请求
     * @return 菜谱VO分页
     */
    Page<RecipeVO> listRecipeVOByPage(RecipeQueryRequest queryRequest);

    /**
     * 获取用户菜谱列表（带缓存）
     * @param userId 用户ID
     * @param current 当前页
     * @param pageSize 页面大小
     * @return 用户菜谱VO分页
     */
    Page<RecipeVO> getUserRecipeVOByPage(Long userId, long current, long pageSize);

    /**
     * 获取包含食材信息的菜谱详情
     * @param recipeId 菜谱ID
     * @return 包含食材信息的菜谱VO
     */
    RecipeVO getRecipeVOWithIngredients(Long recipeId);

    /**
     * 获取所有菜谱的简化信息（用于菜单规划）
     * 仅返回 id, name, tags, difficulty, estimatedMinutes 字段
     * @return 简化的菜谱列表
     */
    List<RecipeVO> getAllRecipesSimple();

}
