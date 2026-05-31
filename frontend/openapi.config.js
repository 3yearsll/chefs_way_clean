import { generateService } from '@umijs/openapi'

// 预处理函数，修复缺失的 List 定义
const preprocessSwaggerDoc = (swaggerDoc) => {
  // 添加缺失的 List 定义
  if (swaggerDoc.definitions && !swaggerDoc.definitions.List) {
    swaggerDoc.definitions.List = {
      type: 'array',
      items: {
        type: 'object'
      },
      title: 'List'
    }
  }
  
  // 修复 Map 定义中的 List 引用
  if (swaggerDoc.definitions && swaggerDoc.definitions['Map«string,List«RecipeIngredientDetailVO»»']) {
    swaggerDoc.definitions['Map«string,List«RecipeIngredientDetailVO»»'].additionalProperties = {
      type: 'array',
      items: {
        originalRef: 'RecipeIngredientDetailVO',
        $ref: '#/definitions/RecipeIngredientDetailVO'
      }
    }
  }
  
  return swaggerDoc
}

generateService({
  requestLibPath: "import request from '@/request'",
  schemaPath: 'http://localhost:8101/api/v2/api-docs',
  serversPath: './src',
  hook: {
    customFunctionName: (data) => {
      return data.operationId
    },
    customClassName: (tagName) => {
      return tagName.replace(/-controller$/, '').replace(/-/g, '')
    }
  },
  // 添加预处理钩子
  preprocessor: (swaggerDoc) => {
    return preprocessSwaggerDoc(swaggerDoc)
  }
})