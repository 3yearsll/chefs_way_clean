/**
 * 菜谱相关常量定义
 * 
 * @author Your Name
 * @description 定义菜谱创建和管理过程中使用的各种常量
 */

/**
 * 菜谱分类常量
 * 包含中式菜系和菜品类型
 */
export const RECIPE_CATEGORIES = [
  // 传统八大菜系
  '川菜',
  '粤菜', 
  '湘菜',
  '鲁菜',
  '苏菜',
  '浙菜',
  '闽菜',
  '徽菜',
  
  // 其他地方菜系
  '东北菜',
  '京菜',
  '沪菜',
  '豫菜',
  '晋菜',
  '陕菜',
  
  // 菜品类型分类
  '家常菜',
  '快手菜',
  '汤品',
  '甜品',
  '小食',
  '素食',
  '海鲜',
  '烧烤',
  '火锅',
  '凉菜',
  '热菜',
  
  // 国际菜系
  '西餐',
  '日料',
  '韩料',
  '东南亚菜',
  '意式',
  '法式',
  '其他'
] as const

/**
 * 常用菜谱标签
 * 按类型分组便于使用
 */
export const COMMON_RECIPE_TAGS = {
  // 烹饪特点
  cookingStyle: [
    '家常菜',
    '快手菜', 
    '下饭菜',
    '精致菜',
    '健康菜',
    '低脂',
    '低糖',
    '高蛋白'
  ],
  
  // 菜品类型
  dishType: [
    '汤品',
    '甜品',
    '小食',
    '主菜',
    '配菜',
    '开胃菜',
    '凉菜',
    '热菜'
  ],
  
  // 食材特点
  ingredients: [
    '素食',
    '荤菜',
    '海鲜',
    '肉类',
    '蔬菜',
    '豆制品',
    '蛋类',
    '面食'
  ],
  
  // 适用场合
  occasion: [
    '早餐',
    '午餐', 
    '晚餐',
    '夜宵',
    '下午茶',
    '聚餐',
    '节日',
    '宴请'
  ],
  
  // 烹饪方式
  cookingMethod: [
    '炒',
    '炖',
    '煮',
    '蒸',
    '烤',
    '炸',
    '煎',
    '凉拌'
  ],
  
  // 口味特点
  taste: [
    '香辣',
    '酸甜',
    '清淡',
    '浓郁',
    '鲜美',
    '爽口',
    '开胃',
    '下火'
  ]
} as const

/**
 * 扁平化的常用标签列表
 * 用于标签输入组件的快速选择
 */
export const FLAT_COMMON_TAGS = [
  // 最常用的标签放在前面
  '家常菜', '快手菜', '下饭菜', '汤品', '甜品', '小食',
  '川菜', '粤菜', '湘菜', '鲁菜', '苏菜', '浙菜',
  '素食', '荤菜', '海鲜', '肉类', '蔬菜', '豆制品',
  '早餐', '午餐', '晚餐', '夜宵', '下午茶', '聚餐',
  '香辣', '酸甜', '清淡', '浓郁', '鲜美', '爽口',
  '炒', '炖', '煮', '蒸', '烤', '炸', '煎', '凉拌',
  '健康菜', '低脂', '低糖', '高蛋白', '开胃', '精致菜'
] as const

/**
 * 菜谱分类类型定义
 */
export type RecipeCategory = typeof RECIPE_CATEGORIES[number]

/**
 * 菜谱标签类型定义
 */
export type RecipeTag = typeof FLAT_COMMON_TAGS[number]

/**
 * 获取分类标签的辅助函数
 */
export const getTagsByCategory = (category: keyof typeof COMMON_RECIPE_TAGS) => {
  return COMMON_RECIPE_TAGS[category] || []
}

/**
 * 验证分类是否有效
 */
export const isValidCategory = (category: string): category is RecipeCategory => {
  return RECIPE_CATEGORIES.includes(category as RecipeCategory)
}

/**
 * 验证标签是否有效
 */
export const isValidTag = (tag: string): tag is RecipeTag => {
  return FLAT_COMMON_TAGS.includes(tag as RecipeTag)
}
