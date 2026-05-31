import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import request from '@/request'
import { message } from 'ant-design-vue'

// ==================== 类型定义 ====================

// 用户菜谱简化信息（用于菜单规划）
export interface UserRecipeSimple {
  id: number
  name: string
  tags: string[]
  totalTime: number | null // 可能为 null（未设置时长）
}

// 场景信息
export interface ScenarioConfig {
  scene: string // 场景文本：减脂、节庆、家常等
  people: number // 人数 1-10
  targetMinutes?: number // 目标总时长（分钟，可选）
  preferences?: {
    avoid?: string[] // 忌口：香菜、花生、海鲜等
    taste?: string[] // 口味：清淡、微辣、重辣等
    methods?: string[] // 烹饪方式：蒸、煮、烤、炒等
  }
  count?: number // 菜品数量，默认3-4道
}

// 菜单项
export interface MenuItem {
  name: string // 菜名
  desc?: string // 简介
  estimatedMinutes?: number // 预计时长
  tags?: string[] // 标签
  matchedLocalRecipeId?: string // 匹配的本地菜谱ID
  external?: boolean // 是否外部菜谱
}

// 菜单方案
export interface MenuPlan {
  items: MenuItem[]
  createdAt: string
}

// 步骤信息（用于流程优化）
export interface StepInfo {
  id?: string
  title: string
  note?: string
  estMinutes?: number
  parallelizable?: boolean
}

// 菜谱步骤信息（用于流程优化请求）
export interface RecipeStepInfo {
  name: string
  recipeId?: string
  steps: StepInfo[]
}

// 优化后的统一步骤（后端返回格式）
export interface OptimizedStep {
  stepId: string
  recipeId: string
  recipeName: string
  title: string
  note?: string
  estMinutes?: number
  originalOrderIndex?: number   // ✅ 原始步骤顺序（在原菜谱中的 orderIndex）
  optimizedOrder?: number       // 优化后的全局顺序
  startMinute?: number          // 开始时间（相对于整体开始）
  endMinute?: number            // 结束时间
  canParallel?: boolean
  parallelGroup?: number | null
  dependencies?: string[]       // 依赖的步骤ID列表
  explanation?: string
}

// 优化后的流程（后端返回格式）
export interface OptimizedFlow {
  optimizedSteps: OptimizedStep[]
  originalTotalMinutes: number
  optimizedTotalMinutes: number
  savedMinutes: number
  suggestion?: string
  responseTime?: number
  promptTokens?: number
  completionTokens?: number
  totalTokens?: number
  remainingTokens?: number
}

// 购物清单项
export interface ShoppingItem {
  name: string
  quantity?: number
  unit?: string
  note?: string
  group?: 'produce' | 'meat' | 'dry' | 'dairy' | 'staple' | 'other'
  isPurchased?: boolean
}

// 购物清单
export interface ShoppingList {
  items: ShoppingItem[]
  normalized: boolean
}

// ==================== Store 定义 ====================

