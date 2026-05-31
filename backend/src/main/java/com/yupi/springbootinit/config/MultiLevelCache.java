package com.yupi.springbootinit.config;

import com.github.benmanes.caffeine.cache.Cache;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;

import java.time.Duration;
import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;

/**
 * 多级缓存实现
 * 一级缓存：Caffeine (本地缓存)
 * 二级缓存：Redis (分布式缓存)
 * 
 * @author cxw
 */
@Slf4j
public class MultiLevelCache implements org.springframework.cache.Cache {

    private final String name;
    private final Cache<Object, Object> caffeineCache;
    private final RedisTemplate<String, Object> redisTemplate;
    private final Duration redisTtl;

    public MultiLevelCache(String name, Cache<Object, Object> caffeineCache, 
                          RedisTemplate<String, Object> redisTemplate, Duration redisTtl) {
        this.name = name;
        this.caffeineCache = caffeineCache;
        this.redisTemplate = redisTemplate;
        this.redisTtl = redisTtl;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public Object getNativeCache() {
        return caffeineCache;
    }

    @Override
    public ValueWrapper get(Object key) {
        String cacheKey = buildCacheKey(key);
        
        // 1. 先从 Caffeine 本地缓存获取
        Object value = caffeineCache.getIfPresent(key);
        if (value != null) {
            log.debug("从 Caffeine 缓存命中: {}", cacheKey);
            return new SimpleValueWrapper(value);
        }

        // 2. 从 Redis 分布式缓存获取
        try {
            value = redisTemplate.opsForValue().get(cacheKey);
            if (value != null) {
                log.debug("从 Redis 缓存命中: {}", cacheKey);
                // 回写到 Caffeine 缓存
                caffeineCache.put(key, value);
                return new SimpleValueWrapper(value);
            }
        } catch (Exception e) {
            log.warn("Redis 缓存获取失败: {}", cacheKey, e);
        }

        log.debug("缓存未命中: {}", cacheKey);
        return null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T get(Object key, Class<T> type) {
        ValueWrapper wrapper = get(key);
        return wrapper != null ? (T) wrapper.get() : null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T get(Object key, Callable<T> valueLoader) {
        ValueWrapper wrapper = get(key);
        if (wrapper != null) {
            return (T) wrapper.get();
        }

        try {
            T value = valueLoader.call();
            put(key, value);
            return value;
        } catch (Exception e) {
            throw new RuntimeException("缓存值加载失败", e);
        }
    }

    @Override
    public void put(Object key, Object value) {
        String cacheKey = buildCacheKey(key);
        
        // 1. 存储到 Caffeine 本地缓存
        caffeineCache.put(key, value);
        
        // 2. 存储到 Redis 分布式缓存
        try {
            redisTemplate.opsForValue().set(cacheKey, value, redisTtl.toMillis(), TimeUnit.MILLISECONDS);
            log.debug("缓存已存储: {}", cacheKey);
        } catch (Exception e) {
            log.warn("Redis 缓存存储失败: {}", cacheKey, e);
        }
    }

    @Override
    public ValueWrapper putIfAbsent(Object key, Object value) {
        ValueWrapper existingValue = get(key);
        if (existingValue == null) {
            put(key, value);
            return null;
        }
        return existingValue;
    }

    @Override
    public void evict(Object key) {
        String cacheKey = buildCacheKey(key);
        
        // 1. 从 Caffeine 缓存中移除
        caffeineCache.invalidate(key);
        
        // 2. 从 Redis 缓存中移除
        try {
            redisTemplate.delete(cacheKey);
            log.debug("缓存已清除: {}", cacheKey);
        } catch (Exception e) {
            log.warn("Redis 缓存清除失败: {}", cacheKey, e);
        }
    }

    @Override
    public void clear() {
        // 1. 清空 Caffeine 缓存
        caffeineCache.invalidateAll();
        
        // 2. 清空 Redis 中相关的缓存
        try {
            String pattern = name + ":*";
            redisTemplate.delete(redisTemplate.keys(pattern));
            log.debug("缓存已全部清除: {}", name);
        } catch (Exception e) {
            log.warn("Redis 缓存全部清除失败: {}", name, e);
        }
    }

    private String buildCacheKey(Object key) {
        return name + ":" + key.toString();
    }

    /**
     * 简单的值包装器
     */
    private static class SimpleValueWrapper implements ValueWrapper {
        private final Object value;

        public SimpleValueWrapper(Object value) {
            this.value = value;
        }

        @Override
        public Object get() {
            return value;
        }
    }
}