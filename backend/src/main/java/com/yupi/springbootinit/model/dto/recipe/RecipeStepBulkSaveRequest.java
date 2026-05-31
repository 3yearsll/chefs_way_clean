package com.yupi.springbootinit.model.dto.recipe;

import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 批量保存菜谱步骤（全量覆盖保存）
 * - items 按数组顺序作为最终顺序（orderIndex = 0..n-1）
 */
@Data
public class RecipeStepBulkSaveRequest implements Serializable {
    private Long recipeId;

    @JsonAlias("steps") // 兼容前端可能发送的 "steps" 字段名
    private List<RecipeStepUpsertItem> items;
    // 可选：用于乐观锁并发控制
    //todo: 添加乐观锁(MVP阶段暂不实现)
   // private Long stepsVersion;
}


