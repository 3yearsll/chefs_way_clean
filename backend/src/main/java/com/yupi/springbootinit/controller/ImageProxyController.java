package com.yupi.springbootinit.controller;

import com.yupi.springbootinit.manager.CosManager;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import java.util.concurrent.TimeUnit;

/**
 * 图片代理控制器
 * 提供图片缓存代理服务，优化图片加载速度
 *
 * @author cxw
 */
@RestController
@RequestMapping("/image")
@Slf4j
public class ImageProxyController {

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

    /**
     * 图片代理接口
     * 先从Redis缓存获取，缓存未命中则从COS获取并缓存
     *
     * @param coverKey 图片的COS key
     * @return 图片数据
     */
    @GetMapping("/proxy/{coverKey:.+}")
    public ResponseEntity<byte[]> getImageProxy(@PathVariable String coverKey) {
        if (StringUtils.isBlank(coverKey)) {
            log.warn("图片key为空");
            return ResponseEntity.badRequest().build();
        }

        log.debug("请求图片代理，coverKey: {}", coverKey);

        try {
            // 1. 先从Redis缓存获取
            String cacheKey = IMAGE_CACHE_KEY + coverKey;
            byte[] cachedImage = (byte[]) redisTemplate.opsForValue().get(cacheKey);
            
            if (cachedImage != null) {
                log.debug("从Redis缓存获取图片成功，coverKey: {}", coverKey);
                return buildImageResponse(cachedImage, coverKey);
            }

            // 2. 缓存未命中，从COS获取
            log.debug("Redis缓存未命中，从COS获取图片，coverKey: {}", coverKey);
            byte[] imageData = cosManager.getObject(coverKey);
            
            if (imageData == null || imageData.length == 0) {
                log.warn("从COS获取图片失败或图片为空，coverKey: {}", coverKey);
                return ResponseEntity.notFound().build();
            }

            // 3. 存入Redis缓存
            try {
                redisTemplate.opsForValue().set(cacheKey, imageData, IMAGE_CACHE_EXPIRE_HOURS, TimeUnit.HOURS);
                log.debug("图片已缓存到Redis，coverKey: {}, 大小: {} bytes", coverKey, imageData.length);
            } catch (Exception e) {
                log.error("缓存图片到Redis失败，coverKey: {}", coverKey, e);
                // 缓存失败不影响图片返回
            }

            return buildImageResponse(imageData, coverKey);

        } catch (Exception e) {
            log.error("获取图片失败，coverKey: {}", coverKey, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * 构建图片响应
     *
     * @param imageData 图片数据
     * @param coverKey 图片key
     * @return 响应实体
     */
    private ResponseEntity<byte[]> buildImageResponse(byte[] imageData, String coverKey) {
        HttpHeaders headers = new HttpHeaders();
        
        // 根据文件扩展名设置Content-Type
        String contentType = getContentType(coverKey);
        headers.setContentType(MediaType.parseMediaType(contentType));
        
        // 设置缓存控制头
        headers.setCacheControl("max-age=86400, public"); // 24小时浏览器缓存
        headers.set("ETag", "\"" + coverKey.hashCode() + "\"");
        
        return ResponseEntity.ok()
                .headers(headers)
                .body(imageData);
    }

    /**
     * 根据文件扩展名获取Content-Type
     *
     * @param fileName 文件名
     * @return Content-Type
     */
    private String getContentType(String fileName) {
        if (StringUtils.isBlank(fileName)) {
            return "image/jpeg";
        }
        
        String lowerFileName = fileName.toLowerCase();
        if (lowerFileName.endsWith(".png")) {
            return "image/png";
        } else if (lowerFileName.endsWith(".gif")) {
            return "image/gif";
        } else if (lowerFileName.endsWith(".webp")) {
            return "image/webp";
        } else if (lowerFileName.endsWith(".bmp")) {
            return "image/bmp";
        } else {
            return "image/jpeg"; // 默认为jpeg
        }
    }

    /**
     * 清除指定图片的缓存
     *
     * @param coverKey 图片key
     * @return 清除结果
     */
    @DeleteMapping("/cache/{coverKey:.+}")
    public ResponseEntity<String> clearImageCache(@PathVariable String coverKey) {
        if (StringUtils.isBlank(coverKey)) {
            return ResponseEntity.badRequest().body("图片key不能为空");
        }

        try {
            String cacheKey = IMAGE_CACHE_KEY + coverKey;
            Boolean deleted = redisTemplate.delete(cacheKey);
            
            if (Boolean.TRUE.equals(deleted)) {
                log.info("清除图片缓存成功，coverKey: {}", coverKey);
                return ResponseEntity.ok("缓存清除成功");
            } else {
                log.info("图片缓存不存在或已过期，coverKey: {}", coverKey);
                return ResponseEntity.ok("缓存不存在或已过期");
            }
        } catch (Exception e) {
            log.error("清除图片缓存失败，coverKey: {}", coverKey, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("清除缓存失败: " + e.getMessage());
        }
    }

    /**
     * 获取图片缓存统计信息
     *
     * @return 缓存统计
     */
    @GetMapping("/cache/stats")
    public ResponseEntity<String> getImageCacheStats() {
        try {
            // 获取所有图片缓存key
            java.util.Set<String> keys = redisTemplate.keys(IMAGE_CACHE_KEY + "*");
            int cacheCount = keys != null ? keys.size() : 0;
            
            StringBuilder stats = new StringBuilder();
            stats.append("图片缓存统计信息:\n");
            stats.append("缓存数量: ").append(cacheCount).append("\n");
            stats.append("缓存过期时间: ").append(IMAGE_CACHE_EXPIRE_HOURS).append(" 小时\n");
            
            if (keys != null && !keys.isEmpty()) {
                stats.append("缓存示例:\n");
                keys.stream().limit(5).forEach(key -> {
                    try {
                        Long ttl = redisTemplate.getExpire(key, TimeUnit.SECONDS);
                        stats.append("- ").append(key).append(" (TTL: ").append(ttl).append("s)\n");
                    } catch (Exception e) {
                        stats.append("- ").append(key).append(" (TTL: 获取失败)\n");
                    }
                });
            }
            
            return ResponseEntity.ok(stats.toString());
        } catch (Exception e) {
            log.error("获取图片缓存统计失败", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("获取统计信息失败: " + e.getMessage());
        }
    }
}