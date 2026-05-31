<template>
  <div class="recipe-detail">
    <a-row :gutter="[24, 0]">
      <!-- 左侧图片区域 -->
      <a-col :span="12" class="image-column">
        
          <PictureUpload :recipeId="recipeId" :url="recipe?.coverKey" :onSuccess="updateCover" :dynamicHeight="true"/>
        
      </a-col>

      <!-- 右侧内容区域 -->
      <a-col :span="12" class="recipe-content">
        <div class="recipe-content-scrollable">
          <div class="recipe-header">
            <div class="recipe-meta">
              <!-- 分类独立一行 -->
              <div class="recipe-category-row" v-if="recipe?.category">
                <span class="recipe-category">{{ recipe?.category }}</span>
              </div>
              
              <!-- 标签独立一行 -->
              <div class="recipe-tags-row" v-if="displayTags.length > 0">
                <div class="recipe-tags">
                  <span v-for="tag in displayTags" :key="tag" class="recipe-tag">{{ tag }}</span>
                </div>
              </div>
            </div>
            <h1 class="recipe-title">{{ recipe?.name }}</h1>

            <!-- <div class="recipe-rating">
              <a-rate :default-value="5" disabled />
              <span class="review-count">120 Reviews</span>
            </div> -->
          </div>

          <p class="recipe-description">
            {{ displayIntroduction }}
          </p>
          <div class="segmented-container">
            <a-segmented
              v-model:value="switchFlag"
              block
              :options="options"
              @change="handleSegmentedChange"
            />
            <div class="seperate"></div>

            <!-- 统一的内容容器，确保两个组件高度一致 -->
            <div class="content-container">
              <IngredientList
                v-if="switchFlag === 'IngredientList'"
                :ingredientList="customIngredients"
              />
              <div
                v-if="switchFlag === 'RecipeStepList'"
                class="recipe-step-preview-container"
              >
              <!-- 加载状态 -->
              <div v-if="recipeStepStore.isLoadingFromServer" class="loading-container">
                <a-spin size="large" tip="正在获取最新菜谱数据..." />
              </div>

              <!-- 错误状态 -->
              <div
                v-else-if="recipeStepStore.loadError && !recipeStepStore.hasData"
                class="error-container"
              >
                <a-result
                  status="error"
                  :title="recipeStepStore.loadError"
                  sub-title="请检查网络连接后重试"
                >
                  <template #extra>
                    <a-button type="primary" @click="fecthRecipe">重新加载</a-button>
                  </template>
                </a-result>
              </div>

              <!-- 正常流程图 -->
              <RecipeStepFlow
                v-else
                :recipeList="recipeStepList"
                mode="preview"
                height="250px"
                :showToolbar="false"
                :editable="false"
                @nodeClick="handlePreviewNodeClick"
                style="width: 100%; height: 100%"
              />
              </div>
            </div>

            <div class="action-buttons-container">
              <a-button class="action-button action-button--edit" @click="handleEditClick">
                编辑<EditOutlined />
              </a-button>
              <a-button
                class="action-button action-button--details"
                @click="handleViewDetailsClick"
              >
                查看详情<EllipsisOutlined />
              </a-button>
              <a-button
                class="action-button action-button--cart"
                @click="handleAddToCart"
                :loading="addingToCart"
              >
                加入购物车<ShoppingCartOutlined />
              </a-button>
            </div>
          </div>
        </div>
      </a-col>
    </a-row>

    <div class="pop-window">
      <!-- 添加食材详情弹窗 -->
      <IngredientDetailModal
        :visible="modalVisible"
        :mode="modalMode"
        :ingredients="customIngredients"
        :editable="modalMode === 'edit'"
        @close="handleModalClose"
        @save="handleIngredientsSave"
      />

      <RecipeStepDetail
        :visible="recipeStepVisible"
        :mode="recipeStepMode"
        :recipeStepList="recipeStepList"
        :editable="recipeStepMode === 'edit'"
        @close="handleModalClose"
        @save="handleRecipeStepSave"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, onBeforeUnmount, watch, reactive, ref, computed } from 'vue'
