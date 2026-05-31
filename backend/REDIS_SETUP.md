# Redis 安装和配置指南

## 快速启动Redis（用于测试）

### 方法1: 使用Docker（推荐）
```bash
# 启动Redis容器（无密码）
docker run -d --name redis-test -p 6379:6379 redis:latest

# 或者启动带密码的Redis
docker run -d --name redis-test -p 6379:6379 redis:latest redis-server --requirepass 123456
```

### 方法2: 使用Homebrew（macOS）
```bash
# 安装Redis
brew install redis

# 启动Redis服务
brew services start redis

# 或者临时启动
redis-server
```

### 方法3: 直接下载Redis
```bash
# 下载并启动Redis
wget http://download.redis.io/redis-stable.tar.gz
tar xvzf redis-stable.tar.gz
cd redis-stable
make
./src/redis-server
```

## 配置说明

### 无密码Redis配置（推荐用于开发环境）
```yaml
spring:
  redis:
    database: 1
    host: localhost
    port: 6379
    timeout: 5000
    # password: 123456  # 注释掉密码配置
```

### 有密码Redis配置
```yaml
spring:
  redis:
    database: 1
    host: localhost
    port: 6379
    timeout: 5000
    password: 123456  # 取消注释并设置密码
```

## 验证Redis连接

### 使用Redis CLI测试
```bash
# 连接Redis
redis-cli

# 测试连接
127.0.0.1:6379> ping
PONG

# 设置测试数据
127.0.0.1:6379> set test "hello"
OK

# 获取测试数据
127.0.0.1:6379> get test
"hello"
```

### 使用应用程序测试
启动Spring Boot应用后，访问缓存测试接口：
```
GET /api/cache/test/performance/1
```

## 常见问题解决

### 1. 连接被拒绝
- 确保Redis服务已启动
- 检查端口6379是否被占用
- 确认防火墙设置

### 2. 认证失败
- 检查密码配置是否正确
- 确认Redis是否设置了密码

### 3. 超时错误
- 增加timeout配置值
- 检查网络连接

## 生产环境建议

1. **安全配置**
   - 设置强密码
   - 配置防火墙规则
   - 禁用危险命令

2. **性能优化**
   - 调整内存配置
   - 启用持久化
   - 配置集群模式

3. **监控告警**
   - 监控内存使用
   - 监控连接数
   - 设置性能告警