package com.yupi.springbootinit.service;

/**
 * 图片缓存服务接口
 *
 * @author cxw
 */
public interface ImageCacheService {

    /**
     * 获取缓存的图片URL
     * 返回代理URL而不是直接的COS URL
     *
     * @param coverKey COS图片key
     * @return 代理URL
     */
    String getCachedImageUrl(String coverKey);

    /**
     * 预热图片缓存
     * 提前将图片加载到缓存中
     *
     * @param coverKey COS图片key
     * @return 是否预热成功
     */
    boolean warmUpImageCache(String coverKey);

    /**
     * 清除图片缓存
     *
     * @param coverKey COS图片key
     * @return 是否清除成功
     */
    boolean evictImageCache(String coverKey);

    /**
     * 批量预热图片缓存
     *
     * @param coverKeys COS图片key列表
     * @return 成功预热的数量
     */
    int batchWarmUpImageCache(java.util.List<String> coverKeys);
}