export const useMenuPlannerStore = defineStore('menuPlanner', () => {
  // ==================== 状态 ====================

  // 场景配置
  const scenarioConfig = ref<ScenarioConfig | null>(null)

  // 菜单方案
  const menuPlan = ref<MenuPlan | null>(null)

  // 优化后的流程
  const optimizedFlow = ref<OptimizedFlow | null>(null)

  // 购物清单
  const shoppingList = ref<ShoppingList | null>(null)

  // 加载状态
  const isGeneratingMenu = ref(false)
  const isOptimizingFlow = ref(false)
  const isGeneratingShoppingList = ref(false)

  // 缓存的用户菜谱（简化）
  const userRecipes = ref<UserRecipeSimple[]>([])
  const recipesLoaded = ref(false)
  const recipesUserId = ref<number | null>(null)
  const currentUserId = ref<number | null>(null)

  // 错误信息
  const menuError = ref<string | null>(null)
  const flowError = ref<string | null>(null)
  const shoppingError = ref<string | null>(null)

  // ==================== 计算属性 ====================

  // 是否有有效的菜单方案
  const hasMenuPlan = computed(() => {
    return menuPlan.value !== null && menuPlan.value.items.length > 0
  })

  // 是否有优化后的流程
  const hasOptimizedFlow = computed(() => {
    return optimizedFlow.value !== null && optimizedFlow.value.optimizedSteps.length > 0
  })

  // 是否有购物清单
  const hasShoppingList = computed(() => {
    return shoppingList.value !== null && shoppingList.value.items.length > 0
  })

  // 菜单项数量
  const menuItemCount = computed(() => {
    return menuPlan.value?.items.length ?? 0
  })

  // ==================== Actions ====================

  /**
   * 设置场景配置
   */
  const setScenarioConfig = (config: ScenarioConfig) => {
    scenarioConfig.value = config
  }

  /**
   * 加载并缓存用户菜谱的简化列表
   */
  const loadUserRecipes = async (): Promise<UserRecipeSimple[]> => {
    try {
      // 如果登录用户已切换，则清空缓存并重新加载
      if (currentUserId.value !== recipesUserId.value) {
        userRecipes.value = []
        recipesLoaded.value = false
        recipesUserId.value = currentUserId.value
      }

      if (recipesLoaded.value) {
        return userRecipes.value
      }

      // 如果没有登录用户，直接返回空数组
      if (!currentUserId.value) {
        userRecipes.value = []
        recipesLoaded.value = true
        return []
      }

      // baseURL 已经包含 /api，所以这里不需要再加 /api 前缀
      const resp = await request.get('/recipe/my-recipes/simple')
      // 后端返回的是 BaseResponse 结构：{ code: 0, data: [...], message: "ok" }
      // 所以需要访问 resp.data.data 才能获取实际的菜谱列表
      const data = resp.data.data || []
      // 这里做个简单的类型映射保护
      // 注意：后端返回的是 totalTime，如果为 null 则保持 null（不设默认值）
      userRecipes.value = data.map((r: any) => ({
        id: r.id,
        name: r.name,
        tags: r.tags || [],
        totalTime: r.totalTime, // 保持真实值，可能为 null
      }))
      recipesLoaded.value = true
      recipesUserId.value = currentUserId.value
      return userRecipes.value
    } catch (error: any) {
      console.error('加载用户菜谱失败:', error)
      // 不抛出，交由调用方处理
      userRecipes.value = []
      recipesLoaded.value = true
      recipesUserId.value = currentUserId.value
      return userRecipes.value
    }
  }

  /**
   * 生成菜单（调用AI接口）
   */
  const generateMenu = async (config?: ScenarioConfig): Promise<boolean> => {
    try {
      // 使用传入的配置或已保存的配置
      const requestConfig = config || scenarioConfig.value
      if (!requestConfig) {
        menuError.value = '场景配置不能为空'
        return false
      }

      isGeneratingMenu.value = true
      menuError.value = null

      // 【步骤 1】加载用户菜谱并校验数量（至少 10 道）
      const recipes = await loadUserRecipes()
      if (!recipes || recipes.length < 10) {
        menuError.value = `您的菜谱库只有 ${recipes ? recipes.length : 0} 道菜，至少需要 10 道菜才能使用智能菜单规划功能。建议先学习更多菜谱，丰富您的烹饪技能！`
        return false
      }

      // 准备传给后端的 userRecipes 格式
      const formattedRecipes = recipes.map(r => ({
        id: r.id,
        name: r.name,
        tags: r.tags,
        totalTime: r.totalTime,
      }))

      // 调用后端API（使用 menu-planner 路径）
      // baseURL 已经包含 /api，所以这里不需要再加 /api 前缀
      const response = await request.post('/menu-planner/suggest', {
        scene: requestConfig.scene,
        people: requestConfig.people,
        targetMinutes: requestConfig.targetMinutes,
        preferences: requestConfig.preferences,
        count: requestConfig.count || 4,
        userRecipes: formattedRecipes,
      })

      // 保存结果
      // 后端返回的是 BaseResponse 结构：{ code: 0, data: {...}, message: "ok" }
      // 所以需要访问 response.data.data 才能获取实际的菜单数据
      if (response.data && response.data.data && response.data.data.items) {
        menuPlan.value = {
          items: response.data.data.items,
          createdAt: new Date().toISOString(),
        }
        
        // 更新场景配置
        if (config) {
          scenarioConfig.value = config
        }
        
        // ✅ 清除旧的优化流程缓存（菜单已变化，旧的优化结果无效）
        optimizedFlow.value = null
        
        return true
      } else {
        // 检查是否是后端返回的业务错误
        if (response.data && response.data.message) {
          menuError.value = response.data.message
        } else {
          menuError.value = '菜单生成失败：返回数据格式错误'
        }
        return false
      }
    } catch (error: any) {
      console.error('生成菜单失败:', error)
      // 优先使用后端返回的错误信息
      const backendMessage = error.response?.data?.message
      if (backendMessage) {
        menuError.value = backendMessage
      } else {
        menuError.value = error.message || '菜单生成失败，请稍后重试'
      }
      return false
    } finally {
      isGeneratingMenu.value = false
    }
  }

  /**
   * 替换菜单中的某一项
   */
  const replaceMenuItem = async (index: number): Promise<boolean> => {
    try {
      if (!menuPlan.value || index < 0 || index >= menuPlan.value.items.length) {
        menuError.value = '无效的菜单项索引'
        return false
      }

      if (!scenarioConfig.value) {
        menuError.value = '场景配置丢失'
        return false
      }

  isGeneratingMenu.value = true
      menuError.value = null

      const oldItem = menuPlan.value.items[index]

      // 【步骤 1】加载用户菜谱并校验数量（尽量使用缓存）
      const recipes = await loadUserRecipes()
      if (!recipes || recipes.length < 10) {
        menuError.value = `菜谱数量不足：${recipes ? recipes.length : 0} 道，无法替换` 
        return false
      }

      const formattedRecipes = recipes.map(r => ({
        id: r.id,
        name: r.name,
        tags: r.tags,
        totalTime: r.totalTime,
      }))

      // 调用替换API（menu-planner 路径）
      // baseURL 已经包含 /api，所以这里不需要再加 /api 前缀
      const response = await request.post('/menu-planner/replace-item', {
        scene: scenarioConfig.value.scene,
        people: scenarioConfig.value.people,
        preferences: scenarioConfig.value.preferences,
        currentMenu: menuPlan.value.items.map(item => item.name),
        replaceIndex: index,
        oldItemName: oldItem.name,
        userRecipes: formattedRecipes,
      })

      // 替换菜单项
      // 后端返回的是 BaseResponse 结构：{ code: 0, data: {...}, message: "ok" }
      // 所以需要访问 response.data.data 才能获取实际的菜单项数据
      if (response.data && response.data.data && response.data.data.item) {
        const newItems = [...menuPlan.value.items]
        newItems[index] = response.data.data.item
        menuPlan.value = {
          items: newItems,
          createdAt: menuPlan.value.createdAt,
        }
        
        // ✅ 清除旧的优化流程缓存（菜单已变化）
        optimizedFlow.value = null
        
        return true
      } else {
        menuError.value = '替换失败：返回数据格式错误'
        return false
      }
    } catch (error: any) {
      console.error('替换菜单项失败:', error)
      menuError.value = error.response?.data?.message || error.message || '替换失败，请稍后重试'
      return false
    } finally {
      isGeneratingMenu.value = false
    }
  }

  /**
   * 手动替换菜单中的某一项（从用户菜谱中选择）
   * @param index 要替换的菜单项索引
   * @param recipe 用户选择的菜谱
   */
  const manualReplaceMenuItem = (index: number, recipe: UserRecipeSimple): boolean => {
    if (!menuPlan.value || index < 0 || index >= menuPlan.value.items.length) {
      menuError.value = '无效的菜单项索引'
      return false
    }

    const newItems = [...menuPlan.value.items]
    newItems[index] = {
      name: recipe.name,
      desc: '',
      estimatedMinutes: recipe.totalTime || undefined,
      tags: recipe.tags,
      matchedLocalRecipeId: String(recipe.id), // 转为字符串，保持一致性
      external: false,
    }
    
    menuPlan.value = {
      items: newItems,
      createdAt: menuPlan.value.createdAt,
    }
    
    // ✅ 清除旧的优化流程缓存（菜单已变化）
    optimizedFlow.value = null
    
    return true
  }

  /**
   * 删除菜单中的某一项
   */
  const removeMenuItem = (index: number): boolean => {
    if (!menuPlan.value || index < 0 || index >= menuPlan.value.items.length) {
      return false
    }

    const newItems = menuPlan.value.items.filter((_, i) => i !== index)
    menuPlan.value = {
      items: newItems,
      createdAt: menuPlan.value.createdAt,
    }
    
    // ✅ 清除旧的优化流程缓存（菜单已变化）
    optimizedFlow.value = null
    
    return true
  }

  /**
   * 优化流程（调用后端 CookingWorkflow API）
   * 从菜单中获取菜谱详情，调用后端优化接口
   */
  const optimizeFlow = async (): Promise<boolean> => {
    try {
      if (!menuPlan.value || menuPlan.value.items.length === 0) {
        flowError.value = '请先生成菜单'
        return false
      }

      if (!scenarioConfig.value) {
        flowError.value = '场景配置丢失'
        return false
      }

      isOptimizingFlow.value = true
      flowError.value = null

      // 1. 提取有本地菜谱ID的菜单项
      const validItems = menuPlan.value.items.filter(item => item.matchedLocalRecipeId)
      
      if (validItems.length === 0) {
        flowError.value = '菜单中没有可优化的本地菜谱'
        return false
      }

      // 2. 批量获取菜谱详情
      const recipeDetailResponses = await Promise.all(
        validItems.map(item => 
          request.get(`/recipe/get/${item.matchedLocalRecipeId}`)
        )
      )

      // 3. 转换为后端期望的 recipeGroups 格式
      const recipeGroups = recipeDetailResponses.map((resp, index) => {
        const recipe = resp.data.data // BaseResponse 包装
        const steps = recipe.steps || []
        
        return {
          recipeId: String(recipe.id),
          recipeName: recipe.name,
          steps: steps.map((step: any) => ({
            id: step.id,
            title: step.title || '',           // ✅ 使用正确的字段名 title
            note: step.note || '',              // ✅ 使用正确的字段名 note
            estMinutes: step.estMinutes || 0,   // ✅ 使用正确的字段名 estMinutes
            orderIndex: step.orderIndex,
            parallelizable: step.parallelizable ? 1 : 0  // 布尔转整数
          }))
        }
      }).filter(group => group.steps.length > 0)  // 过滤掉没有步骤的菜谱

      if (recipeGroups.length === 0) {
        flowError.value = '所选菜谱都没有详细步骤，无法优化流程'
        return false
      }

      // 4. 构造请求体（后端期望的格式）
      const requestBody = {
        recipeGroups: recipeGroups,
        parallelLimit: scenarioConfig.value.people > 4 ? 3 : 2  // 根据人数调整灶台数量
      }

      // 5. 调用后端 CookingWorkflow API
      // baseURL 已经包含 /api，所以这里不需要再加 /api 前缀
      const response = await request.post('/cooking-workflow/optimize', requestBody)

      // 6. 保存结果
      // 后端返回的是 BaseResponse 结构：{ code: 0, data: {...}, message: "ok" }
      const data = response.data.data
      if (data && data.optimizedSteps) {
        optimizedFlow.value = {
          optimizedSteps: data.optimizedSteps,
          originalTotalMinutes: data.originalTotalMinutes,
          optimizedTotalMinutes: data.optimizedTotalMinutes,
          savedMinutes: data.savedMinutes,
          suggestion: data.suggestion,
          responseTime: data.responseTime,
          promptTokens: data.promptTokens,
          completionTokens: data.completionTokens,
          totalTokens: data.totalTokens,
          remainingTokens: data.remainingTokens
        }
        return true
      } else {
        flowError.value = '流程优化失败：返回数据格式错误'
        return false
      }
    } catch (error: any) {
      console.error('优化流程失败:', error)
      flowError.value = error.response?.data?.message || error.message || '流程优化失败，请稍后重试'
      return false
    } finally {
      isOptimizingFlow.value = false
    }
  }

  /**
   * 生成购物清单（调用AI接口）
   */
  const generateShoppingList = async (): Promise<boolean> => {
    try {
      if (!menuPlan.value || menuPlan.value.items.length === 0) {
        shoppingError.value = '菜单为空，无法生成购物清单'
        return false
      }

      if (!scenarioConfig.value) {
        shoppingError.value = '场景配置丢失'
        return false
      }

      isGeneratingShoppingList.value = true
      shoppingError.value = null

      // 准备菜单数据
      const menu = menuPlan.value.items.map(item => ({
        name: item.name,
        recipeId: item.matchedLocalRecipeId,
      }))

      // 调用后端API
      // baseURL 已经包含 /api，所以这里不需要再加 /api 前缀
      const response = await request.post('/ai/shopping-list', {
        menu,
        people: scenarioConfig.value.people,
        // 可选：传递结构化步骤信息
        // stepsByRecipe: { ... }
      })

      // 保存结果
      // 后端返回的是 BaseResponse 结构：{ code: 0, data: {...}, message: "ok" }
      // 所以需要访问 response.data.data 才能获取实际的购物清单数据
      if (response.data && response.data.data && response.data.data.items) {
        shoppingList.value = {
          items: response.data.data.items.map((item: ShoppingItem) => ({
            ...item,
            isPurchased: false, // 初始化为未购买
          })),
          normalized: response.data.data.normalized || false,
        }
        return true
      } else {
        shoppingError.value = '购物清单生成失败：返回数据格式错误'
        return false
      }
    } catch (error: any) {
      console.error('生成购物清单失败:', error)
      shoppingError.value = error.response?.data?.message || error.message || '购物清单生成失败，请稍后重试'
      return false
    } finally {
      isGeneratingShoppingList.value = false
    }
  }

  /**
   * 批量导入购物清单到已有购物清单系统
   */
  const importToShoppingList = async (): Promise<boolean> => {
    try {
      if (!shoppingList.value || shoppingList.value.items.length === 0) {
        shoppingError.value = '购物清单为空，无法导入'
        return false
      }

      // 调用购物清单批量导入API
      // baseURL 已经包含 /api，所以这里不需要再加 /api 前缀
      const response = await request.post('/shopping-list/batch-import', {
        items: shoppingList.value.items.map(item => ({
          ingredientName: item.name,
          quantity: item.quantity,
          unit: item.unit,
          note: item.note,
          ingredientCategory: item.group,
        })),
      })

      // 后端返回的是 BaseResponse 结构：{ code: 0, data: {...}, message: "ok" }
      // 所以需要访问 response.data.data 才能获取实际的导入结果
      if (response.data && response.data.data && response.data.data.success) {
        return true
      } else {
        shoppingError.value = '导入购物清单失败'
        return false
      }
    } catch (error: any) {
      console.error('导入购物清单失败:', error)
      shoppingError.value = error.response?.data?.message || error.message || '导入购物清单失败，请稍后重试'
      return false
    }
  }

  /**
   * 清除所有数据
   */
  const clearAll = () => {
    scenarioConfig.value = null
    menuPlan.value = null
    optimizedFlow.value = null
    shoppingList.value = null
    menuError.value = null
    flowError.value = null
    shoppingError.value = null
    // 清除菜谱缓存
    userRecipes.value = []
    recipesLoaded.value = false
    recipesUserId.value = null
    currentUserId.value = null
  }

  /**
   * 清除菜单相关数据
   */
  const clearMenu = () => {
    menuPlan.value = null
    optimizedFlow.value = null
    shoppingList.value = null
    menuError.value = null
    flowError.value = null
    shoppingError.value = null
    // 清除缓存，下次重新加载
    userRecipes.value = []
    recipesLoaded.value = false
  }

  /**
   * 清除优化流程缓存
   * 用于手动刷新或测试
   */
  const clearOptimizedFlow = () => {
    optimizedFlow.value = null
  }

  /**
   * 清除错误信息
   */
  const clearErrors = () => {
    menuError.value = null
    flowError.value = null
    shoppingError.value = null
  }

  // ==================== 返回 ====================

  return {
    // 状态
    scenarioConfig,
    menuPlan,
    optimizedFlow,
    shoppingList,
    isGeneratingMenu,
    isOptimizingFlow,
    isGeneratingShoppingList,
    menuError,
    flowError,
    shoppingError,
    userRecipes,
    recipesLoaded,
    currentUserId,

    // 计算属性
    hasMenuPlan,
    hasOptimizedFlow,
    hasShoppingList,
    menuItemCount,

    // Actions
    setScenarioConfig,
    loadUserRecipes,
    generateMenu,
    replaceMenuItem,
    manualReplaceMenuItem,
    removeMenuItem,
    optimizeFlow,
    generateShoppingList,
    importToShoppingList,
    clearAll,
    clearMenu,
    clearOptimizedFlow,
    clearErrors,
    setCurrentUserId: (userId: number | null) => {
      currentUserId.value = userId
      if (recipesUserId.value !== userId) {
        userRecipes.value = []
        recipesLoaded.value = false
        recipesUserId.value = userId
      }
    },
  }
}, {
  // 启用持久化，保存关键状态到 localStorage
  persist: {
    key: 'menu-planner',
    pick: ['scenarioConfig', 'menuPlan', 'optimizedFlow'],
  }
})