import { Row, Col, Button, Rate, message, Table } from 'ant-design-vue'
import { useRoute, useRouter } from 'vue-router'
import { get } from 'lodash-es'
import defaultCoverUrlPath from '@/assest/images/DefaultImage.jpg'
import IngredientList from '@/components/recipe/IngredientList.vue'
import { EditOutlined, EllipsisOutlined, ShoppingCartOutlined } from '@ant-design/icons-vue'
import IngredientDetailModal from '@/components/recipe/IngredientDetailModal.vue'
import RecipeStepDetail from '@/views/recipe/RecipeStepDetail.vue'
import RecipeStepFlow from '@/components/recipe/RecipeStepFlow.vue'
import { useRecipeStepStore } from '@/stores/recipeStepStore'
import PictureUpload from '@/components/common/PictureUpload.vue'

const router = useRouter()
const route = useRoute()
const recipeStepStore = useRecipeStepStore()
const options = [
  { label: '食材清单', value: 'IngredientList' },
  { label: '详细步骤', value: 'RecipeStepList' },
]
const recipe = ref<any>()
const switchFlag = ref(options[0].value)
const defaultCoverUrl = ref<string>(defaultCoverUrlPath)
const customIngredients = ref<any[]>([])
const recipeId = Array.isArray(route.params?.id) ? route.params.id[0] : route.params?.id || ''
const addingToCart = ref(false)

//步骤弹窗
// 添加弹窗相关的响应式数据
const recipeStepVisible = ref(false)
const recipeStepMode = ref<'edit' | 'view'>('view')

// 使用计算属性从 Store 中获取步骤列表，确保数据同步
const recipeStepList = computed(() => {
  return recipeStepStore.hasData ? [...recipeStepStore.recipeSteps] : []
})

const handleRecipeStepSave = (updatedStepList: any[]) => {
  // 这里可以调用API保存到后端
  console.log('保存的步骤数据:', updatedStepList)
  // 数据已经通过 Store 管理，不需要额外处理
}

//原材料弹窗
// 添加弹窗相关的响应式数据
const modalVisible = ref(false)
const modalMode = ref<'edit' | 'view'>('view')

// 添加按钮点击事件处理
const handleEditClick = () => {
  if (switchFlag.value == 'IngredientList') {
    modalMode.value = 'edit'
    modalVisible.value = true
  } else {
    recipeStepMode.value = 'edit'
    recipeStepVisible.value = true
  }
}

const handleViewDetailsClick = () => {
  if (switchFlag.value == 'IngredientList') {
    modalMode.value = 'view'
    modalVisible.value = true
  } else {
    recipeStepMode.value = 'view'
    recipeStepVisible.value = true
  }
}

const handleModalClose = () => {
  if (switchFlag.value == 'IngredientList') {
    modalVisible.value = false
  } else {
    recipeStepVisible.value = false
  }
}

// 添加到购物车处理函数
const handleAddToCart = async () => {
  if (!recipe.value || !customIngredients.value || customIngredients.value.length === 0) {
    message.warning('该菜谱暂无食材信息，无法添加到购物车')
    return
  }

  addingToCart.value = true
  try {
    // 动态导入购物清单API
    const { batchAddFromRecipe } = await import('@/api/shoppingListController')
    
    // 调用批量添加API
    const response = await batchAddFromRecipe({
      recipeId: recipeId,
      servingsMultiplier: 1.0 // 默认1人份
    })
    
    if (response.data.code === 0) {
      const addedCount = response.data.data || 0
      if (addedCount > 0) {
        message.success(`成功添加 ${addedCount} 种食材到购物车！`)
      } else {
        message.info('没有新的食材需要添加到购物车')
      }
    } else {
      message.error(response.data.message || '添加到购物车失败')
    }
  } catch (error) {
    console.error('添加到购物车失败:', error)
    message.error('添加到购物车失败，请稍后重试')
  } finally {
    addingToCart.value = false
  }
}

