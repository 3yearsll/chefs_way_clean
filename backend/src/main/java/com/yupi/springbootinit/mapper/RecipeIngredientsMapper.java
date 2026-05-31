package com.yupi.springbootinit.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yupi.springbootinit.model.entity.RecipeIngredients;
import com.yupi.springbootinit.model.vo.RecipeIngredientDetailVO;
import org.apache.ibatis.annotations.*;

import java.math.BigDecimal;
import java.util.List;

/**
 * @author CodeBuddy
 * @description 针对表【recipe_ingredients(菜谱食材关联)】的数据库操作Mapper
 * @createDate 2025-01-09 14:00:00
 * @Entity com.yupi.springbootinit.model.entity.RecipeIngredients
 */
public interface RecipeIngredientsMapper extends BaseMapper<RecipeIngredients> {

    /**
     * 查询菜谱的完整食材信息（联表查询）
     * @param recipeId 菜谱ID
     * @return 菜谱食材详情列表
     */
    @Select("SELECT " +
            "ri.id, ri.recipeId, ri.ingredientId, ri.quantity, ri.unit, ri.category, ri.sortOrder, " +
            "ri.note, ri.isOptional, ri.createTime, ri.updateTime, " +
            "i.name as ingredient_name, i.category as ingredient_category, i.defaultUnit as ingredient_default_unit " +
            "FROM recipe_ingredients ri " +
            "LEFT JOIN ingredients i ON ri.ingredientId = i.id " +
            "WHERE ri.recipeId = #{recipeId} AND ri.isDelete = 0 AND i.isDelete = 0 " +
            "ORDER BY ri.category, ri.sortOrder, ri.id")
    @Results({
            @Result(property = "id", column = "id"),
            @Result(property = "recipeId", column = "recipeId"),
            @Result(property = "ingredientId", column = "ingredientId"),
            @Result(property = "quantity", column = "quantity"),
            @Result(property = "unit", column = "unit"),
            @Result(property = "category", column = "category"),
            @Result(property = "sortOrder", column = "sortOrder"),
            @Result(property = "note", column = "note"),
            @Result(property = "isOptional", column = "isOptional"),
            @Result(property = "createTime", column = "createTime"),
            @Result(property = "updateTime", column = "updateTime"),
            @Result(property = "ingredientName", column = "ingredient_name"),
            @Result(property = "ingredientCategory", column = "ingredient_category"),
            @Result(property = "ingredientDefaultUnit", column = "ingredient_default_unit")
    })
    List<RecipeIngredientDetailVO> selectDetailsByRecipeId(@Param("recipeId") Long recipeId);

    /**
     * 批量插入菜谱食材
     * @param ingredients 食材列表
     * @return 插入行数
     */
    @Insert("<script>" +
            "INSERT INTO recipe_ingredients (recipeId, ingredientId, quantity, unit, category, sortOrder, note, isOptional) VALUES " +
            "<foreach collection='ingredients' item='item' separator=','>" +
            "(#{item.recipeId}, #{item.ingredientId}, #{item.quantity}, #{item.unit}, #{item.category}, #{item.sortOrder}, #{item.note}, #{item.isOptional})" +
            "</foreach>" +
            "</script>")
    int batchInsert(@Param("ingredients") List<RecipeIngredients> ingredients);

    /**
     * 删除菜谱的所有食材（逻辑删除）
     * @param recipeId 菜谱ID
     * @return 删除行数
     */
    @Update("UPDATE recipe_ingredients SET isDelete = 1 WHERE recipeId = #{recipeId}")
    int deleteByRecipeId(@Param("recipeId") Long recipeId);

    /**
     * 调用数据库函数计算食材用量
     * @param originalQuantity 原始用量
     * @param originalServings 原始人份数
     * @param targetServings 目标人份数
     * @return 计算后的用量
     */
    @Select("SELECT fn_calculate_ingredient_quantity(#{originalQuantity}, #{originalServings}, #{targetServings})")
    BigDecimal calculateIngredientQuantity(@Param("originalQuantity") BigDecimal originalQuantity,
                                         @Param("originalServings") Integer originalServings,
                                         @Param("targetServings") Integer targetServings);

    /**
     * 调用存储过程批量添加菜谱食材
     * @param recipeId 菜谱ID
     * @param ingredientsJson 食材JSON数据
     */
    @Select("CALL sp_batch_add_recipe_ingredients(#{recipeId}, #{ingredientsJson})")
    void batchAddRecipeIngredients(@Param("recipeId") Long recipeId, @Param("ingredientsJson") String ingredientsJson);

    /**
     * 根据食材ID查询使用该食材的菜谱数量
     * @param ingredientId 食材ID
     * @return 使用数量
     */
    @Select("SELECT COUNT(DISTINCT recipeId) FROM recipe_ingredients WHERE ingredientId = #{ingredientId} AND isDelete = 0")
    int countRecipesByIngredientId(@Param("ingredientId") Long ingredientId);

    /**
     * 查询菜谱食材按分类分组
     * @param recipeId 菜谱ID
     * @return 分类分组的食材列表
     */
    @Select("SELECT " +
            "ri.category, " +
            "COUNT(*) as ingredient_count, " +
            "GROUP_CONCAT(i.name ORDER BY ri.sortOrder SEPARATOR ', ') as ingredient_names " +
            "FROM recipe_ingredients ri " +
            "LEFT JOIN ingredients i ON ri.ingredientId = i.id " +
            "WHERE ri.recipeId = #{recipeId} AND ri.isDelete = 0 AND i.isDelete = 0 " +
            "GROUP BY ri.category " +
            "ORDER BY ri.category")
    @MapKey("category")
    List<java.util.Map<String, Object>> selectIngredientsByCategory(@Param("recipeId") Long recipeId);
}