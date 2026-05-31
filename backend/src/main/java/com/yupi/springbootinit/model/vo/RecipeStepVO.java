package com.yupi.springbootinit.model.vo;

import cn.hutool.json.JSONUtil;
import com.yupi.springbootinit.model.entity.RecipeStep;
import lombok.Data;
import org.springframework.beans.BeanUtils;

import java.math.BigDecimal;
import java.util.Date;

@Data
public class RecipeStepVO {
    /**
     * 步骤ID（主键）
     */
    private Long id;
    
    private Long recipeId;

    /**
     * 步骤标题（≤50）
     * -- GETTER --
     *  步骤标题（≤50）

     */
    private String title;

    /**
     * 备注（≤500）
     * -- GETTER --
     *  备注（≤500）

     */
    private String note;

    /**
     * 顺序（0 起，连续）
     * -- GETTER --
     *  顺序（0 起，连续）

     */
    private Integer orderIndex;

    /**
     * 预计分钟数（0–999，可空）
     * -- GETTER --
     *  预计分钟数（0–999，可空）

     */
    private Integer estMinutes;
// RecipeStep.java 添加字段
    /**
     * 节点X坐标位置
     */
    private BigDecimal positionX;

    /**
     * 节点Y坐标位置
     */
    private BigDecimal positionY;
    /**
     * 是否可并行（可空）
     * -- GETTER --
     *  是否可并行（可空）

     */
    private Integer parallelizable;

    /**
     * 创建时间
     * -- GETTER --
     *  创建时间

     */
    private Date createTime;

    /**
     * 更新时间
     * -- GETTER --
     *  更新时间

     */
    private Date updateTime;

    /**
     * 封装类转对象
     */
    public static RecipeStep voToObj(RecipeStepVO recipeVO) {
        if (recipeVO == null) {
            return null;
        }
        RecipeStep recipeStep = new RecipeStep();
        BeanUtils.copyProperties(recipeVO, recipeStep);
        return recipeStep;
    }

    /**
     * 对象转封装类
     */
    public static RecipeStepVO objToVo(RecipeStep recipeStep) {
        if (recipeStep == null) {
            return null;
        }
        RecipeStepVO recipeStepVO = new RecipeStepVO();
        BeanUtils.copyProperties(recipeStep, recipeStepVO);
        return recipeStepVO;
    }
}
