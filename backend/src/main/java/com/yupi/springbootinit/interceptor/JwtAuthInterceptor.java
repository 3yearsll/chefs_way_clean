package com.yupi.springbootinit.interceptor;

import com.yupi.springbootinit.common.ErrorCode;
import com.yupi.springbootinit.exception.BusinessException;
import com.yupi.springbootinit.model.entity.User;
import com.yupi.springbootinit.service.UserCacheService;
import com.yupi.springbootinit.utils.JwtUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * JWT认证拦截器
 * 替代传统的Session认证方式
 *
 * @author cxw
 */
@Component
@Slf4j
public class JwtAuthInterceptor implements HandlerInterceptor {

    @Resource
    private JwtUtils jwtUtils;

    @Resource
    private UserCacheService userCacheService;

    /**
     * 请求属性key，用于存储当前登录用户
     */
    public static final String CURRENT_USER_KEY = "currentUser";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 从请求头获取token
        String token = getTokenFromRequest(request);
        
        if (StringUtils.isBlank(token)) {
            // 没有token，继续执行（某些接口可能不需要登录）
            return true;
        }

        // 验证token
        if (!jwtUtils.validateToken(token)) {
            log.warn("无效的JWT token: {}", token);
            return true; // 继续执行，让具体的接口方法处理未登录情况
        }

        // 从token获取用户ID
        Long userId = jwtUtils.getUserIdFromToken(token);
        if (userId == null) {
            log.warn("无法从token中获取用户ID: {}", token);
            return true;
        }

        // 从缓存获取用户信息
        User user = userCacheService.getUserFromCache(userId);
        if (user == null) {
            log.warn("缓存中未找到用户信息，userId: {}", userId);
            return true;
        }

        // 检查用户是否被封禁
        if ("ban".equals(user.getUserRole())) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "账户已被封禁");
        }

        // 将用户信息存储到请求属性中
        request.setAttribute(CURRENT_USER_KEY, user);

        // 检查token是否即将过期，如果是则刷新缓存过期时间
        if (jwtUtils.isTokenExpiringSoon(token)) {
            try {
                userCacheService.refreshUserCache(user);
                log.info("刷新即将过期的用户缓存，userId: {}", userId);
            } catch (Exception e) {
                log.error("刷新用户缓存失败，userId: {}", userId, e);
            }
        }

        return true;
    }

    /**
     * 从请求中获取JWT token
     * 支持从Header和Cookie中获取
     */
    private String getTokenFromRequest(HttpServletRequest request) {
        // 1. 从Authorization header获取
        String authHeader = request.getHeader("Authorization");
        if (StringUtils.isNotBlank(authHeader) && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }

        // 2. 从自定义header获取
        String tokenHeader = request.getHeader("X-Auth-Token");
        if (StringUtils.isNotBlank(tokenHeader)) {
            return tokenHeader;
        }

        // 3. 从Cookie获取
        jakarta.servlet.http.Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (jakarta.servlet.http.Cookie cookie : cookies) {
                if ("auth-token".equals(cookie.getName())) {
                    return cookie.getValue();
                }
            }
        }

        return null;
    }
}