package com.yupi.springbootinit.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yupi.springbootinit.model.entity.ShoppingList;
import com.yupi.springbootinit.model.vo.ShoppingListVO;
import com.yupi.springbootinit.model.vo.ShoppingListStatisticsResult;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * @author CodeBuddy
 * @description 针对表【shopping_list(购物清单)】的数据库操作Mapper
 * @createDate 2025-09-22 16:00:00
 * @Entity com.yupi.springbootinit.model.entity.ShoppingList
 */
public interface ShoppingListMapper extends BaseMapper<ShoppingList> {

    /**
     * 根据用户ID查询购物清单详情（含食材信息）
     * @param userId 用户ID
     * @return 购物清单详情列表
     */
    @Select("SELECT " +
            "sl.id AS id, " +
            "sl.userId AS userId, " +
            "sl.ingredientId AS ingredientId, " +
            "i.name AS ingredientName, " +
            "i.category AS ingredientCategory, " +
            "sl.quantity AS quantity, " +
            "sl.unit AS unit, " +
            "sl.isPurchased AS isPurchased, " +
            "sl.note AS note, " +
            "i.description AS ingredientDescription, " +
            "sl.createTime AS createTime, " +
            "sl.updateTime AS updateTime " +
            "FROM shopping_list sl " +
            "INNER JOIN ingredients i ON sl.ingredientId = i.id AND i.isDelete = 0 " +
            "WHERE sl.userId = #{userId} AND sl.isDelete = 0 " +
            "ORDER BY sl.isPurchased ASC, sl.createTime DESC")
    List<ShoppingListVO> selectShoppingListWithIngredientsByUserId(@Param("userId") Long userId);

    /**
     * 根据用户ID和购买状态查询购物清单
     * @param userId 用户ID
     * @param isPurchased 购买状态
     * @return 购物清单详情列表
     */
    @Select("SELECT " +
            "sl.id AS id, " +
            "sl.userId AS userId, " +
            "sl.ingredientId AS ingredientId, " +
            "i.name AS ingredientName, " +
            "i.category AS ingredientCategory, " +
            "sl.quantity AS quantity, " +
            "sl.unit AS unit, " +
            "sl.isPurchased AS isPurchased, " +
            "sl.note AS note, " +
            "i.description AS ingredientDescription, " +
            "sl.createTime AS createTime, " +
            "sl.updateTime AS updateTime " +
            "FROM shopping_list sl " +
            "INNER JOIN ingredients i ON sl.ingredientId = i.id AND i.isDelete = 0 " +
            "WHERE sl.userId = #{userId} AND sl.isPurchased = #{isPurchased} AND sl.isDelete = 0 " +
            "ORDER BY sl.createTime DESC")
    List<ShoppingListVO> selectByUserIdAndStatus(@Param("userId") Long userId, @Param("isPurchased") Integer isPurchased);

    /**
     * 根据用户ID和食材分类查询购物清单
     * @param userId 用户ID
     * @param category 食材分类
     * @return 购物清单详情列表
     */
    @Select("SELECT " +
            "sl.id AS id, " +
            "sl.userId AS userId, " +
            "sl.ingredientId AS ingredientId, " +
            "i.name AS ingredientName, " +
            "i.category AS ingredientCategory, " +
            "sl.quantity AS quantity, " +
            "sl.unit AS unit, " +
            "sl.isPurchased AS isPurchased, " +
            "sl.note AS note, " +
            "i.description AS ingredientDescription, " +
            "sl.createTime AS createTime, " +
            "sl.updateTime AS updateTime " +
            "FROM shopping_list sl " +
            "INNER JOIN ingredients i ON sl.ingredientId = i.id AND i.isDelete = 0 " +
            "WHERE sl.userId = #{userId} AND i.category = #{category} AND sl.isDelete = 0 " +
            "ORDER BY sl.isPurchased ASC, sl.createTime DESC")
    List<ShoppingListVO> selectByUserIdAndCategory(@Param("userId") Long userId, @Param("category") String category);

    /**
     * 统计用户购物清单信息
     * @param userId 用户ID
     * @return 统计数据对象
     */
    @Select("SELECT " +
            "COUNT(*) AS totalItems, " +
            "SUM(CASE WHEN sl.isPurchased = 0 THEN 1 ELSE 0 END) AS unpurchasedItems, " +
            "SUM(CASE WHEN sl.isPurchased = 1 THEN 1 ELSE 0 END) AS purchasedItems, " +
            "SUM(CASE WHEN i.category = 'main' THEN 1 ELSE 0 END) AS mainIngredientCount, " +
            "SUM(CASE WHEN i.category = 'auxiliary' THEN 1 ELSE 0 END) AS auxiliaryIngredientCount, " +
            "SUM(CASE WHEN i.category = 'seasoning' THEN 1 ELSE 0 END) AS seasoningIngredientCount " +
            "FROM shopping_list sl " +
            "INNER JOIN ingredients i ON sl.ingredientId = i.id AND i.isDelete = 0 " +
            "WHERE sl.userId = #{userId} AND sl.isDelete = 0")
    ShoppingListStatisticsResult selectStatisticsByUserId(@Param("userId") Long userId);

    /**
     * 检查用户是否已添加指定食材到购物清单
     * @param userId 用户ID
     * @param ingredientId 食材ID
     * @return 购物清单项
     */
    @Select("SELECT * FROM shopping_list " +
            "WHERE userId = #{userId} AND ingredientId = #{ingredientId} AND isDelete = 0")
    ShoppingList selectByUserIdAndIngredientId(@Param("userId") Long userId, @Param("ingredientId") Long ingredientId);
}
