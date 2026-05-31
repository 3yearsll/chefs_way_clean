package com.yupi.springbootinit.service.impl;

import com.github.benmanes.caffeine.cache.Cache;
import com.yupi.springbootinit.model.entity.User;
import com.yupi.springbootinit.model.vo.LoginUserVO;
import com.yupi.springbootinit.service.UserCacheService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.concurrent.TimeUnit;

/**
 * 用户缓存服务实现类
 * 实现Redis + Caffeine多级缓存
 *
 * @author cxw
 */
@Service
@Slf4j
public class UserCacheServiceImpl implements UserCacheService {

    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    @Resource(name = "userInfoCache")
    private Cache<String, Object> userInfoCache;

    /**
     * Redis缓存key前缀
     */
    private static final String USER_INFO_KEY = "user:info:";
    private static final String USER_LOGIN_KEY = "user:login:";
    private static final String USER_TOKEN_KEY = "user:token:";

    /**
     * 缓存过期时间
     * 注意：必须与JWT token过期时间保持一致（application.yml中jwt.expiration）
     */
    private static final long REDIS_EXPIRE_DAYS = 30; // Redis缓存30天（与JWT token有效期一致）

    @Override
    public void cacheUserLogin(User user, String token) {
        Long userId = user.getId();
        
        try {
            // 1. 缓存用户基本信息到Redis（30天）
            String userInfoKey = USER_INFO_KEY + userId;
            redisTemplate.opsForValue().set(userInfoKey, user, REDIS_EXPIRE_DAYS, TimeUnit.DAYS);
            
            // 2. 缓存登录状态到Redis（30天）
            String loginKey = USER_LOGIN_KEY + userId;
            redisTemplate.opsForValue().set(loginKey, "1", REDIS_EXPIRE_DAYS, TimeUnit.DAYS);
            
            // 3. 缓存token到Redis（30天）
            String tokenKey = USER_TOKEN_KEY + userId;
            redisTemplate.opsForValue().set(tokenKey, token, REDIS_EXPIRE_DAYS, TimeUnit.DAYS);
            
            // 4. 缓存用户信息到本地缓存（5分钟）
            String localKey = "user_info_" + userId;
            userInfoCache.put(localKey, user);
            
            log.info("用户登录信息缓存成功，userId: {}", userId);
        } catch (Exception e) {
            log.error("缓存用户登录信息失败，userId: {}", userId, e);
        }
    }

    @Override
    public User getUserFromCache(Long userId) {
        if (userId == null) {
            return null;
        }
        
        try {
            // 1. 先从本地缓存获取
            String localKey = "user_info_" + userId;
            User user = (User) userInfoCache.getIfPresent(localKey);
            if (user != null) {
                log.debug("从本地缓存获取用户信息成功，userId: {}", userId);
                return user;
            }
            
            // 2. 本地缓存未命中，从Redis获取
            String redisKey = USER_INFO_KEY + userId;
            user = (User) redisTemplate.opsForValue().get(redisKey);
            if (user != null) {
                // 写入本地缓存
                userInfoCache.put(localKey, user);
                log.debug("从Redis缓存获取用户信息成功，userId: {}", userId);
                return user;
            }
            
            log.debug("缓存中未找到用户信息，userId: {}", userId);
            return null;
        } catch (Exception e) {
            log.error("从缓存获取用户信息失败，userId: {}", userId, e);
            return null;
        }
    }

    @Override
    public LoginUserVO getLoginUserFromCache(Long userId) {
        User user = getUserFromCache(userId);
        if (user == null) {
            return null;
        }
        
        LoginUserVO loginUserVO = new LoginUserVO();
        BeanUtils.copyProperties(user, loginUserVO);
        return loginUserVO;
    }

    @Override
    public void evictUserCache(Long userId) {
        if (userId == null) {
            return;
        }
        
        try {
            // 1. 清除本地缓存
            String localKey = "user_info_" + userId;
            userInfoCache.invalidate(localKey);
            
            // 2. 清除Redis缓存
            String userInfoKey = USER_INFO_KEY + userId;
            String loginKey = USER_LOGIN_KEY + userId;
            String tokenKey = USER_TOKEN_KEY + userId;
            
            redisTemplate.delete(userInfoKey);
            redisTemplate.delete(loginKey);
            redisTemplate.delete(tokenKey);
            
            log.info("清除用户缓存成功，userId: {}", userId);
        } catch (Exception e) {
            log.error("清除用户缓存失败，userId: {}", userId, e);
        }
    }

    @Override
    public void refreshUserCache(User user) {
        if (user == null || user.getId() == null) {
            return;
        }
        
        Long userId = user.getId();
        
        try {
            // 1. 更新Redis缓存
            String userInfoKey = USER_INFO_KEY + userId;
            redisTemplate.opsForValue().set(userInfoKey, user, REDIS_EXPIRE_DAYS, TimeUnit.DAYS);
            
            // 2. 更新本地缓存
            String localKey = "user_info_" + userId;
            userInfoCache.put(localKey, user);
            
            log.info("刷新用户缓存成功，userId: {}", userId);
        } catch (Exception e) {
            log.error("刷新用户缓存失败，userId: {}", userId, e);
        }
    }

    @Override
    public boolean isUserLoggedIn(Long userId) {
        if (userId == null) {
            return false;
        }
        
        try {
            String loginKey = USER_LOGIN_KEY + userId;
            String loginStatus = (String) redisTemplate.opsForValue().get(loginKey);
            return "1".equals(loginStatus);
        } catch (Exception e) {
            log.error("检查用户登录状态失败，userId: {}", userId, e);
            return false;
        }
    }

    @Override
    public void userLogout(Long userId) {
        if (userId == null) {
            return;
        }
        
        evictUserCache(userId);
        log.info("用户登出，清除缓存成功，userId: {}", userId);
    }
}