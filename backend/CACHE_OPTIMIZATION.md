# 缓存优化实现文档

## 概述

本项目实现了基于Redis + Caffeine的多级缓存架构，用于优化用户登录和菜谱查询性能。

## 架构设计

### 多级缓存架构
```
用户请求 → Caffeine本地缓存 → Redis分布式缓存 → 数据库
```

### 缓存层级说明
1. **Caffeine本地缓存**：JVM内存缓存，响应速度最快
2. **Redis分布式缓存**：网络缓存，支持集群共享
3. **数据库**：持久化存储，最后的数据源

## 功能特性

### 1. 用户登录缓存优化
- **功能**：30天免登陆
- **实现**：JWT Token + Redis存储
- **缓存策略**：
  - Redis过期时间：30天
  - Caffeine过期时间：10分钟
  - 自动刷新机制

### 2. 菜谱查询缓存优化
- **功能**：多级缓存查询
- **缓存类型**：
  - 菜谱基本信息缓存
  - 菜谱详情缓存
  - 菜谱列表缓存
  - 用户菜谱缓存

## 技术实现

### 核心组件

#### 1. 缓存配置 (CacheConfig.java)
```java
@Bean("recipeCache")
public Cache<String, Object> recipeCache() {
    return Caffeine.newBuilder()
            .maximumSize(5000)
            .expireAfterWrite(5, TimeUnit.MINUTES)
            .recordStats()
            .build();
}
```

#### 2. 缓存服务接口 (RecipeCacheService.java)
- `cacheRecipeInfo()` - 缓存菜谱信息
- `getRecipeInfoFromCache()` - 从缓存获取菜谱
- `evictRecipeCache()` - 清除菜谱缓存
- `warmUpRecipeCache()` - 预热缓存

#### 3. 缓存服务实现 (RecipeCacheServiceImpl.java)
- 实现多级缓存逻辑
- 缓存一致性保证
- 异常处理和降级

### 缓存策略

#### 缓存键设计
```
用户信息：user:token:{userId}
菜谱信息：recipe:info:{recipeId}
菜谱详情：recipe:detail:{recipeId}
菜谱列表：recipe:list:{cacheKey}
用户菜谱：recipe:user:{userId}:{page}:{size}
```

#### 过期时间设置
| 缓存类型 | Caffeine | Redis |
|---------|----------|-------|
| 用户Token | 10分钟 | 30天 |
| 菜谱信息 | 5分钟 | 2小时 |
| 菜谱详情 | 5分钟 | 4小时 |
| 菜谱列表 | 3分钟 | 1小时 |

### 缓存失效策略

#### 1. 主动失效
- 创建菜谱：清除列表缓存
- 更新菜谱：清除相关缓存并重新缓存
- 删除菜谱：清除所有相关缓存

#### 2. 被动失效
- 基于时间的自动过期
- 基于容量的LRU驱逐

## 性能优化效果

### 预期性能提升
- **菜谱查询**：响应时间减少95%
- **列表查询**：响应时间减少90%
- **用户验证**：响应时间减少98%

### 缓存命中率目标
- 菜谱信息缓存：> 80%
- 菜谱列表缓存：> 70%
- 用户Token缓存：> 95%

## 监控和管理

### 1. 缓存统计接口
```http
GET /cache/test/stats
```
返回缓存命中率、大小等统计信息

### 2. 性能测试接口
```http
GET /cache/test/recipe/performance/{recipeId}
POST /cache/test/recipe/list/performance
```

### 3. 缓存管理接口
```http
DELETE /cache/test/recipe/{recipeId}     # 清除指定菜谱缓存
DELETE /cache/test/user/{userId}/recipes # 清除用户菜谱缓存
DELETE /cache/test/all                   # 清除所有缓存
POST /cache/test/warmup                  # 预热缓存
```

### 4. 缓存监控工具
- `CacheMonitorUtil` - 缓存监控工具类
- 自动健康检查
- 性能建议生成

## 使用指南

### 1. 开发环境配置
```yaml
spring:
  redis:
    host: localhost
    port: 6379
    database: 0
    timeout: 2000ms
```

### 2. 生产环境配置
```yaml
spring:
  redis:
    cluster:
      nodes:
        - redis-node1:6379
        - redis-node2:6379
        - redis-node3:6379
    timeout: 2000ms
    lettuce:
      pool:
        max-active: 20
        max-idle: 10
        min-idle: 5
```

### 3. 缓存使用示例
```java
// 查询菜谱（自动使用缓存）
Recipe recipe = recipeService.getById(recipeId);

// 查询菜谱列表（带缓存）
Page<RecipeVO> recipes = recipeService.getRecipeVOPageWithCache(queryRequest);

// 手动缓存操作
recipeCacheService.cacheRecipeInfo(recipe);
recipeCacheService.evictRecipeCache(recipeId);
```

## 最佳实践

### 1. 缓存设计原则
- **读多写少**：适合缓存的数据特征
- **热点数据**：优先缓存访问频繁的数据
- **数据一致性**：及时更新和失效缓存

### 2. 性能优化建议
- 合理设置缓存大小和过期时间
- 监控缓存命中率和性能指标
- 定期清理无效缓存键
- 使用缓存预热提升首次访问性能

### 3. 故障处理
- 缓存降级：缓存不可用时直接查询数据库
- 异常处理：缓存操作异常不影响业务逻辑
- 监控告警：缓存性能异常时及时通知

## 扩展计划

### 1. 功能扩展
- [ ] 缓存预热策略优化
- [ ] 分布式缓存一致性
- [ ] 缓存穿透防护
- [ ] 缓存雪崩防护

### 2. 性能优化
- [ ] 缓存压缩
- [ ] 异步缓存更新
- [ ] 智能缓存策略
- [ ] 缓存分片

### 3. 监控增强
- [ ] 实时性能监控
- [ ] 缓存使用分析
- [ ] 自动优化建议
- [ ] 告警机制

## 总结

通过实现Redis + Caffeine多级缓存架构，项目在用户体验和系统性能方面都得到了显著提升。缓存系统具备良好的扩展性和可维护性，为后续功能开发奠定了坚实基础。