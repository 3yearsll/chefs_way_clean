package com.yupi.springbootinit.service;

import com.yupi.springbootinit.model.dto.ai.CookAssistantRequest;
import com.yupi.springbootinit.model.dto.ai.CookAssistantResponse;

/**
 * 烹饪助手服务
 *
 * @author cxw
 */
public interface CookAssistantService {
    
    /**
     * 获取AI回复（带Token统计）
     *
     * @param userId 用户ID
     * @param request 请求参数
     * @return AI回复响应
     */
    CookAssistantResponse getAiReply(Long userId, CookAssistantRequest request);
}
