//package com.yupi.springbootinit.service;
//
//import cn.hutool.json.JSONUtil;
//import com.yupi.springbootinit.model.dto.ai.RecipeStepOptimizeRequest;
//import com.yupi.springbootinit.model.dto.ai.RecipeStepOptimizeResponse;
//import com.yupi.springbootinit.model.entity.RecipeStep;
//import org.junit.jupiter.api.Test;
//import org.springframework.boot.test.context.SpringBootTest;
//
//import jakarta.annotation.Resource;
//import java.math.BigDecimal;
//import java.util.ArrayList;
//import java.util.Date;
//import java.util.List;
//
///**
// * AI步骤优化服务测试
// *
// * @author cxw
// */
//@SpringBootTest
//public class AiStepOptimizeTest {
//
//    @Resource
//    private AiKitchenAssistantService aiKitchenAssistantService;
//
//    @Test
//    public void testOptimizeRecipeSteps() {
//        // 准备测试数据：煮鸡蛋 + 蛋炒饭
//        RecipeStepOptimizeRequest request = new RecipeStepOptimizeRequest();
//        request.setParallelLimit(2); // 2个灶台
//        request.setOptimizeTarget("time");
//
//        List<RecipeStepOptimizeRequest.RecipeStepGroup> recipeGroups = new ArrayList<>();
//
//        // 菜谱1：煮鸡蛋
//        RecipeStepOptimizeRequest.RecipeStepGroup group1 = new RecipeStepOptimizeRequest.RecipeStepGroup();
//        group1.setRecipeId("1001");
//        group1.setRecipeName("煮鸡蛋");
//
//        List<RecipeStep> steps1 = new ArrayList<>();
//        RecipeStep step1_1 = new RecipeStep();
//        step1_1.setId(10011L);
//        step1_1.setRecipeId(1001L);
//        step1_1.setTitle("洗鸡蛋");
//        step1_1.setNote("将鸡蛋洗净");
//        step1_1.setOrderIndex(0);
//        step1_1.setEstMinutes(2);
//        step1_1.setParallelizable(1);
//        steps1.add(step1_1);
//
//        RecipeStep step1_2 = new RecipeStep();
//        step1_2.setId(10012L);
//        step1_2.setRecipeId(1001L);
//        step1_2.setTitle("煮鸡蛋");
//        step1_2.setNote("冷水下锅，煮沸后转中火煮8分钟");
//        step1_2.setOrderIndex(1);
//        step1_2.setEstMinutes(12);
//        step1_2.setParallelizable(0); // 需要占用灶台
//        steps1.add(step1_2);
//
//        RecipeStep step1_3 = new RecipeStep();
//        step1_3.setId(10013L);
//        step1_3.setRecipeId(1001L);
//        step1_3.setTitle("过冷水");
//        step1_3.setNote("煮好后放入冷水中降温，方便剥壳");
//        step1_3.setOrderIndex(2);
//        step1_3.setEstMinutes(2);
//        step1_3.setParallelizable(1);
//        steps1.add(step1_3);
//
//        group1.setSteps(steps1);
//        recipeGroups.add(group1);
//
//        // 菜谱2：蛋炒饭
//        RecipeStepOptimizeRequest.RecipeStepGroup group2 = new RecipeStepOptimizeRequest.RecipeStepGroup();
//        group2.setRecipeId("1002");
//        group2.setRecipeName("蛋炒饭");
//
//        List<RecipeStep> steps2 = new ArrayList<>();
//        RecipeStep step2_1 = new RecipeStep();
//        step2_1.setId(10021L);
//        step2_1.setRecipeId(1002L);
//        step2_1.setTitle("准备食材");
//        step2_1.setNote("打散鸡蛋，切配葱花等配菜");
//        step2_1.setOrderIndex(0);
//        step2_1.setEstMinutes(3);
//        step2_1.setParallelizable(1);
//        steps2.add(step2_1);
//
//        RecipeStep step2_2 = new RecipeStep();
//        step2_2.setId(10022L);
//        step2_2.setRecipeId(1002L);
//        step2_2.setTitle("炒鸡蛋");
//        step2_2.setNote("热油，倒入蛋液炒散，盛出备用");
//        step2_2.setOrderIndex(1);
//        step2_2.setEstMinutes(3);
//        step2_2.setParallelizable(0); // 需要占用灶台
//        steps2.add(step2_2);
//
//        RecipeStep step2_3 = new RecipeStep();
//        step2_3.setId(10023L);
//        step2_3.setRecipeId(1002L);
//        step2_3.setTitle("炒饭");
//        step2_3.setNote("下米饭翻炒，加入鸡蛋和配料，调味出锅");
//        step2_3.setOrderIndex(2);
//        step2_3.setEstMinutes(5);
//        step2_3.setParallelizable(0); // 需要占用灶台
//        steps2.add(step2_3);
//
//        group2.setSteps(steps2);
//        recipeGroups.add(group2);
//
//        request.setRecipeGroups(recipeGroups);
//
//        // 调用优化服务
//        System.out.println("=== 测试多菜谱步骤优化 ===");
//        System.out.println("输入请求：");
//        System.out.println(JSONUtil.toJsonPrettyStr(request));
//
//        RecipeStepOptimizeResponse response = aiKitchenAssistantService.optimizeRecipeSteps(request);
//
//        System.out.println("\n优化结果：");
//        System.out.println(JSONUtil.toJsonPrettyStr(response));
//
//        System.out.println("\n优化摘要：");
//        System.out.println("原始总耗时：" + response.getOriginalTotalMinutes() + "分钟");
//        System.out.println("优化后总耗时：" + response.getOptimizedTotalMinutes() + "分钟");
//        System.out.println("节省时间：" + response.getSavedMinutes() + "分钟");
//        System.out.println("优化建议：" + response.getSuggestion());
//
//        System.out.println("\n优化后的执行顺序：");
//        for (RecipeStepOptimizeResponse.OptimizedStep step : response.getOptimizedSteps()) {
//            System.out.printf("[%d-%d分钟] %s - %s (并行组%d)%n",
//                    step.getStartMinute(),
//                    step.getEndMinute(),
//                    step.getRecipeName(),
//                    step.getTitle(),
//                    step.getParallelGroup());
//        }
//    }
//}
