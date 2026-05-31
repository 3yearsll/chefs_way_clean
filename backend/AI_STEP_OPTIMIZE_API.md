# AI菜谱步骤优化功能

## 功能简介

AI菜谱步骤优化功能可以智能分析多道菜的烹饪步骤，重新排列优化执行顺序，通过并行化处理来节省总体烹饪时间。

### 典型场景
- 需要同时准备多道菜时
- 想要提高做饭效率
- 合理利用等待时间（如煮饭、炖汤）

## API接口

### 请求地址
```
POST /api/ai/kitchen/optimize-steps
```

### 请求参数

```json
{
  "recipeGroups": [
    {
      "recipeId": "1001",
      "recipeName": "煮鸡蛋",
      "steps": [
        {
          "id": "10011",
          "recipeId": "1001",
          "title": "洗鸡蛋",
          "note": "将鸡蛋洗净",
          "orderIndex": 0,
          "estMinutes": 2,
          "parallelizable": 1
        },
        {
          "id": "10012",
          "recipeId": "1001",
          "title": "煮鸡蛋",
          "note": "冷水下锅，煮沸后转中火煮8分钟",
          "orderIndex": 1,
          "estMinutes": 12,
          "parallelizable": 0
        }
      ]
    },
    {
      "recipeId": "1002",
      "recipeName": "蛋炒饭",
      "steps": [
        {
          "id": "10021",
          "recipeId": "1002",
          "title": "准备食材",
          "note": "打散鸡蛋，切配葱花等配菜",
          "orderIndex": 0,
          "estMinutes": 3,
          "parallelizable": 1
        }
      ]
    }
  ],
  "parallelLimit": 2,
  "optimizeTarget": "time"
}
```

#### 字段说明

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| recipeGroups | Array | 是 | 菜谱步骤组列表（最多5个菜谱） |
| recipeGroups[].recipeId | String | 是 | 菜谱ID |
| recipeGroups[].recipeName | String | 是 | 菜谱名称 |
| recipeGroups[].steps | Array | 是 | 该菜谱的所有步骤 |
| steps[].id | String | 是 | 步骤ID |
| steps[].title | String | 是 | 步骤标题 |
| steps[].note | String | 是 | 步骤说明 |
| steps[].estMinutes | Integer | 是 | 预计耗时（分钟） |
| steps[].parallelizable | Integer | 是 | 是否可并行（0=否，1=是） |
| parallelLimit | Integer | 否 | 并行限制（如灶台数量，默认2） |
| optimizeTarget | String | 否 | 优化目标（time=时间优化，默认time） |

### 响应结果

```json
{
  "code": 0,
  "data": {
    "optimizedSteps": [
      {
        "stepId": "10011",
        "recipeId": "1001",
        "recipeName": "煮鸡蛋",
        "title": "洗鸡蛋",
        "note": "将鸡蛋洗净",
        "estMinutes": 2,
        "optimizedOrder": 0,
        "startMinute": 0,
        "endMinute": 2,
        "parallelGroup": 0,
        "canParallel": true,
        "dependencies": []
      },
      {
        "stepId": "10021",
        "recipeId": "1002",
        "recipeName": "蛋炒饭",
        "title": "准备食材",
        "note": "打散鸡蛋，切配葱花等配菜",
        "estMinutes": 3,
        "optimizedOrder": 1,
        "startMinute": 0,
        "endMinute": 3,
        "parallelGroup": 0,
        "canParallel": true,
        "dependencies": []
      }
    ],
    "originalTotalMinutes": 27,
    "optimizedTotalMinutes": 16,
    "savedMinutes": 9,
    "suggestion": "合理利用并行步骤，减少等待时间。先开始耗时长的煮鸡蛋，在煮的过程中完成蛋炒饭的准备和烹饪。",
    "responseTime": 9033
  },
  "message": "ok"
}
```

#### 响应字段说明

