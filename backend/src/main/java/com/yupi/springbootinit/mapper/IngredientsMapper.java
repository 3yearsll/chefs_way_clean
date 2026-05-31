package com.yupi.springbootinit.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yupi.springbootinit.model.entity.Ingredients;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * @author CodeBuddy
 * @description 针对表【ingredients(食材基础信息)】的数据库操作Mapper
 * @createDate 2025-01-09 14:00:00
 * @Entity com.yupi.springbootinit.model.entity.Ingredients
 */
public interface IngredientsMapper extends BaseMapper<Ingredients> {

    /**
     * 根据分类查询食材列表
     * @param category 食材分类
     * @return 食材列表
     */
    @Select("SELECT * FROM ingredients WHERE category = #{category} AND is_delete = 0 ORDER BY name")
    List<Ingredients> selectByCategory(@Param("category") String category);

    /**
     * 根据名称模糊查询食材
     * @param name 食材名称关键词
     * @return 食材列表
     */
    @Select("SELECT * FROM ingredients WHERE name LIKE CONCAT('%', #{name}, '%') AND is_delete = 0 ORDER BY name")
    List<Ingredients> selectByNameLike(@Param("name") String name);

    /**
     * 获取所有食材分类
     * @return 分类列表
     */
    @Select("SELECT DISTINCT category FROM ingredients WHERE is_delete = 0 ORDER BY category")
    List<String> selectAllCategories();

    /**
     * 获取所有计量单位
     * @return 单位列表
     */
    @Select("SELECT DISTINCT default_unit FROM ingredients WHERE is_delete = 0 AND default_unit IS NOT NULL ORDER BY default_unit")
    List<String> selectAllUnits();

    /**
     * 根据分类和名称查询食材（支持分页）
     * @param category 食材分类（可为空）
     * @param name 食材名称关键词（可为空）
     * @return 食材列表
     */
    @Select("<script>" +
            "SELECT * FROM ingredients WHERE is_delete = 0 " +
            "<if test='category != null and category != \"\"'>" +
            "AND category = #{category} " +
            "</if>" +
            "<if test='name != null and name != \"\"'>" +
            "AND name LIKE CONCAT('%', #{name}, '%') " +
            "</if>" +
            "ORDER BY category, name" +
            "</script>")
    List<Ingredients> selectByCategoryAndName(@Param("category") String category, @Param("name") String name);
}