package com.yupi.springbootinit.service;

import com.yupi.springbootinit.model.entity.User;
import com.yupi.springbootinit.model.vo.LoginUserVO;

/**
 * 用户缓存服务接口
 *
 * @author cxw
 */
public interface UserCacheService {

    /**
     * 缓存用户登录信息（30天）
     *
     * @param user 用户信息
     * @param token JWT token
     */
    void cacheUserLogin(User user, String token);

    /**
     * 从缓存获取用户信息
     *
     * @param userId 用户ID
     * @return 用户信息
     */
    User getUserFromCache(Long userId);

    /**
     * 从缓存获取登录用户信息
     *
     * @param userId 用户ID
     * @return 登录用户信息
     */
    LoginUserVO getLoginUserFromCache(Long userId);

    /**
     * 清除用户缓存
     *
     * @param userId 用户ID
     */
    void evictUserCache(Long userId);

    /**
     * 刷新用户缓存
     *
     * @param user 用户信息
     */
    void refreshUserCache(User user);

    /**
     * 检查用户是否已登录
     *
     * @param userId 用户ID
     * @return 是否已登录
     */
    boolean isUserLoggedIn(Long userId);

    /**
     * 用户登出，清除所有相关缓存
     *
     * @param userId 用户ID
     */
    void userLogout(Long userId);
}