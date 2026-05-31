package com.yupi.springbootinit.service;

import com.yupi.springbootinit.model.dto.ai.MenuSuggestRequest;
import com.yupi.springbootinit.model.dto.ai.MenuSuggestResponse;

/**
 * 菜单规划服务
 * 提供基于 AI 的智能菜单推荐功能
 *
 * @author cxw
 */
public interface MenuPlannerService {

    /**
     * 生成菜单推荐
     * 支持完整生成和单项替换两种模式：
     * - 完整生成：根据场景、人数、偏好推荐多道菜
     * - 单项替换：在已有菜单基础上替换某一道菜
     *
     * @param userId 用户ID（用于Token扣减）
     * @param request 菜单生成请求
     * @return 推荐的菜单列表
     */
    MenuSuggestResponse suggestMenu(Long userId, MenuSuggestRequest request);
}
