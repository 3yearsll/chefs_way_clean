package com.yupi.springbootinit.controller;

import com.yupi.springbootinit.annotation.AuthCheck;
import com.yupi.springbootinit.common.BaseResponse;
import com.yupi.springbootinit.common.ErrorCode;
import com.yupi.springbootinit.common.ResultUtils;
import com.yupi.springbootinit.constant.UserConstant;
import com.yupi.springbootinit.exception.BusinessException;
import com.yupi.springbootinit.model.dto.ai.RecipeStepOptimizeRequest;
import com.yupi.springbootinit.model.dto.ai.RecipeStepOptimizeResponse;
import com.yupi.springbootinit.model.entity.User;
import com.yupi.springbootinit.service.CookingWorkflowService;
import com.yupi.springbootinit.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;

/**
 * 烹饪流程优化控制器
 * 
 * 使用 NLP + 规则引擎方案，替代原有的 LLM 方案
 * 优势：确定性输出、零 Token 消耗、毫秒级响应
 *
 * @author cxw
 */
@RestController
@RequestMapping("/cooking-workflow")
@Slf4j
@Tag(name = "烹饪流程优化", description = "多道菜步骤优化和并行化处理")
public class CookingWorkflowController {

    @Resource
    @Qualifier("nlpCookingWorkflowService")  // 使用 NLP 方案
    private CookingWorkflowService cookingWorkflowService;

    @Resource
    private UserService userService;

    /**
     * 优化多道菜的烹饪步骤流程
     */
    @PostMapping("/optimize")
    @AuthCheck(mustRole = UserConstant.DEFAULT_ROLE)
    @Operation(summary = "优化烹饪步骤", description = "分析多道菜的步骤依赖关系，优化执行顺序以最小化总耗时")
    public BaseResponse<RecipeStepOptimizeResponse> optimizeRecipeSteps(
            @RequestBody RecipeStepOptimizeRequest request,
            HttpServletRequest httpRequest) {

        // 获取当前登录用户
        User loginUser = userService.getLoginUser(httpRequest);
        if (loginUser == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }

        // 调用服务进行优化
        RecipeStepOptimizeResponse response = cookingWorkflowService.optimizeRecipeSteps(
                loginUser.getId(), 
                request);

        return ResultUtils.success(response);
    }
}