const handleIngredientsSave = async (ingredients: any[]) => {
  try {
    // 显示加载状态
    const loadingMessage = message.loading('正在保存食材数据...', 0)
    
    // 添加详细的调试日志
    console.log('=== 食材保存调试信息 ===')
    console.log('所有食材数据:', ingredients)
    
    // 检查每个食材的关键字段
    ingredients.forEach((ingredient, index) => {
      console.log(`食材${index + 1}:`, {
        name: ingredient.name,
        recipeIngredientId: ingredient.recipeIngredientId,
        isExisting: ingredient.isExisting,
        ingredientId: ingredient.ingredientId,
        判断结果: ingredient.recipeIngredientId ? '更新' : '新增'
      })
    })
    
    // 🛡️ 防御性数据分类逻辑
    const newIngredients = ingredients.filter(ingredient => {
      // 如果有 recipeIngredientId，肯定是更新操作
      if (ingredient.recipeIngredientId) return false
      
      // 如果没有 ingredientId，肯定是新增操作
      if (!ingredient.ingredientId) return true
      
      // 如果有 ingredientId 但没有 recipeIngredientId，检查是否与现有食材重复
      const isDuplicate = ingredients.some(other => 
        other !== ingredient && 
        other.ingredientId === ingredient.ingredientId && 
        other.recipeIngredientId
      )
      
      return !isDuplicate
    })
    
    const updateIngredients = ingredients.filter(ingredient => 
      ingredient.recipeIngredientId
    )
    
    // 🔍 数据一致性验证
    const duplicateCheck = new Set()
    const duplicates: any[] = []
    
    ingredients.forEach(ingredient => {
      const key = `${ingredient.ingredientId}-${ingredient.recipeIngredientId || 'new'}`
      if (duplicateCheck.has(key)) {
        duplicates.push(ingredient)
      } else {
        duplicateCheck.add(key)
      }
    })
    
    if (duplicates.length > 0) {
      console.warn('⚠️ 发现重复的食材数据:', duplicates)
    }
    
    console.log('📊 数据分类结果:')
    console.log('新增食材数量:', newIngredients.length)
    console.log('新增食材详情:', newIngredients.map(ing => ({
      name: ing.name,
      ingredientId: ing.ingredientId,
      recipeIngredientId: ing.recipeIngredientId
    })))
    console.log('更新食材数量:', updateIngredients.length)
    console.log('更新食材详情:', updateIngredients.map(ing => ({
      name: ing.name,
      ingredientId: ing.ingredientId,
      recipeIngredientId: ing.recipeIngredientId
    })))
    
    const promises = []
    
    // 🔒 最终安全检查：确保没有重复的ingredientId在不同操作中
    const newIngredientIds = new Set(newIngredients.map(ing => ing.ingredientId).filter(Boolean))
    const updateIngredientIds = new Set(updateIngredients.map(ing => ing.ingredientId).filter(Boolean))
    
    const conflictIds = [...newIngredientIds].filter(id => updateIngredientIds.has(id))
    if (conflictIds.length > 0) {
      console.error('🚨 发现冲突的食材ID:', conflictIds)
      message.error('数据异常：同一食材不能同时进行新增和更新操作')
      return
    }
    
    // 处理新增食材
    if (newIngredients.length > 0) {
      console.log('🆕 准备新增食材:', newIngredients.length, '个')
      const { batchAddIngredientsToRecipe } = await import('@/api/recipeIngredientsController')
      
      const newIngredientRequests = newIngredients.map(ingredient => ({
        recipeId: recipeId,
        ingredientId: ingredient.ingredientId || null,
        quantity: parseFloat(ingredient.quantity) || 0,
        unit: ingredient.unit || 'g',
        category: ingredient.category || 'main',
        note: ingredient.note || '',
        isOptional: ingredient.isOptional || false,
        sortOrder: 0
      }))
      
      console.log('📤 新增食材请求数据:', newIngredientRequests)
      
      promises.push(
        batchAddIngredientsToRecipe({
          recipeId: recipeId,
          ingredients: newIngredientRequests
        } as any)
      )
    }
    
    // 处理更新食材
    if (updateIngredients.length > 0) {
      console.log('🔄 准备更新食材:', updateIngredients.length, '个')
      const { updateRecipeIngredient } = await import('@/api/recipeIngredientsController')
      
      const updatePromises = updateIngredients.map(ingredient => {
        console.log(`📤 更新食材请求: ${ingredient.name} (ID: ${ingredient.recipeIngredientId})`)
        return updateRecipeIngredient({
          id: ingredient.recipeIngredientId,
          quantity: parseFloat(ingredient.quantity) || 0,
          unit: ingredient.unit || 'g',
          note: ingredient.note || '',
          category: ingredient.category || 'main',
          isOptional: ingredient.isOptional || false
        } as any)
      })
      
      promises.push(...updatePromises)
    }
    
    // 等待所有请求完成
    const responses = await Promise.all(promises)
    
    loadingMessage()
    
    // 检查所有响应是否成功
    const allSuccess = responses.every(response => response.data?.code === 0)
    
    if (allSuccess) {
      // 保存成功
      customIngredients.value = ingredients
      modalVisible.value = false
      message.success('食材数据保存成功！')
      
      // 重新加载菜谱数据以获取最新的食材信息
      await fecthRecipe()
    } else {
      const failedResponses = responses.filter(response => response.data?.code !== 0)
      const errorMessages = failedResponses.map(response => response.data?.message || '未知错误').join(', ')
      message.error(`保存失败: ${errorMessages}`)
    }
  } catch (error) {
    console.error('保存食材数据失败:', error)
    message.error('保存食材数据失败，请稍后重试')
  }
}
const handleSegmentedChange = (value: string) => {
  switchFlag.value = value
  console.log('switch flag', switchFlag.value)
}

