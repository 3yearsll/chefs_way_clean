const fs = require('fs');
const path = require('path');
const { generateService } = require('@umijs/openapi');

// 下载并修复 Swagger 文档
async function downloadAndFixSwagger() {
  try {
    // 使用 node-fetch 或者原生 fetch 下载 swagger 文档
    const response = await fetch('http://localhost:8101/api/v2/api-docs');
    const swaggerDoc = await response.json();
    
    // 修复缺失的 List 定义
    if (swaggerDoc.definitions && !swaggerDoc.definitions.List) {
      swaggerDoc.definitions.List = {
        type: 'array',
        items: {
          type: 'object'
        },
        title: 'List'
      };
    }
    
    // 修复 Map 定义中的 List 引用
    if (swaggerDoc.definitions && swaggerDoc.definitions['Map«string,List«RecipeIngredientDetailVO»»']) {
      swaggerDoc.definitions['Map«string,List«RecipeIngredientDetailVO»»'].additionalProperties = {
        type: 'array',
        items: {
          originalRef: 'RecipeIngredientDetailVO',
          $ref: '#/definitions/RecipeIngredientDetailVO'
        }
      };
    }
    
    // 保存修复后的文档到临时文件
    const fixedSwaggerPath = path.join(__dirname, 'swagger-fixed.json');
    fs.writeFileSync(fixedSwaggerPath, JSON.stringify(swaggerDoc, null, 2));
    
    console.log('✅ Swagger 文档已修复并保存到:', fixedSwaggerPath);
    
    // 使用修复后的文档生成代码
    await generateService({
      requestLibPath: "import request from '@/request'",
      schemaPath: fixedSwaggerPath,
      serversPath: './src',
      hook: {
        customFunctionName: (data) => {
          return data.operationId;
        },
        customClassName: (tagName) => {
          return tagName.replace(/-controller$/, '').replace(/-/g, '');
        }
      }
    });
    
    // 清理临时文件
    fs.unlinkSync(fixedSwaggerPath);
    console.log('✅ API 代码生成完成！');
    
  } catch (error) {
    console.error('❌ 生成失败:', error.message);
    process.exit(1);
  }
}

// 检查是否有 fetch 函数，如果没有则使用 node-fetch
if (typeof fetch === 'undefined') {
  global.fetch = require('node-fetch');
}

downloadAndFixSwagger();