package com.yupi.springbootinit.config;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * 缓存配置类
 * 配置Redis和Caffeine多级缓存
 *
 * @author cxw
 */
@Configuration
@EnableCaching
public class CacheConfig {

    /**
     * Caffeine 本地缓存管理器（一级缓存）
     */
    @Bean("caffeineCacheManager")
    public CacheManager caffeineCacheManager() {
        CaffeineCacheManager cacheManager = new CaffeineCacheManager();
        
        // 设置默认的 Caffeine 配置
        cacheManager.setCaffeine(Caffeine.newBuilder()
                .maximumSize(1000)
                .expireAfterWrite(Duration.ofMinutes(5))
                .recordStats());
        
        // 设置缓存名称
        cacheManager.setCacheNames(Arrays.asList("recipeInfo", "recipeList", "userRecipeList"));
        
        return cacheManager;
    }

    /**
     * Redis 分布式缓存管理器（二级缓存）
     */
    @Bean("redisCacheManager")
    public CacheManager redisCacheManager(RedisConnectionFactory redisConnectionFactory) {
        // 默认缓存配置
        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(30));

        // 针对不同缓存设置不同的TTL
        Map<String, RedisCacheConfiguration> cacheConfigurations = new HashMap<>();
        
        // 食谱信息缓存 - 30分钟
        cacheConfigurations.put("recipeInfo", defaultConfig.entryTtl(Duration.ofMinutes(30)));
        
        // 食谱列表缓存 - 10分钟
        cacheConfigurations.put("recipeList", defaultConfig.entryTtl(Duration.ofMinutes(10)));
        
        // 用户食谱列表缓存 - 15分钟
        cacheConfigurations.put("userRecipeList", defaultConfig.entryTtl(Duration.ofMinutes(15)));

        return RedisCacheManager.builder(redisConnectionFactory)
                .cacheDefaults(defaultConfig)
                .withInitialCacheConfigurations(cacheConfigurations)
                .build();
    }

    /**
     * Redis Template 配置
     */
    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory redisConnectionFactory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(redisConnectionFactory);
        
        // 设置序列化器
        template.setKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(new GenericJackson2JsonRedisSerializer());
        template.setHashKeySerializer(new StringRedisSerializer());
        template.setHashValueSerializer(new GenericJackson2JsonRedisSerializer());
        
        template.afterPropertiesSet();
        return template;
    }

    /**
     * 多级缓存管理器（主缓存管理器）
     * 结合Caffeine（一级）和Redis（二级）缓存
     */
    @Bean
    @Primary
    public CacheManager multiLevelCacheManager() {
        return new MultiLevelCacheManager();
    }



    /**
     * 用户信息本地缓存
     * 缓存5分钟，最大1000个条目
     */
    @Bean("userInfoCache")
    public Cache<String, Object> userInfoCache() {
        return Caffeine.newBuilder()
                .maximumSize(1000)
                .expireAfterWrite(Duration.ofMinutes(5))
                .build();
    }

    /**
     * 菜谱信息本地缓存
     * 缓存10分钟，最大2000个条目
     */
    @Bean("recipeCache")
    public Cache<String, Object> recipeCache() {
        return Caffeine.newBuilder()
                .maximumSize(2000)
                .expireAfterWrite(Duration.ofMinutes(10))
                .build();
    }

    /**
     * 菜谱列表本地缓存
     * 缓存5分钟，最大500个条目
     */
    @Bean("recipeListCache")
    public Cache<String, Object> recipeListCache() {
        return Caffeine.newBuilder()
                .maximumSize(500)
                .expireAfterWrite(Duration.ofMinutes(5))
                .build();
    }

    /**
     * 食谱画廊本地缓存
     * 缓存10分钟，最大1000个条目
     */
    @Bean("recipeGalleryCache")
    public Cache<String, Object> recipeGalleryCache() {
        return Caffeine.newBuilder()
                .maximumSize(1000)
                .expireAfterWrite(Duration.ofMinutes(10))
                .build();
    }

    /**
     * 热门食谱本地缓存
     * 缓存30分钟，最大200个条目
     */
    @Bean("popularRecipesCache")
    public Cache<String, Object> popularRecipesCache() {
        return Caffeine.newBuilder()
                .maximumSize(200)
                .expireAfterWrite(Duration.ofMinutes(30))
                .build();
    }

    /**
     * 最新食谱本地缓存
     * 缓存5分钟，最大200个条目
     */
    @Bean("latestRecipesCache")
    public Cache<String, Object> latestRecipesCache() {
        return Caffeine.newBuilder()
                .maximumSize(200)
                .expireAfterWrite(Duration.ofMinutes(5))
                .build();
    }

    /**
     * 分类食谱本地缓存
     * 缓存15分钟，最大500个条目
     */
    @Bean("categoryRecipesCache")
    public Cache<String, Object> categoryRecipesCache() {
        return Caffeine.newBuilder()
                .maximumSize(500)
                .expireAfterWrite(Duration.ofMinutes(15))
                .build();
    }

    /**
     * 图片缓存（用于存储图片元数据，不是图片本身）
     * 缓存60分钟，最大5000个条目
     */
    @Bean("imageMetaCache")
    public Cache<String, Object> imageMetaCache() {
        return Caffeine.newBuilder()
                .maximumSize(5000)
                .expireAfterWrite(Duration.ofMinutes(60))
                .build();
    }
}