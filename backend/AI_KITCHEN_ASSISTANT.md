# AI厨房助手使用说明

## 功能简介

AI厨房助手是一个基于阿里通义千问的智能烹饪问答助手，可以实时解答用户在烹饪过程中遇到的各种问题。

### 支持的问题类型

- **火候控制**：大火、中火、小火的使用时机和判断标准
- **食材处理**：清洗、切配、腌制等具体操作方法
- **刀工技巧**：切丝、切片、切丁等刀法指导
- **调味建议**：各种调料的用量比例和加入时机
- **烹饪疑问**：煎、炒、蒸、煮、炖等烹饪方法的注意事项

## 快速开始

### 1. 配置API密钥

在启动应用前，需要配置通义千问的API Key：

**方式一：环境变量（推荐）**
```bash
export DASHSCOPE_API_KEY=your-api-key-here
```

**方式二：修改配置文件**
编辑 `src/main/resources/application.yml`：
```yaml
spring:
  ai:
    dashscope:
      api-key: your-api-key-here  # 直接填写API Key
```

### 2. 获取API Key

访问阿里云DashScope控制台：https://dashscope.console.aliyun.com/

1. 登录/注册阿里云账号
2. 开通DashScope服务
3. 创建API Key
4. 复制API Key

### 3. 启动应用

```bash
cd 模板/springboot-init-master
./mvnw spring-boot:run
```

### 4. 访问API文档

启动后访问：http://localhost:8101/api/doc.html

在"AI厨房助手"分组中可以看到接口文档并在线测试。

## API接口说明

### POST /api/ai/kitchen/chat

**请求示例：**
```json
{
  "question": "炒青菜用大火还是小火？",
  "context": ""
}
```

**带上下文的请求示例：**
```json
{
  "question": "需要腌制多久？",
  "context": "我正在准备宫保鸡丁，现在要处理鸡肉"
}
```

**响应示例：**
```json
{
  "code": 0,
  "data": {
    "answer": "炒青菜应该用大火快炒...",
    "responseTime": 1250,
    "fromCache": false
  },
  "message": "ok"
}
```

## 功能特性

### 1. 智能缓存

相同问题会被缓存1小时，大幅提升响应速度：
- 首次提问：响应时间约1-3秒
- 缓存命中：响应时间＜100ms

### 2. 上下文理解

通过`context`字段提供当前烹饪场景，AI可以给出更精准的回答：

```json
{
  "question": "这个火候够吗？",
  "context": "我正在煎牛排，现在表面有点焦"
}
```

### 3. 专业回答

AI以专业中餐厨师的角色回答，提供：
- ✅ 简洁明确的操作建议
- ✅ 实用的判断标准
- ✅ 重要的注意事项

## 配置说明

### application.yml配置项

```yaml
spring:
  ai:
    dashscope:
      api-key: ${DASHSCOPE_API_KEY}  # API密钥
      chat:
        options:
          model: qwen-turbo            # 模型选择
          temperature: 0.8             # 创造性（0-1）
          max-tokens: 500              # 最大回答长度

ai:
  kitchen:
    cache-ttl: 3600                    # 缓存时长（秒）
    timeout: 15000                     # 超时时间（毫秒）
    rate-limit:
      per-minute: 3                    # 每分钟请求限制
      per-hour: 60                     # 每小时请求限制
```

### 模型选择

- **qwen-turbo**（默认）：速度快，适合实时对话
- **qwen-max**：效果更好，响应稍慢
- **qwen-plus**：平衡选择

## 运行测试

```bash
# 运行单元测试
./mvnw test -Dtest=AiKitchenAssistantServiceTest

# 运行所有测试
./mvnw test
```

## 常见问题

### Q1: 启动时报错 "api-key is required"
**A:** 请检查是否正确配置了`DASHSCOPE_API_KEY`环境变量。

### Q2: 调用接口返回超时
**A:** 检查网络连接，或增加`ai.kitchen.timeout`配置值。

### Q3: 缓存不生效
**A:** 确保Redis正常运行，检查`application.yml`中的Redis配置。

### Q4: API费用如何控制？
**A:**
- 缓存机制已减少重复调用
- 配置了限流（3次/分钟，60次/小时）
- 使用qwen-turbo模型成本较低

## 测试示例

### 使用curl测试

```bash
curl -X POST "http://localhost:8101/api/ai/kitchen/chat" \
  -H "Content-Type: application/json" \
  -d '{
    "question": "怎么切肉丝才能切得细？",
    "context": ""
  }'
```

### 使用Swagger测试

1. 访问：http://localhost:8101/api/doc.html
2. 找到"AI厨房助手"分组
3. 点击"AI厨房助手对话"接口
4. 点击"调试"按钮
5. 填写问题并发送

## 性能指标

- **首次调用响应时间**：1-3秒（取决于网络）
- **缓存命中响应时间**：＜100ms
- **缓存命中率**：预计40%+（常见问题）
- **并发支持**：3请求/用户/分钟

## 后续优化方向

- [ ] 添加用户限流（基于UserId）
- [ ] 支持流式响应（SSE）
- [ ] 添加常见问题预设答案库（降级方案）
- [ ] 支持多轮对话（会话管理）
- [ ] 添加敏感词过滤
- [ ] 集成语音输入输出（TTS/STT）

## 技术架构

```
Controller (AiKitchenAssistantController)
    ↓
Service (AiKitchenAssistantServiceImpl)
    ↓
├── Spring AI Alibaba (ChatClient)
├── Redis Cache (缓存层)
└── DashScope API (通义千问)
```

## 文件清单

```
src/main/java/com/yupi/springbootinit/
├── controller/
│   └── AiKitchenAssistantController.java    # REST API
├── service/
│   ├── AiKitchenAssistantService.java       # 接口
│   └── impl/
│       └── AiKitchenAssistantServiceImpl.java  # 实现
├── model/
│   ├── dto/ai/
│   │   ├── AiChatRequest.java               # 请求DTO
│   │   └── AiChatResponse.java              # 响应DTO
│   └── vo/
│       └── AiChatVO.java                    # 视图对象
└── config/
    └── AiKitchenConfig.java                 # 配置类

src/test/java/com/yupi/springbootinit/
└── service/
    └── AiKitchenAssistantServiceTest.java   # 单元测试
```

## 联系方式

如有问题，请提Issue或联系开发者。

---

**开发完成时间**：2025-10-01
**版本**：v1.0.0