// 预览节点点击事件
const handlePreviewNodeClick = (node: any) => {
  console.log('Preview node clicked:', node)
  // 可以在这里添加预览节点点击的逻辑，比如高亮显示等
}

// 计算属性：处理简介显示
const displayIntroduction = computed(() => {
  const introduction = recipe.value?.introduction
  if (!introduction || introduction.trim() === '') {
    return '这是一道美味的菜品，制作简单，营养丰富，适合家庭日常享用。'
  }
  return introduction
})

// 计算属性：处理标签显示
const displayTags = computed(() => {
  const tags = recipe.value?.tags
  
  // 检查 tags 是否存在
  if (!tags) {
    return []
  }
  
  // 如果是数组，直接返回
  if (Array.isArray(tags)) {
    return tags.filter((tag: any) => tag && typeof tag === 'string' && tag.trim() !== '')
  }
  
  // 如果是字符串
  if (typeof tags === 'string') {
    const trimmedTags = tags.trim()
    if (trimmedTags === '') {
      return []
    }
    
    // 尝试解析JSON数组格式：["家常菜","快手菜","下饭菜"]
    if (trimmedTags.startsWith('[') && trimmedTags.endsWith(']')) {
      try {
        const parsedTags = JSON.parse(trimmedTags)
        if (Array.isArray(parsedTags)) {
          return parsedTags.filter((tag: any) => tag && typeof tag === 'string' && tag.trim() !== '')
        }
      } catch (error) {
        console.warn('解析标签JSON失败:', error)
      }
    }
    
    // 如果不是JSON格式，按传统分隔符处理
    return trimmedTags.split(/[,;\s|]+/)
      .map((tag: string) => tag.trim())
      .filter((tag: string) => tag.length > 0)
  }
  
  return []
})
//根据id查询菜谱 - 直接调用正确的API接口
const fecthRecipe = async () => {
  try {
    console.log('🔄 开始从服务器获取菜谱数据...')

    // 动态导入API函数
    const { getRecipeWithIngredients, getRecipeSteps } = await import('@/api/recipeController')

    // 并行获取菜谱详情和步骤信息
    const [recipeResponse, stepsResponse] = await Promise.all([
      getRecipeWithIngredients({ id: recipeId }),
      getRecipeSteps({ recipeId: recipeId })
    ])

    // 处理菜谱基本信息和食材
    if (recipeResponse.data.code === 0 && recipeResponse.data.data) {
      recipe.value = recipeResponse.data.data
      
      // 处理食材数据
      if (recipeResponse.data.data?.ingredients && Array.isArray(recipeResponse.data.data.ingredients)) {
        customIngredients.value = recipeResponse.data.data.ingredients.map((ingredient: any, index: number) => ({
          key: (index + 1).toString(),
          name: ingredient.ingredientName || ingredient.name || '未知食材',
          amount: `${ingredient.quantity || 0}${ingredient.unit || ''}`,
          quantity: ingredient.quantity || 0,
          unit: ingredient.unit || 'g',
          category: ingredient.category || 'main',
          note: ingredient.note || '',
          isOptional: ingredient.isOptional || false,
          ingredientId: ingredient.ingredientId, // 食材ID，用于标识食材
          recipeIngredientId: ingredient.id, // recipe_ingredients表的主键ID，用于更新操作
          isExisting: true
        }))
        console.log('✅ 食材数据处理完成:', customIngredients.value)
      } else {
        customIngredients.value = []
        console.log('ℹ️ 该菜谱暂无食材信息')
      }
      
      console.log('✅ 菜谱基本信息加载成功:', recipeResponse.data.data)
    } else {
      message.error('获取菜谱信息失败')
      console.error('❌ 获取菜谱信息失败:', recipeResponse.data.message)
      return
    }

    // 处理步骤信息
    if (stepsResponse.data.code === 0 && stepsResponse.data.data) {
      // 将步骤数据更新到Store中
      recipeStepStore.loadRecipeSteps(recipeId, stepsResponse.data.data)
      console.log('✅ 菜谱步骤信息加载成功:', stepsResponse.data.data)
    } else {
      console.warn('⚠️ 获取菜谱步骤失败，可能该菜谱暂无步骤信息')
      // 清空步骤数据
      recipeStepStore.loadRecipeSteps(recipeId, [])
    }

    console.log('✅ 菜谱数据加载完成')
  } catch (error) {
    console.error('❌ 获取菜谱数据异常:', error)
    message.error('获取菜谱数据失败，请稍后重试')
  }
}
 const updateCover = (coverKey: string) => {
   if (recipe.value) {
     recipe.value.coverKey = coverKey
   }
 }

