package com.yupi.springbootinit.config;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import jakarta.annotation.Resource;
import java.time.Duration;
import java.util.Collection;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * 多级缓存管理器
 * 实现 Caffeine(本地) + Redis(分布式) 的多级缓存
 * 
 * @author cxw
 */
@Slf4j
public class MultiLevelCacheManager implements CacheManager {

    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    private final ConcurrentMap<String, MultiLevelCache> cacheMap = new ConcurrentHashMap<>();

    @Override
    public org.springframework.cache.Cache getCache(String name) {
        return cacheMap.computeIfAbsent(name, this::createCache);
    }

    @Override
    public Collection<String> getCacheNames() {
        return cacheMap.keySet();
    }

    private MultiLevelCache createCache(String name) {
        // 根据缓存名称设置不同的配置
        CacheConfig config = getCacheConfig(name);
        
        // 创建 Caffeine 本地缓存
        Cache<Object, Object> caffeineCache = Caffeine.newBuilder()
                .maximumSize(config.getMaxSize())
                .expireAfterWrite(config.getLocalTtl())
                .recordStats()
                .build();

        return new MultiLevelCache(name, caffeineCache, redisTemplate, config.getRedisTtl());
    }

    private CacheConfig getCacheConfig(String cacheName) {
        switch (cacheName) {
            case "recipeInfo":
                return new CacheConfig(1000, Duration.ofMinutes(5), Duration.ofMinutes(30));
            case "recipeList":
                return new CacheConfig(500, Duration.ofMinutes(3), Duration.ofMinutes(10));
            case "userRecipeList":
                return new CacheConfig(800, Duration.ofMinutes(5), Duration.ofMinutes(15));
            default:
                return new CacheConfig(1000, Duration.ofMinutes(5), Duration.ofMinutes(30));
        }
    }

    /**
     * 缓存配置类
     */
    private static class CacheConfig {
        private final long maxSize;
        private final Duration localTtl;
        private final Duration redisTtl;

        public CacheConfig(long maxSize, Duration localTtl, Duration redisTtl) {
            this.maxSize = maxSize;
            this.localTtl = localTtl;
            this.redisTtl = redisTtl;
        }

        public long getMaxSize() { return maxSize; }
        public Duration getLocalTtl() { return localTtl; }
        public Duration getRedisTtl() { return redisTtl; }
    }
}