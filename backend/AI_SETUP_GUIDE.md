# AI厨房助手 - 环境配置与启动指南

## ⚠️ 重要提示

**Spring AI Alibaba 需要 Java 17 或更高版本**

当前系统Java版本：**Java 1.8**
需要升级到：**Java 17+**

---

## 🔧 环境准备

### 1. 安装Java 17

**macOS（推荐使用SDKMAN）：**
```bash
# 安装SDKMAN
curl -s "https://get.sdkman.io" | bash
source "$HOME/.sdkman/bin/sdkman-init.sh"

# 安装Java 17
sdk install java 17.0.9-tem

# 设置为默认版本
sdk default java 17.0.9-tem

# 验证
java -version  # 应显示 java version "17.0.9"
```

**macOS（使用Homebrew）：**
```bash
brew install openjdk@17

# 设置环境变量（添加到 ~/.zshrc 或 ~/.bash_profile）
export PATH="/opt/homebrew/opt/openjdk@17/bin:$PATH"
export JAVA_HOME="/opt/homebrew/opt/openjdk@17"

source ~/.zshrc  # 或 source ~/.bash_profile

# 验证
java -version
```

**Windows：**
1. 访问 https://adoptium.net/
2. 下载 Temurin 17（LTS）
3. 安装并设置 JAVA_HOME 环境变量
4. 添加 `%JAVA_HOME%\bin` 到 PATH

**Linux：**
```bash
# Ubuntu/Debian
sudo apt update
sudo apt install openjdk-17-jdk

# CentOS/RHEL
sudo yum install java-17-openjdk-devel

# 验证
java -version
```

### 2. 获取通义千问API Key

1. 访问：https://dashscope.console.aliyun.com/
2. 登录/注册阿里云账号
3. 开通DashScope服务（有免费额度）
4. 创建API Key并复制

### 3. 配置API Key

**方式一：环境变量（推荐生产环境）**
```bash
# macOS/Linux（添加到 ~/.zshrc 或 ~/.bash_profile）
export DASHSCOPE_API_KEY="your-api-key-here"
source ~/.zshrc

# Windows（系统环境变量）
setx DASHSCOPE_API_KEY "your-api-key-here"
```

**方式二：配置文件（开发环境）**
编辑 `src/main/resources/application.yml`：
```yaml
spring:
  ai:
    dashscope:
      api-key: sk-xxxxxxxxxxxxxxxxxxxx  # 替换为你的API Key
```

### 4. 确保Redis运行

```bash
# 检查Redis状态
redis-cli ping
# 应返回: PONG

# 如果未启动Redis
# macOS (Homebrew)
brew services start redis

# Linux
sudo systemctl start redis

# Windows
# 下载并启动 Redis for Windows
```

---

## 🚀 启动应用

### 编译项目

```bash
cd 模板/springboot-init-master

# 清理并编译
./mvnw clean compile

# 应看到: BUILD SUCCESS
```

### 运行应用

```bash
./mvnw spring-boot:run
```

启动成功后，应看到：
```
Tomcat started on port(s): 8101 (http)
Started MainApplication in X.XXX seconds
```

---

## 📖 测试API

### 方式一：Swagger UI

访问：http://localhost:8101/api/doc.html

1. 找到 **AI厨房助手** 分组
2. 点击 **AI厨房助手对话** 接口
3. 点击 **调试** 按钮
4. 输入测试数据：
```json
{
  "question": "炒青菜用大火还是小火？",
  "context": ""
}
```
5. 点击 **发送** 查看结果

### 方式二：curl命令

```bash
curl -X POST "http://localhost:8101/api/ai/kitchen/chat" \
  -H "Content-Type: application/json" \
  -d '{
    "question": "怎么切肉丝才能切得细？",
    "context": ""
  }'
```

**期望响应：**
```json
{
  "code": 0,
  "data": {
    "answer": "切肉丝要切得细，关键在于三个技巧：1. 肉要半冻状态...",
    "responseTime": 1250,
    "fromCache": false
  },
  "message": "ok"
}
```

### 方式三：运行单元测试

```bash
./mvnw test -Dtest=AiKitchenAssistantServiceTest
```

---

## 📋 功能验证清单

完成以下测试以验证功能：

- [ ] 基础问答：提问"炒青菜用大火还是小火？"，返回合理答案
- [ ] 带上下文：提供context，AI能理解情境
- [ ] 缓存功能：重复相同问题，第二次fromCache为true
- [ ] 参数校验：空问题被拒绝，返回400错误
- [ ] 超长问题：501字问题被拒绝
- [ ] 响应时间：首次＜3秒，缓存命中＜100ms

---

## 🐛 常见问题

### Q1: 编译错误 "invalid target release: 17"
**原因：** 本地Java版本不是17
**解决：** 按上述步骤安装Java 17并验证 `java -version`

### Q2: 启动错误 "api-key is required"
**原因：** 未配置API Key
**解决：** 设置环境变量 `DASHSCOPE_API_KEY` 或修改 application.yml

### Q3: 调用接口返回超时
**原因：** 网络问题或API Key错误
**解决：**
1. 检查网络连接
2. 验证API Key是否正确
3. 检查阿里云账户额度

### Q4: Redis连接失败
**原因：** Redis未启动或配置错误
**解决：**
```bash
# 启动Redis
redis-server

# 或使用系统服务
brew services start redis  # macOS
sudo systemctl start redis  # Linux
```

### Q5: 端口8101被占用
**解决：** 修改 `application.yml` 中的 `server.port` 配置

---

## 📊 性能指标

**预期性能：**
- 首次响应时间：1-3秒
- 缓存命中响应：＜100ms
- 缓存命中率：≥40%（常见问题）
- 并发限制：3请求/分钟/用户

**费用估算（通义千问qwen-turbo）：**
- 约 ¥0.002/次调用
- 免费额度：100万tokens/月
- 缓存可减少60%+重复调用

---

## 📝 开发完成内容

✅ **已完成：**
1. Spring AI Alibaba集成配置
2. DTO模型（AiChatRequest/Response、AiChatVO）
3. 配置类（AiKitchenConfig）
4. Service层（AiKitchenAssistantService）
   - 通义千问API调用
   - Redis缓存
   - 参数校验
   - 异常处理
5. Controller层（AiKitchenAssistantController）
   - REST API接口
   - Swagger文档
6. 单元测试（AiKitchenAssistantServiceTest）
7. 完整使用文档

⏳ **待完成（需用户操作）：**
1. 安装Java 17
2. 配置DASHSCOPE_API_KEY
3. 启动应用并测试

---

## 🔍 API文档

### POST /api/ai/kitchen/chat

**功能：** AI厨房助手对话

**请求头：**
```
Content-Type: application/json
```

**请求体：**
| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| question | String | 是 | 用户问题，≤500字 |
| context | String | 否 | 上下文信息，如当前菜谱 |

**响应：**
```json
{
  "code": 0,
  "data": {
    "answer": "AI回答内容",
    "responseTime": 1250,
    "fromCache": false
  },
  "message": "ok"
}
```

**错误码：**
- 40000：参数错误（空问题或超长）
- 50000：系统错误（AI调用失败）

---

## 📞 支持

如有问题，请检查：
1. Java版本是否为17+
2. API Key是否正确配置
3. Redis是否正常运行
4. 网络连接是否正常
5. 查看完整日志：`./mvnw spring-boot:run`

---

**开发日期：** 2025-10-01
**版本：** v1.0.0
**技术栈：** Spring Boot 2.7.2 + Spring AI Alibaba 1.0.0.2 + 通义千问
