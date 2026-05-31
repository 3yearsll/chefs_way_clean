<template>
  <div id="recipe-gallery">
    <!-- 页面标题 -->
    <div class="page-header">
      <h1 class="page-title">发现美味</h1>
      <p class="page-subtitle">探索数千种精选食谱，开启你的烹饪之旅</p>
    </div>

    <!-- 搜索筛选栏和创建按钮 -->
    <div class="search-section">
      <RecipeSearchBar
        ref="searchBarRef"
        :loading="isLoading"
        @search="handleSearch"
        @filter-change="handleFilterChange"
        class="search-bar"
      />
      <a-button
        type="primary"
        size="large"
        @click="handleCreateRecipe"
        class="create-recipe-btn"
      >
        <span><PlusOutlined /></span>
        创建食谱
      </a-button>
    </div>
    
    <!-- 加载状态 -->
    <div v-if="isLoading" class="loading-container">
      <a-spin size="large" />
      <p class="loading-text">正在加载食谱...</p>
    </div>
    
    <!-- 食谱列表 -->
    <Waterfall
      v-else-if="recipeList.length > 0"
      :list="recipeList"
      :breakpoints="breakpoints"
      :gutter="24"
      row-key="id"
      img-selector="coverImageUrl"
      background-color="transparent"
      :animation-duration="500"
      animation-effect="fadeIn"
    >
      <template #default="{ item }">
        <RecipeCard
          :recipe="item"
          hoverable
          show-actions
          :max-tags-display="3"
          @delete="handleDelete"
        />
      </template>
    </Waterfall>
    
    <!-- 空状态 -->
    <div v-else class="empty-state">
      <a-empty
        description="没有找到符合条件的食谱"
        :image="Empty.PRESENTED_IMAGE_SIMPLE"
      >
        <a-button type="primary" @click="handleClearFilters">
          清除筛选条件
        </a-button>
      </a-empty>
    </div>
  </div>
</template>
<script setup lang="ts">
import { ref, onMounted, reactive, watch } from 'vue'
import { Waterfall } from 'vue-waterfall-plugin-next'
import 'vue-waterfall-plugin-next/dist/style.css'
import { Empty } from 'ant-design-vue'
import { PlusOutlined } from '@ant-design/icons-vue'
import RecipeCard from '@/components/recipe/RecipeCard.vue'
import RecipeSearchBar from '@/components/recipe/RecipeSearchBar.vue'
import { useLoginUserStore } from '@/stores/userLoginStore'
import { listRecipes } from '@/api/recipeController'
import { message } from 'ant-design-vue'
import { useRouter } from 'vue-router'

/**
 * 食谱画廊页面
 * 
 * @description 展示食谱列表，支持搜索和筛选功能
 * @author Chef's Way Team
 */

// 筛选状态接口
interface FilterState {
  searchText: string
  category: string
  tags: string[]
}

// 响应式状态
const recipeList = ref<API.RecipeVO[]>([])
const isLoading = ref(true)
const searchBarRef = ref()
const lastSearchParams = ref<API.RecipeQueryRequest>({})

// Waterfall组件响应式配置
const breakpoints = {
  1200: { rowPerView: 4 }, // 4 columns on screens > 1200px
  800: { rowPerView: 3 }, // 3 columns on screens > 800px
  500: { rowPerView: 2 }, // 2 columns on screens > 500px
  300: { rowPerView: 1 }, // 1 column on screens > 300px
}

// 路由器实例
const router = useRouter()

// 用户信息和基础查询参数
const userLogin = useLoginUserStore()
const baseSearchParams = reactive<API.RecipeQueryRequest>({
  userId: userLogin.loginUser?.id,
  current: 1,
  pageSize: 20 // 增加每页数量以提升用户体验
})

// 简单的缓存实现
const searchCache = new Map<string, { data: API.RecipeVO[], timestamp: number }>()
const CACHE_EXPIRE_TIME = 5 * 60 * 1000 // 5分钟缓存

// 生成缓存键
const getCacheKey = (params: API.RecipeQueryRequest): string => {
  return JSON.stringify(params)
}

// 检查缓存是否有效
const isCacheValid = (timestamp: number): boolean => {
  return Date.now() - timestamp < CACHE_EXPIRE_TIME
}

// 构建搜索参数
const buildSearchParams = (filters: FilterState): API.RecipeQueryRequest => {
  const params: API.RecipeQueryRequest = {
    ...baseSearchParams,
    current: 1, // 重置到第一页
  }
  
  // 搜索文本
  if (filters.searchText?.trim()) {
    params.searchText = filters.searchText.trim()
  }
  
  // 分类筛选
  if (filters.category) {
    params.category = filters.category
  }
  
  // 标签筛选
  if (filters.tags?.length > 0) {
    params.tags = filters.tags
  }
  
  // 预留扩展点
  // if (filters.difficulty) params.difficulty = filters.difficulty
  // if (filters.cookTimeRange) params.cookTimeRange = filters.cookTimeRange
  
  return params
}

// 获取食谱列表
const fetchRecipeList = async (params: API.RecipeQueryRequest = baseSearchParams) => {
  try {
    isLoading.value = true

    // 记录最近一次查询参数
    lastSearchParams.value = { ...params }
    
    // 检查缓存
    const cacheKey = getCacheKey(params)
    const cached = searchCache.get(cacheKey)
    
    if (cached && isCacheValid(cached.timestamp)) {
      console.log('使用缓存数据')
      recipeList.value = cached.data
      isLoading.value = false
      return
    }
    
    // API请求
    const res = await listRecipes(params)
    
    if (res.data.code === 0 && res.data.data) {
      const recipes = res.data.data.records || []
      recipeList.value = recipes as API.RecipeVO[]
      
      // 更新缓存
      searchCache.set(cacheKey, {
        data: recipes,
        timestamp: Date.now()
      })
      
      console.log(`获取到 ${recipes.length} 个食谱`)
    } else {
      message.error(res.data.message || '获取食谱列表失败')
      recipeList.value = []
    }
  } catch (error) {
    console.error('获取食谱列表失败:', error)
    message.error('获取食谱列表失败，请稍后重试')
    recipeList.value = []
  } finally {
    isLoading.value = false
  }
}

