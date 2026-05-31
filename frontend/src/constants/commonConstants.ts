/**
 * 通用常量定义
 * 
 * @author Your Name
 * @description 定义项目中通用的常量
 */

/**
 * 应用信息常量
 */
export const APP_INFO = {
  name: '知食煮意',
  version: '1.0.0',
  description: '个性化食谱知识库'
} as const

/**
 * 页面大小限制
 */
export const PAGE_LIMITS = {
  default: 10,
  max: 100,
  min: 1
} as const

/**
 * 文件上传限制
 */
export const UPLOAD_LIMITS = {
  // 图片文件
  image: {
    maxSize: 5 * 1024 * 1024, // 5MB
    allowedTypes: ['image/jpeg', 'image/png', 'image/jpg'],
    allowedExtensions: ['.jpg', '.jpeg', '.png']
  },
  // 视频文件（如果将来支持）
  video: {
    maxSize: 50 * 1024 * 1024, // 50MB
    allowedTypes: ['video/mp4', 'video/avi'],
    allowedExtensions: ['.mp4', '.avi']
  }
} as const

/**
 * 表单验证限制
 */
export const FORM_LIMITS = {
  recipe: {
    nameMinLength: 2,
    nameMaxLength: 50,
    introductionMaxLength: 200,
    maxTags: 8,
    tagMaxLength: 10
  },
  step: {
    titleMaxLength: 50,
    noteMaxLength: 500,
    maxSteps: 20
  },
  ingredient: {
    nameMaxLength: 30,
    noteMaxLength: 100
  }
} as const

/**
 * 缓存键名常量
 */
export const CACHE_KEYS = {
  userInfo: 'user-info',
  recipeDraft: 'recipe-create-draft',
  ingredientCache: 'ingredient-cache',
  searchHistory: 'search-history'
} as const

/**
 * 本地存储过期时间（毫秒）
 */
export const CACHE_EXPIRY = {
  userInfo: 24 * 60 * 60 * 1000, // 24小时
  recipeDraft: 24 * 60 * 60 * 1000, // 24小时
  ingredientCache: 7 * 24 * 60 * 60 * 1000, // 7天
  searchHistory: 30 * 24 * 60 * 60 * 1000 // 30天
} as const
