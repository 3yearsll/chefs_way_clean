import fs from 'fs';
import path from 'path';
import { generateService } from '@umijs/openapi';
import { fileURLToPath } from 'url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

// 下载并修复 Swagger 文档
async function downloadAndFixSwagger() {
  try {
    console.log('🔄 正在下载 Swagger 文档...');
    
    // 下载 swagger 文档
    const response = await fetch('http://localhost:8101/api/v3/api-docs');
    if (!response.ok) {
      throw new Error(`HTTP ${response.status}: ${response.statusText}`);
    }
    
    const swaggerDoc = await response.json();
    console.log('✅ Swagger 文档下载成功');
    
    // 修复缺失的 List 定义
    if (swaggerDoc.definitions && !swaggerDoc.definitions.List) {
      swaggerDoc.definitions.List = {
        type: 'array',
        items: {
          type: 'object'
        },
        title: 'List'
      };
      console.log('🔧 已添加缺失的 List 定义');
    }
    
    // 修复 Map 定义中的 List 引用
    const mapKey = 'Map«string,List«RecipeIngredientDetailVO»»';
    if (swaggerDoc.definitions && swaggerDoc.definitions[mapKey]) {
      swaggerDoc.definitions[mapKey].additionalProperties = {
        type: 'array',
        items: {
          originalRef: 'RecipeIngredientDetailVO',
          $ref: '#/definitions/RecipeIngredientDetailVO'
        }
      };
      console.log('🔧 已修复 Map 定义中的 List 引用');
    }
    
    // 保存修复后的文档到临时文件
    const fixedSwaggerPath = path.join(__dirname, 'swagger-fixed.json');
    fs.writeFileSync(fixedSwaggerPath, JSON.stringify(swaggerDoc, null, 2));
    console.log('💾 修复后的文档已保存到:', fixedSwaggerPath);
    
    // 使用修复后的文档生成代码
    console.log('🔄 正在生成 API 代码...');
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
    console.log('✅ API 代码生成完成！临时文件已清理');
    
  } catch (error) {
    console.error('❌ 生成失败:', error.message);
    if (error.code === 'ECONNREFUSED') {
      console.error('💡 请确保后端服务正在运行 (http://localhost:8101)');
    }
    process.exit(1);
  }
}

downloadAndFixSwagger();