// 搜索事件处理
const handleSearch = (filters: FilterState) => {
  console.log('执行搜索:', filters)
  const searchParams = buildSearchParams(filters)
  lastSearchParams.value = { ...searchParams }
  fetchRecipeList(searchParams)
}

// 筛选条件变化处理（用于实时反馈，但不立即搜索）
const handleFilterChange = (filters: FilterState) => {
  console.log('筛选条件变化:', filters)
  // 这里可以添加一些UI反馈，比如显示筛选条件数量等
}

// 清除筛选条件
const handleClearFilters = () => {
  if (searchBarRef.value) {
    searchBarRef.value.clearAll()
  }
}

// 删除后刷新列表并清理缓存
const handleDelete = async (recipeId: number) => {
  clearCache()
  recipeList.value = recipeList.value.filter((item) => item.id !== recipeId)
  await fetchRecipeList(lastSearchParams.value && Object.keys(lastSearchParams.value).length
    ? lastSearchParams.value
    : baseSearchParams)
}

// 清除缓存（当有新食谱添加或更新时调用）
const clearCache = () => {
  searchCache.clear()
  console.log('缓存已清除')
}

// 监听登录用户切换，清空缓存并重新加载其食谱列表
watch(() => userLogin.loginUser?.id, async (newUserId, oldUserId) => {
  if (newUserId === oldUserId) return
  baseSearchParams.userId = newUserId
  clearCache()
  recipeList.value = []
  lastSearchParams.value = { ...baseSearchParams }
  if (newUserId) {
    await fetchRecipeList({ ...baseSearchParams })
  }
})

// 创建食谱按钮点击处理
const handleCreateRecipe = () => {
  router.push('/recipe/create')
}

// 组件挂载时获取初始数据
onMounted(() => {
  lastSearchParams.value = { ...baseSearchParams }
  fetchRecipeList()
})

// 暴露方法供父组件调用
defineExpose({
  refresh: () => fetchRecipeList(),
  clearCache,
  clearFilters: handleClearFilters
})
</script>

<style lang="less" scoped>
#recipe-gallery {
  max-width: 1400px;
  margin: 0 auto;
  padding: 32px 24px;

  .page-header {
    margin-bottom: 40px;
    text-align: center;

    .page-title {
      font-size: 36px;
      font-weight: 800;
      color: #2c3e50;
      margin-bottom: 12px;
      letter-spacing: -0.5px;
    }

    .page-subtitle {
      font-size: 16px;
      color: #666;
      max-width: 600px;
      margin: 0 auto;
    }
  }

  .search-section {
    display: flex;
    gap: 20px;
    margin-bottom: 32px;
    align-items: flex-start;

    .search-bar {
      flex: 1;
    }

    .create-recipe-btn {
      height: 52px;
      border-radius: 26px;
      padding: 0 32px;
      font-size: 16px;
      font-weight: 600;
      background: linear-gradient(135deg, #ff7a00 0%, #ff9500 100%);
      border: none;
      box-shadow: 0 8px 20px rgba(255, 122, 0, 0.25);
      display: flex;
      align-items: center;
      gap: 8px;
      transition: all 0.3s ease;

      &:hover {
        transform: translateY(-2px);
        box-shadow: 0 12px 28px rgba(255, 122, 0, 0.35);
        background: linear-gradient(135deg, #ff851a 0%, #ffa033 100%);
      }
      
      &:active {
        transform: translateY(0);
      }
    }
  }
  
  .loading-container {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    padding: 100px 0;
    
    .loading-text {
      margin-top: 16px;
      color: #999;
      font-size: 14px;
    }
    
    :deep(.ant-spin-dot-item) {
      background-color: #ff7a00;
    }
  }
  
  .empty-state {
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 80px 20px;
    background: #fff;
    border-radius: 24px;
    box-shadow: 0 4px 20px rgba(0,0,0,0.02);
    
    :deep(.ant-empty) {
      .ant-empty-description {
        color: #999;
        font-size: 15px;
        margin-bottom: 24px;
      }
      
      .ant-btn-primary {
        height: 40px;
        border-radius: 20px;
        padding: 0 24px;
        background: #ff7a00;
        border-color: #ff7a00;
        box-shadow: 0 4px 12px rgba(255, 122, 0, 0.2);
        
        &:hover {
          background: rgba(255, 122, 0, 0.9);
          border-color: rgba(255, 122, 0, 0.9);
          transform: translateY(-1px);
        }
      }
    }
  }
}

// 响应式适配
@media (max-width: 768px) {
  #recipe-gallery {
    padding: 16px;
    
    .page-header {
      margin-bottom: 24px;
      
      .page-title {
        font-size: 28px;
      }
    }

    .search-section {
      flex-direction: column;
      gap: 16px;
      
      .create-recipe-btn {
        width: 100%;
        height: 44px;
        justify-content: center;
      }
    }
    
    .loading-container,
    .empty-state {
      padding: 40px 16px;
    }
  }
}

@media (max-width: 480px) {
  #recipe-gallery {
    padding: 12px;
    
    .search-section {
      gap: 12px;
    }
    
    .loading-container,
    .empty-state {
      padding: 30px 12px;
    }
  }
}
</style>
