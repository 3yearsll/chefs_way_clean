package com.yupi.springbootinit.service;

import com.yupi.springbootinit.model.entity.User;
import com.yupi.springbootinit.model.vo.LoginUserVO;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import jakarta.annotation.Resource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 用户缓存服务测试
 *
 * @author cxw
 */
@SpringBootTest
public class UserCacheServiceTest {

    @Resource
    private UserCacheService userCacheService;

    @Resource
    private UserService userService;

    @Test
    public void testCacheUserLogin() {
        // 创建测试用户
        User testUser = new User();
        testUser.setId(1L);
        testUser.setUserName("testUser");
        testUser.setUserRole("user");
        
        String testToken = "test-jwt-token";
        
        // 测试缓存用户登录信息
        userCacheService.cacheUserLogin(testUser, testToken);
        
        // 验证缓存是否成功
        User cachedUser = userCacheService.getUserFromCache(1L);
        assertNotNull(cachedUser);
        assertEquals("testUser", cachedUser.getUserName());
        
        // 验证登录状态
        assertTrue(userCacheService.isUserLoggedIn(1L));
        
        // 清理测试数据
        userCacheService.evictUserCache(1L);
    }

    @Test
    public void testGetUserFromCache() {
        // 测试缓存未命中的情况
        User user = userCacheService.getUserFromCache(999L);
        assertNull(user);
        
        // 测试缓存命中的情况
        User testUser = new User();
        testUser.setId(2L);
        testUser.setUserName("testUser2");
        testUser.setUserRole("user");
        
        userCacheService.refreshUserCache(testUser);
        
        User cachedUser = userCacheService.getUserFromCache(2L);
        assertNotNull(cachedUser);
        assertEquals("testUser2", cachedUser.getUserName());
        
        // 清理测试数据
        userCacheService.evictUserCache(2L);
    }

    @Test
    public void testGetLoginUserFromCache() {
        // 创建测试用户
        User testUser = new User();
        testUser.setId(3L);
        testUser.setUserName("testUser3");
        testUser.setUserRole("admin");
        
        userCacheService.refreshUserCache(testUser);
        
        // 测试获取登录用户VO
        LoginUserVO loginUserVO = userCacheService.getLoginUserFromCache(3L);
        assertNotNull(loginUserVO);
        assertEquals("testUser3", loginUserVO.getUserName());
        assertEquals("admin", loginUserVO.getUserRole());
        
        // 清理测试数据
        userCacheService.evictUserCache(3L);
    }

    @Test
    public void testEvictUserCache() {
        // 创建测试用户并缓存
        User testUser = new User();
        testUser.setId(4L);
        testUser.setUserName("testUser4");
        testUser.setUserRole("user");
        
        userCacheService.refreshUserCache(testUser);
        
        // 验证缓存存在
        User cachedUser = userCacheService.getUserFromCache(4L);
        assertNotNull(cachedUser);
        
        // 清除缓存
        userCacheService.evictUserCache(4L);
        
        // 验证缓存已清除
        User clearedUser = userCacheService.getUserFromCache(4L);
        assertNull(clearedUser);
        
        // 验证登录状态已清除
        assertFalse(userCacheService.isUserLoggedIn(4L));
    }

    @Test
    public void testUserLogout() {
        // 创建测试用户并模拟登录
        User testUser = new User();
        testUser.setId(5L);
        testUser.setUserName("testUser5");
        testUser.setUserRole("user");
        
        String testToken = "test-jwt-token-5";
        userCacheService.cacheUserLogin(testUser, testToken);
        
        // 验证登录状态
        assertTrue(userCacheService.isUserLoggedIn(5L));
        
        // 用户登出
        userCacheService.userLogout(5L);
        
        // 验证登出后状态
        assertFalse(userCacheService.isUserLoggedIn(5L));
        assertNull(userCacheService.getUserFromCache(5L));
    }
}