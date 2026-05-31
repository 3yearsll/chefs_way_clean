package com.yupi.springbootinit.service.impl;

import com.yupi.springbootinit.manager.CosManager;
import com.yupi.springbootinit.service.ImageCacheService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 图片缓存服务实现类
 *
 * @author cxw
 */
@Service
@Slf4j
public class ImageCacheServiceImpl implements ImageCacheService {

    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    @Resource
    private CosManager cosManager;

    /**
     * 图片缓存key前缀
     */
    private static final String IMAGE_CACHE_KEY = "image:";
    
    /**
     * 图片缓存过期时间（24小时）
     */
    private static final long IMAGE_CACHE_EXPIRE_HOURS = 24;

    @Override
    public String getCachedImageUrl(String coverKey) {
        if (StringUtils.isBlank(coverKey)) {
            return null;
        }
        
        // 返回代理URL而不是直接的COS URL
        return "/api/image/proxy/" + coverKey;
    }

    @Override
    public boolean warmUpImageCache(String coverKey) {
        if (StringUtils.isBlank(coverKey)) {
            return false;
        }

        try {
            String cacheKey = IMAGE_CACHE_KEY + coverKey;
            
            // 检查缓存是否已存在
            if (redisTemplate.hasKey(cacheKey)) {
                log.debug("图片缓存已存在，无需预热，coverKey: {}", coverKey);
                return true;
            }

            // 从COS获取图片数据
            byte[] imageData = cosManager.getObject(coverKey);
            if (imageData == null || imageData.length == 0) {
                log.warn("预热失败：从COS获取图片为空，coverKey: {}", coverKey);
                return false;
            }

            // 存入缓存
            redisTemplate.opsForValue().set(cacheKey, imageData, IMAGE_CACHE_EXPIRE_HOURS, TimeUnit.HOURS);
            log.info("图片缓存预热成功，coverKey: {}, 大小: {} bytes", coverKey, imageData.length);
            return true;

        } catch (Exception e) {
            log.error("图片缓存预热失败，coverKey: {}", coverKey, e);
            return false;
        }
    }

    @Override
    public boolean evictImageCache(String coverKey) {
        if (StringUtils.isBlank(coverKey)) {
            return false;
        }

        try {
            String cacheKey = IMAGE_CACHE_KEY + coverKey;
            Boolean deleted = redisTemplate.delete(cacheKey);
            
            if (Boolean.TRUE.equals(deleted)) {
                log.info("清除图片缓存成功，coverKey: {}", coverKey);
                return true;
            } else {
                log.debug("图片缓存不存在或已过期，coverKey: {}", coverKey);
                return false;
            }
        } catch (Exception e) {
            log.error("清除图片缓存失败，coverKey: {}", coverKey, e);
            return false;
        }
    }

    @Override
    public int batchWarmUpImageCache(List<String> coverKeys) {
        if (coverKeys == null || coverKeys.isEmpty()) {
            return 0;
        }

        AtomicInteger successCount = new AtomicInteger(0);
        
        // 使用异步方式批量预热，提高效率
        List<CompletableFuture<Void>> futures = coverKeys.stream()
                .filter(StringUtils::isNotBlank)
                .map(coverKey -> CompletableFuture.runAsync(() -> {
                    if (warmUpImageCache(coverKey)) {
                        successCount.incrementAndGet();
                    }
                }))
                .collect(java.util.stream.Collectors.toList());

        // 等待所有预热任务完成
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

        int total = coverKeys.size();
        int success = successCount.get();
        log.info("批量预热图片缓存完成，总数: {}, 成功: {}, 失败: {}", total, success, total - success);
        
        return success;
    }
}