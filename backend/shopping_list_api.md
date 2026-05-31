# 购物清单 API 接口文档

## 基础信息
- 基础路径: `/api/shopping-list`
- 认证要求: 所有接口都需要登录认证（@AuthCheck）
- 返回格式: 统一使用 BaseResponse 包装

## 1. 基础CRUD操作

### 1.1 创建购物清单项
- **接口**: `POST /shopping-list/add`
- **描述**: 添加单个食材到购物清单，支持智能合并相同食材
- **请求体**: ShoppingListAddRequest
```json
{
  "ingredientId": 1,
  "quantity": 500.00,
  "unit": "g",
  "note": "超市购买"
}
```
- **返回**: ShoppingListVO

### 1.2 从菜谱批量添加
- **接口**: `POST /shopping-list/batch-add-from-recipe`
- **描述**: 从指定菜谱一键添加所有食材到购物清单
- **请求体**: ShoppingListBatchAddRequest
```json
{
  "recipeId": 1,
  "servingsMultiplier": 2.0
}
```
- **返回**: 添加的商品数量（Integer）

### 1.3 更新购物清单项
- **接口**: `POST /shopping-list/update`
- **描述**: 更新购物清单项的数量、单位、状态、备注
- **请求体**: ShoppingListUpdateRequest
```json
{
  "id": 1,
  "quantity": 600.00,
  "unit": "g",
  "isPurchased": 1,
  "note": "已购买"
}
```
- **返回**: Boolean

### 1.4 删除购物清单项
- **接口**: `POST /shopping-list/delete`
- **描述**: 删除单个购物清单项
- **请求体**: DeleteRequest
```json
{
  "id": 1
}
```
- **返回**: Boolean

### 1.5 批量删除购物清单项
- **接口**: `POST /shopping-list/batch-delete`
- **描述**: 批量删除多个购物清单项
- **请求体**: ShoppingListBatchDeleteRequest
```json
{
  "ids": [1, 2, 3]
}
```
- **返回**: Boolean

## 2. 购买状态管理

### 2.1 切换购买状态
- **接口**: `POST /shopping-list/toggle-status/{id}`
- **描述**: 切换指定商品的购买状态（已购买 ↔ 未购买）
- **路径参数**: id (Long) - 购物清单项ID
- **返回**: Boolean

### 2.2 批量更新购买状态
- **接口**: `POST /shopping-list/batch-update-status`
- **描述**: 批量标记多个商品的购买状态
- **请求体**: ShoppingListBatchStatusRequest
```json
{
  "ids": [1, 2, 3],
  "isPurchased": 1
}
```
- **返回**: Boolean

### 2.3 清除已购买项目
- **接口**: `POST /shopping-list/clear-purchased`
- **描述**: 一键删除所有已购买的商品
- **返回**: 清除的项目数量（Integer）

## 3. 查询功能

### 3.1 获取单个购物清单项
- **接口**: `GET /shopping-list/get?id={id}`
- **描述**: 根据ID获取购物清单项详情
- **查询参数**: id (Long) - 购物清单项ID
- **返回**: ShoppingListVO

### 3.2 分页查询购物清单
- **接口**: `POST /shopping-list/list/page`
- **描述**: 分页查询用户购物清单，支持多条件筛选
- **请求体**: ShoppingListQueryRequest
```json
{
  "current": 1,
  "pageSize": 10,
  "isPurchased": 0,
  "ingredientName": "西红柿",
  "ingredientCategory": "main"
}
```
- **返回**: Page<ShoppingListVO>

### 3.3 根据用户ID分页查询购物清单
- **接口**: `GET /shopping-list/list/user/{userId}?current={current}&pageSize={pageSize}`
- **描述**: 根据用户ID分页查询购物清单（简化版，无条件筛选）
- **路径参数**: userId (Long) - 用户ID
- **查询参数**: 
  - current (Long) - 当前页码，默认1
  - pageSize (Long) - 每页大小，默认10，最大20
- **返回**: Page<ShoppingListVO>
- **示例**: `GET /shopping-list/list/user/1?current=1&pageSize=10`

### 3.4 按状态分组获取
- **接口**: `GET /shopping-list/list/by-status`
- **描述**: 获取购物清单并按购买状态分组
- **返回**: Map<String, List<ShoppingListVO>>
```json
{
  "unpurchased": [...],
  "purchased": [...]
}
```

### 3.5 按分类分组获取
- **接口**: `GET /shopping-list/list/by-category`
- **描述**: 获取购物清单并按食材分类分组
- **返回**: Map<String, List<ShoppingListVO>>
```json
{
  "main": [...],
  "auxiliary": [...],
  "seasoning": [...]
}
```

## 4. 统计功能

### 4.1 获取统计信息
- **接口**: `GET /shopping-list/statistics`
- **描述**: 获取购物清单的统计信息
- **返回**: ShoppingListStatisticsVO
```json
{
  "totalItems": 10,
  "unpurchasedItems": 7,
  "purchasedItems": 3,
  "completionRate": 30.0,
  "mainIngredientCount": 5,
  "auxiliaryIngredientCount": 3,
  "seasoningIngredientCount": 2
}
```

## 5. 辅助功能

### 5.1 单位转换
- **接口**: `GET /shopping-list/convert-unit?quantity={quantity}&fromUnit={fromUnit}&toUnit={toUnit}`
- **描述**: 在g和kg之间进行单位转换
- **查询参数**: 
  - quantity (String) - 数量
  - fromUnit (String) - 原单位
  - toUnit (String) - 目标单位
- **返回**: 转换后的数量（String）

## 数据模型

### ShoppingListVO
```json
{
  "id": 1,
  "userId": 1,
  "ingredientId": 1,
  "ingredientName": "西红柿",
  "ingredientCategory": "main",
  "quantity": 500.00,
  "unit": "g",
  "isPurchased": 0,
  "note": "超市购买",
  "ingredientDescription": "新鲜西红柿",
  "createTime": "2025-09-22T10:00:00",
  "updateTime": "2025-09-22T10:00:00"
}
```

## 错误码说明
- 40000: 请求参数错误
- 40100: 未登录
- 40300: 无权限访问
- 40400: 数据不存在
- 50000: 系统内部错误

## 使用示例

### 场景1: 从菜谱添加食材到购物清单
1. 调用 `/shopping-list/batch-add-from-recipe` 添加菜谱食材
2. 调用 `/shopping-list/list/by-category` 查看分类后的购物清单
3. 调用 `/shopping-list/statistics` 查看统计信息

### 场景2: 购物过程管理
1. 调用 `/shopping-list/list/by-status` 获取未购买商品列表
2. 购买后调用 `/shopping-list/batch-update-status` 批量标记为已购买
3. 调用 `/shopping-list/clear-purchased` 清理已购买商品

### 场景3: 购物清单维护
1. 调用 `/shopping-list/add` 手动添加食材
2. 调用 `/shopping-list/update` 修改数量和备注
3. 调用 `/shopping-list/delete` 删除不需要的商品