| 字段 | 类型 | 说明 |
|------|------|------|
| optimizedSteps | Array | 优化后的步骤列表（按执行顺序排列） |
| optimizedSteps[].stepId | String | 原始步骤ID |
| optimizedSteps[].optimizedOrder | Integer | 优化后的执行顺序（从0开始） |
| optimizedSteps[].startMinute | Integer | 开始时间（相对于整体开始，分钟） |
| optimizedSteps[].endMinute | Integer | 结束时间（相对于整体开始，分钟） |
| optimizedSteps[].parallelGroup | Integer | 并行组ID（相同组的可并行） |
| optimizedSteps[].canParallel | Boolean | 是否可以并行 |
| optimizedSteps[].dependencies | Array | 依赖的步骤ID列表 |
| originalTotalMinutes | Integer | 原始总耗时（分钟） |
| optimizedTotalMinutes | Integer | 优化后总耗时（分钟） |
| savedMinutes | Integer | 节省的时间（分钟） |
| suggestion | String | AI优化建议说明 |
| responseTime | Long | AI处理耗时（毫秒） |

## 使用示例

### cURL

```bash
curl -X POST http://localhost:8101/api/ai/kitchen/optimize-steps \
  -H "Content-Type: application/json" \
  -d '{
    "recipeGroups": [
      {
        "recipeId": "1001",
        "recipeName": "煮鸡蛋",
        "steps": [
          {
            "id": "10011",
            "recipeId": "1001",
            "title": "洗鸡蛋",
            "note": "将鸡蛋洗净",
            "orderIndex": 0,
            "estMinutes": 2,
            "parallelizable": 1
          },
          {
            "id": "10012",
            "recipeId": "1001",
            "title": "煮鸡蛋",
            "note": "冷水下锅，煮沸后转中火煮8分钟",
            "orderIndex": 1,
            "estMinutes": 12,
            "parallelizable": 0
          }
        ]
      }
    ],
    "parallelLimit": 2
  }'
```

### JavaScript (Axios)

```javascript
const axios = require('axios');

const optimizeSteps = async () => {
  try {
    const response = await axios.post('http://localhost:8101/api/ai/kitchen/optimize-steps', {
      recipeGroups: [
        {
          recipeId: '1001',
          recipeName: '煮鸡蛋',
          steps: [
            {
              id: '10011',
              recipeId: '1001',
              title: '洗鸡蛋',
              note: '将鸡蛋洗净',
              orderIndex: 0,
              estMinutes: 2,
              parallelizable: 1
            },
            {
              id: '10012',
              recipeId: '1001',
              title: '煮鸡蛋',
              note: '冷水下锅，煮沸后转中火煮8分钟',
              orderIndex: 1,
              estMinutes: 12,
              parallelizable: 0
            }
          ]
        }
      ],
      parallelLimit: 2
    });

    console.log('优化结果:', response.data);
  } catch (error) {
    console.error('优化失败:', error);
  }
};

optimizeSteps();
```

## 优化原则

AI在优化步骤时会遵循以下原则：

1. **耗时优先**：耗时长的步骤（如煮米饭、炖汤）优先开始
2. **充分并行**：识别可以同时进行的步骤，充分利用等待时间
3. **依赖关系**：尊重步骤之间的依赖关系（如先切菜后炒菜）
4. **设备限制**：考虑灶台数量等设备限制
5. **食材新鲜**：避免食材处理后久置
6. **温度适宜**：趁热食用的菜最后做

## 测试结果示例

**测试场景**：同时准备煮鸡蛋和蛋炒饭

- **原始总耗时**：27分钟（顺序执行）
- **优化后总耗时**：16分钟（并行优化）
- **节省时间**：9分钟（33%提升）

**优化策略**：
1. 同时开始洗鸡蛋和准备蛋炒饭食材（并行）
2. 煮鸡蛋的同时完成蛋炒饭的烹饪（并行）
3. 最后在鸡蛋过冷水时，蛋炒饭已经完成

## 注意事项

1. 最多支持同时优化5道菜
2. 每个步骤必须提供准确的预计耗时
3. 正确标记步骤的并行性（是否需要占用灶台）
4. AI优化结果仅供参考，实际执行时需根据厨房条件调整
5. 考虑个人烹饪技能和习惯

## API文档

完整的API文档请访问：http://localhost:8101/api/doc.html
