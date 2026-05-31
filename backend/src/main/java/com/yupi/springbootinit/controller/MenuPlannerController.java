package com.yupi.springbootinit.controller;

import com.yupi.springbootinit.annotation.AuthCheck;
import com.yupi.springbootinit.common.BaseResponse;
import com.yupi.springbootinit.common.ErrorCode;
import com.yupi.springbootinit.common.ResultUtils;
import com.yupi.springbootinit.constant.UserConstant;
import com.yupi.springbootinit.exception.BusinessException;
import com.yupi.springbootinit.model.dto.ai.MenuSuggestRequest;
import com.yupi.springbootinit.model.dto.ai.MenuSuggestResponse;
import com.yupi.springbootinit.model.entity.User;
import com.yupi.springbootinit.service.MenuPlannerService;
import com.yupi.springbootinit.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;

/**
 * 智能菜单规划控制器
 * 提供基于 AI 的菜单生成和替换功能
 *
 * @author cxw
 */
@RestController
@RequestMapping("/menu-planner")
@Slf4j
@Tag(name = "智能菜单规划", description = "AI 菜单推荐、替换和优化")
public class MenuPlannerController {

    @Resource
    private MenuPlannerService menuPlannerService;

    @Resource
    private UserService userService;

    /**
     * 生成菜单推荐
     * 支持两种模式：
     * 1. 完整生成模式：根据场景推荐多道菜（count=3-6）
     * 2. 单项替换模式：替换菜单中的某道菜（count=1, exclude=[旧菜名], currentMenu=[其他菜]）
     */
    @PostMapping("/suggest")
    @AuthCheck(mustRole = UserConstant.DEFAULT_ROLE)
    @Operation(
            summary = "生成菜单推荐",
            description = "根据场景、人数、偏好推荐菜品。支持完整生成和单项替换两种模式。"
    )
    public BaseResponse<MenuSuggestResponse> suggestMenu(
            @RequestBody MenuSuggestRequest request,
            HttpServletRequest httpRequest) {

        // 获取当前登录用户
        User loginUser = userService.getLoginUser(httpRequest);
        if (loginUser == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }

        log.info("菜单推荐请求 - userId: {}, scene: {}, people: {}, count: {}",
                loginUser.getId(), request.getScene(), request.getPeople(), request.getCount());

        // 调用服务生成菜单
        MenuSuggestResponse response = menuPlannerService.suggestMenu(
                loginUser.getId(),
                request);

        log.info("菜单推荐成功 - userId: {}, 推荐{}道菜, Token: {}",
                loginUser.getId(), response.getItems().size(), response.getTotalTokens());

        return ResultUtils.success(response);
    }

    /**
     * 替换菜单中的某道菜（便捷接口）
     * 这是 suggest 接口的便捷封装，专门用于替换场景
     */
    @PostMapping("/replace-item")
    @AuthCheck(mustRole = UserConstant.DEFAULT_ROLE)
    @Operation(
            summary = "替换菜品",
            description = "在已有菜单基础上替换某道菜，自动避免重复类型"
    )
    public BaseResponse<MenuSuggestResponse.MenuItem> replaceMenuItem(
            @RequestBody MenuReplaceRequest replaceRequest,
            HttpServletRequest httpRequest) {

        // 获取当前登录用户
        User loginUser = userService.getLoginUser(httpRequest);
        if (loginUser == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }

        log.info("替换菜品请求 - userId: {}, 替换: {}, 当前菜单: {}",
                loginUser.getId(), replaceRequest.getOldItemName(), replaceRequest.getCurrentMenu());

        // 构建 MenuSuggestRequest（替换模式）
        MenuSuggestRequest request = new MenuSuggestRequest();
        request.setScene(replaceRequest.getScene());
        request.setPeople(replaceRequest.getPeople());
        request.setCount(1); // 只推荐一道菜
        request.setPreferences(replaceRequest.getPreferences());

        // 设置排除和当前菜单
        if (replaceRequest.getOldItemName() != null) {
            request.setExclude(java.util.Collections.singletonList(replaceRequest.getOldItemName()));
        }
        request.setCurrentMenu(replaceRequest.getCurrentMenu());

        // 调用服务生成菜单
        MenuSuggestResponse response = menuPlannerService.suggestMenu(
                loginUser.getId(),
                request);

        // 返回第一道菜（替换的新菜）
        if (response.getItems() == null || response.getItems().isEmpty()) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "AI未返回推荐菜品");
        }

        MenuSuggestResponse.MenuItem newItem = response.getItems().get(0);

        log.info("替换菜品成功 - userId: {}, 新菜: {}, Token: {}",
                loginUser.getId(), newItem.getName(), response.getTotalTokens());

        return ResultUtils.success(newItem);
    }

    /**
     * 菜品替换请求（便捷接口的专用DTO）
     */
    @lombok.Data
    public static class MenuReplaceRequest {
        /**
         * 场景描述
         */
        private String scene;

        /**
         * 用餐人数
         */
        private Integer people;

        /**
         * 要替换的旧菜名
         */
        private String oldItemName;

        /**
         * 当前菜单中的其他菜品
         */
        private java.util.List<String> currentMenu;

        /**
         * 饮食偏好（可选）
         */
        private MenuSuggestRequest.Preferences preferences;
    }
}