onMounted(() => {
  console.log('📍 进入菜谱详情页面，菜谱ID:', recipeId)
  fecthRecipe()

  console.log('🔍 当前Store状态:', recipeStepStore.getCurrentInfo())
})

// 监听路由参数变化，如果菜谱ID改变，重新加载数据
watch(
  () => route.params.id,
  (newId, oldId) => {
    if (newId !== oldId && newId) {
      console.log(`🔄 菜谱ID变化: ${oldId} → ${newId}`)
      fecthRecipe()
    }
  },
  { immediate: false },
)

// 离开页面时清空Store中的数据
onBeforeUnmount(() => {
  console.log('📤 离开菜谱详情页面，清空Store数据')
  console.log('🔍 清空前Store状态:', recipeStepStore.getCurrentInfo())
  recipeStepStore.clearCurrentData()
  console.log('🔍 清空后Store状态:', recipeStepStore.getCurrentInfo())
})
</script>

<style scoped>
.recipe-detail {
  padding: 32px;
  max-width: 1200px;
  margin: 24px auto;
}

.image-column {
  display: flex;
  align-items: center;
  justify-content: center;
}

.recipe-image-container {
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.12);
  transition: transform 0.3s ease;
}

.recipe-image-container:hover {
  transform: translateY(-5px);
}

.recipe-image {
  width: 100%;
  height: auto;
  display: block;
  transition: transform 0.5s ease;
}

.recipe-image-container:hover .recipe-image {
  transform: scale(1.03);
}

.recipe-content {
  padding-left: 32px;
  height: 600px; /* 固定高度 */
  overflow: hidden;
}

.recipe-content-scrollable {
  height: 100%;
  overflow-y: auto;
  padding-right: 8px;
  display: flex;
  flex-direction: column;
}

.recipe-content-scrollable::-webkit-scrollbar {
  width: 6px;
}

.recipe-content-scrollable::-webkit-scrollbar-track {
  background: #f1f1f1;
  border-radius: 3px;
}

.recipe-content-scrollable::-webkit-scrollbar-thumb {
  background: #c1c1c1;
  border-radius: 3px;
}

.recipe-content-scrollable::-webkit-scrollbar-thumb:hover {
  background: #a8a8a8;
}

.recipe-header {
  margin-bottom: 24px;
}

.recipe-meta {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-bottom: 8px;
}

.recipe-category-row {
  display: flex;
  align-items: center;
}

.recipe-tags-row {
  display: flex;
  align-items: center;
}

.recipe-category {
  font-size: 14px;
  color: #ff7a00;
  text-transform: uppercase;
  letter-spacing: 1px;
  font-weight: 600;
  padding: 4px 12px;
  background-color: rgba(255, 122, 0, 0.1);
  border-radius: 20px;
}

.recipe-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
}

.recipe-tag {
  font-size: 12px;
  color: #666;
  padding: 4px 10px;
  background-color: #f5f5f5;
  border-radius: 16px;
  border: 1px solid #e8e8e8;
  transition: all 0.2s ease;
  white-space: nowrap;
  font-weight: 500;
}

.recipe-tag:hover {
  background-color: #e8f4fd;
  border-color: #91caff;
  color: #1677ff;
  transform: translateY(-1px);
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.08);
}

