package com.yupi.springbootinit.model.vo;

import com.yupi.springbootinit.model.entity.Ingredients;
import lombok.Data;
import org.springframework.beans.BeanUtils;

import java.util.Date;

/**
 * 食材基础信息视图对象
 */
@Data
public class IngredientVO {

    /**
     * 食材ID
     */
    private Long id;

    /**
     * 食材名称
     */
    private String name;

    /**
     * 食材分类（main-主料，auxiliary-辅料，seasoning-调料，other-其他）
     */
    private String category;

    /**
     * 默认计量单位
     */
    private String defaultUnit;

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 更新时间
     */
    private Date updateTime;

    /**
     * 封装类转对象
     */
    public static Ingredients voToObj(IngredientVO ingredientVO) {
        if (ingredientVO == null) {
            return null;
        }
        Ingredients ingredients = new Ingredients();
        BeanUtils.copyProperties(ingredientVO, ingredients);
        return ingredients;
    }

    /**
     * 对象转封装类
     */
    public static IngredientVO objToVo(Ingredients ingredients) {
        if (ingredients == null) {
            return null;
        }
        IngredientVO ingredientVO = new IngredientVO();
        BeanUtils.copyProperties(ingredients, ingredientVO);
        return ingredientVO;
    }
}