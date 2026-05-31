# API 代码生成修复说明

## 问题描述

在运行 `npm run openapi` 时遇到以下错误：
```
S2OError: Could not resolve reference #/definitions/List
```

## 问题原因

后端 Swagger 文档中存在以下问题：
1. **缺少基础 List 定义**：文档中引用了 `#/definitions/List`，但没有定义这个基础类型
2. **Map 类型引用错误**：`Map«string,List«RecipeIngredientDetailVO»»` 定义中的 `additionalProperties` 引用了不存在的 `List` 定义

具体问题出现在：
```json
"Map«string,List«RecipeIngredientDetailVO»»": {
  "type": "object",
  "additionalProperties": {
    "originalRef": "List",
    "$ref": "#/definitions/List"  // 这个引用找不到对应的定义
  }
}
```

## 解决方案

### 1. 临时修复（推荐）
使用修复脚本 `fix-swagger.mjs`：
```bash
npm run openapi
```

这个脚本会：
- 下载原始 Swagger 文档
- 自动添加缺失的 `List` 定义
- 修复 `Map` 类型的引用问题
- 生成正确的 API 代码

### 2. 根本解决（需要后端配合）
在后端 Swagger 配置中添加基础类型定义，或者修改相关接口的返回类型定义。

## 为什么之前能正常运行

可能的原因：
1. **后端代码变更**：最近添加了返回 `Map<String, List<RecipeIngredientDetailVO>>` 类型的接口
2. **Swagger 版本更新**：后端 Swagger 依赖版本变化，生成逻辑发生改变
3. **新增接口**：可能是 `recipe-ingredients/by-category` 等接口导致的

## 使用方法

### 生成 API 代码
```bash
# 使用修复后的脚本（推荐）
npm run openapi

# 或者直接运行修复脚本
node fix-swagger.mjs

# 如果需要使用原始方法（会报错）
npm run openapi-old
```

### 文件说明
- `fix-swagger.mjs` - 修复脚本，自动处理 Swagger 文档问题
- `openapi.config.js` - 原始配置文件（已弃用）
- `src/api/` - 生成的 API 代码目录

## 注意事项

1. **确保后端服务运行**：脚本需要访问 `http://localhost:8101/api/v2/api-docs`
2. **网络连接**：确保能正常访问后端 API 文档
3. **权限问题**：确保有写入 `src/api/` 目录的权限

## 故障排除

### 连接失败
```
❌ 生成失败: fetch failed
💡 请确保后端服务正在运行 (http://localhost:8101)
```
**解决**：启动后端服务

### 权限错误
```
❌ 生成失败: EACCES: permission denied
```
**解决**：检查文件权限或使用 `sudo`（不推荐）

### 其他错误
如果遇到其他问题，可以：
1. 删除 `src/api/` 目录后重新生成
2. 检查后端 Swagger 文档是否正常：访问 `http://localhost:8101/api/v2/api-docs`
3. 联系后端开发者修复 Swagger 文档问题