.recipe-title {
  font-size: 42px;
  font-weight: 700;
  margin-bottom: 16px;
  color: #222;
  line-height: 1.2;
}

.recipe-rating {
  display: flex;
  align-items: center;
  margin-bottom: 16px;
}

.ant-rate {
  margin-right: 12px;
  color: #ffb400;
}

.review-count {
  color: #888;
  font-size: 14px;
}

.recipe-description {
  color: #555;
  line-height: 1.8;
  margin-bottom: 24px;
  font-size: 16px;
  padding-right: 16px;
}

.recipe-details {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px 0;
  border-top: 1px solid #f0f0f0;
  border-bottom: 1px solid #f0f0f0;
  margin-bottom: 32px;
}

.serving-info {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.serves-text {
  color: #666;
  margin: 0;
  font-size: 15px;
}

.servings-control {
  display: flex;
  align-items: center;
}

.quantity-btn {
  width: 36px;
  height: 36px;
  padding: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: white;
  color: #333;
  border: 1px solid #ddd;
  border-radius: 6px;
  transition: all 0.2s ease;
  font-size: 18px;
}

.quantity-btn:hover {
  background-color: #f5f5f5;
  border-color: #ccc;
}

.quantity {
  padding: 0 20px;
  font-size: 18px;
  font-weight: 500;
}

.price-container {
  position: relative;
}

.price {
  font-size: 32px;
  font-weight: 700;
  color: #222;
  position: relative;
}

.price::before {
  content: '';
  position: absolute;
  bottom: 6px;
  left: 0;
  width: 100%;
  height: 8px;
  background-color: rgba(255, 122, 0, 0.15);
  z-index: -1;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .recipe-detail {
    padding: 16px;
    margin: 16px;
  }

  .recipe-title {
    font-size: 32px;
  }

  .recipe-content {
    padding-left: 0;
    margin-top: 24px;
    height: 500px; /* 移动端稍微降低高度 */
  }

  .section-title {
    font-size: 18px;
  }

  .ingredients-table :deep(.ant-table-thead > tr > th),
  .ingredients-table :deep(.ant-table-tbody > tr > td) {
    padding: 8px 12px;
    font-size: 14px;
  }

  .recipe-details {
    flex-direction: column;
    align-items: flex-start;
    gap: 16px;
  }
}

.seperate {
  margin-top: 16px;
  margin-bottom: 16px;
  border: #ddd 0.5px solid;
}

/* 统一内容容器样式 */
.content-container {
  width: 100%;
  height: 250px;
  min-height: 250px;
  margin-bottom: 24px; /* 与按钮的统一间距 */
  display: flex;
  flex-direction: column;
}

/* Action Buttons Container */
.action-buttons-container {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
  gap: 8px; /* 减小间距以适应3个按钮 */
  margin-top: 0; /* 移除顶部边距，因为内容容器已经有了底部边距 */
}

/* Base Action Button Styles */
.action-button {
  flex: 1; /* 让按钮平均分配宽度 */
  height: 48px;
  font-size: 14px; /* 减小字体以适应更多按钮 */
  font-weight: 600;
  border-radius: 12px;
  border: 2px solid transparent;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px; /* 减小图标和文字间距 */
  position: relative;
  overflow: hidden;
}

/* Edit Button - Left Aligned Orange */
.action-button--edit {
  background: #ff7a00;
  border-color: #ff7a00;
  color: #ffffff;
  box-shadow: 0 4px 12px rgba(255, 122, 0, 0.25);
}

.action-button--edit:hover {
  background: #e66d00;
  border-color: #e66d00;
  color: #ffffff;
  transform: translateY(-2px);
  box-shadow: 0 8px 20px rgba(255, 122, 0, 0.35);
}

.action-button--edit:active {
  background: #cc5f00;
  border-color: #cc5f00;
  transform: translateY(0);
  box-shadow: 0 4px 12px rgba(255, 122, 0, 0.25);
}

.action-button--edit:focus {
  background: #ff7a00;
  border-color: #ff7a00;
  color: #ffffff;
  box-shadow: 0 0 0 3px rgba(255, 122, 0, 0.2);
}

/* View Details Button - Right Aligned Orange Outline */
.action-button--details {
  background: #ffffff;
  border-color: #ff7a00;
  color: #ff7a00;
  box-shadow: 0 2px 8px rgba(255, 122, 0, 0.1);
}

.action-button--details:hover {
  background: #ff7a00;
  border-color: #ff7a00;
  color: #ffffff;
  transform: translateY(-2px);
  box-shadow: 0 8px 20px rgba(255, 122, 0, 0.25);
}

.action-button--details:active {
  background: #e66d00;
  border-color: #e66d00;
  color: #ffffff;
  transform: translateY(0);
  box-shadow: 0 4px 12px rgba(255, 122, 0, 0.25);
}

.action-button--details:focus {
  background: #ffffff;
  border-color: #ff7a00;
  color: #ff7a00;
  box-shadow: 0 0 0 3px rgba(255, 122, 0, 0.2);
}

/* Cart Button - Green Gradient */
.action-button--cart {
  background: linear-gradient(135deg, #52c41a 0%, #73d13d 100%);
  border-color: #52c41a;
  color: #ffffff;
  box-shadow: 0 4px 12px rgba(82, 196, 26, 0.25);
}

.action-button--cart:hover {
  background: linear-gradient(135deg, #389e0d 0%, #52c41a 100%);
  border-color: #389e0d;
  color: #ffffff;
  transform: translateY(-2px);
  box-shadow: 0 8px 20px rgba(82, 196, 26, 0.35);
}

.action-button--cart:active {
  background: linear-gradient(135deg, #237804 0%, #389e0d 100%);
  border-color: #237804;
  transform: translateY(0);
  box-shadow: 0 4px 12px rgba(82, 196, 26, 0.25);
}

.action-button--cart:focus {
  background: linear-gradient(135deg, #52c41a 0%, #73d13d 100%);
  border-color: #52c41a;
  color: #ffffff;
  box-shadow: 0 0 0 3px rgba(82, 196, 26, 0.2);
}

/* Icon Styling */
.action-button .anticon {
  font-size: 18px;
  transition: transform 0.2s ease;
}

.action-button:hover .anticon {
  transform: scale(1.1);
}

/* Responsive Design for Action Buttons */
@media (max-width: 768px) {
  .action-buttons-container {
    flex-direction: column;
    gap: 12px;
  }

  .action-button {
    width: 100%;
    height: 44px;
    font-size: 15px;
    gap: 8px;
  }

  .action-button .anticon {
    font-size: 16px;
  }
}

@media (max-width: 480px) {
  .action-button {
    font-size: 13px;
    height: 40px;
  }
  
  .action-button .anticon {
    font-size: 14px;
  }
}

.pop-window {
  border: #222;
}

/* 预览容器样式 */
.recipe-step-preview-container {
  display: flex;
  flex-direction: column;
  gap: 12px;
  width: 100%;
  height: 100%; /* 继承父容器的高度 */
  flex: 1; /* 填充剩余空间 */
}

/* 加载状态容器 */
.loading-container {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
  background: #fafafa;
  border-radius: 8px;
}

/* 错误状态容器 */
.error-container {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
  background: #fafafa;
  border-radius: 8px;
}

.preview-hint {
  background: linear-gradient(135deg, #fff7ed 0%, #ffedd5 100%);
  border: 1px solid #fed7aa;
  border-radius: 8px;
  padding: 12px 16px;
  text-align: center;
  margin-top: 8px;
}

.hint-text {
  margin: 0;
  color: #9a3412;
  font-size: 14px;
  font-weight: 500;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
}

.hint-icon {
  font-size: 16px;
  animation: pulse 2s infinite;
}

@keyframes pulse {
  0%,
  100% {
    transform: scale(1);
  }
  50% {
    transform: scale(1.1);
  }
}

/* 预览模式下的特殊样式 */
.recipe-step-preview-container :deep(.vue-flow__background) {
  background-color: #fffbf7;
}

.recipe-step-preview-container :deep(.vue-flow__node) {
  cursor: pointer;
  /* 移除transform transition，避免与组件内部样式冲突 */
}

/* 移除预览模式的hover transform，让组件自己处理悬停效果 */

/* 响应式设计 */
@media (max-width: 768px) {
  .preview-hint {
    padding: 10px 12px;
  }

  .hint-text {
    font-size: 13px;
    flex-direction: column;
    gap: 4px;
  }

  .hint-icon {
    font-size: 14px;
  }
}
</style>
