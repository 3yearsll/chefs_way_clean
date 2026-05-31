<template>
  <div class="recipe-selector">
    <!-- 搜索栏 -->
    <div class="search-section">
      <a-input-search
        v-model:value="searchKeyword"
        placeholder="搜索菜谱名称"
        @search="handleSearch"
        allow-clear
        class="search-input"
      />
    </div>

    <!-- 菜谱列表 -->
    <a-spin :spinning="loading">
      <div class="recipe-list">
        <div
          v-for="recipe in recipeList"
          :key="recipe.id"
          class="recipe-item"
          @click="selectRecipe(recipe)"
        >
          <div class="recipe-content">
            <div class="recipe-info">
              <div class="recipe-name">{{ recipe.name }}</div>
              <div class="recipe-meta">
                <a-tag v-if="recipe.category" size="small">
                  {{ recipe.category }}
                </a-tag>
                <span class="recipe-servings">{{ recipe.servings || 2 }}人份</span>
              </div>
              <div v-if="recipe.introduction" class="recipe-intro">
                {{ recipe.introduction }}
              </div>
            </div>
            
            <div class="recipe-actions">
              <a-button type="primary" size="small">
                选择此菜谱
              </a-button>
            </div>
          </div>
        </div>
      </div>
    </a-spin>

    <!-- 分页 -->
    <div v-if="!loading && recipeList.length > 0" class="pagination-section">
      <a-pagination
        v-model:current="pagination.current"
        v-model:page-size="pagination.pageSize"
        :total="pagination.total"
        :show-size-changer="false"
        :show-quick-jumper="false"
        size="small"
        @change="loadRecipes"
      />
    </div>

    <!-- 空状态 -->
    <div v-if="!loading && recipeList.length === 0" class="empty-state">
      <a-empty description="没有找到菜谱" />
    </div>

    <!-- 人份数调整模态框 -->
    <a-modal
      v-model:visible="showServingsModal"
      title="选择人份数"
      @ok="confirmSelection"
      @cancel="showServingsModal = false"
      width="400px"
    >
      <div class="servings-selector">
        <p>您选择的菜谱：<strong>{{ selectedRecipe?.name }}</strong></p>
        <p>原菜谱人份数：{{ selectedRecipe?.servings || 2 }}人份</p>
        
        <a-form layout="vertical">
          <a-form-item label="需要的人份数">
            <a-input-number
              v-model:value="targetServings"
              :min="1"
              :max="20"
              :step="1"
              style="width: 100%"
            />
          </a-form-item>
          
          <a-form-item label="倍数" help="食材数量将按此倍数调整">
            <a-input-number
              v-model:value="servingsMultiplier"
              :min="0.1"
              :max="10"
              :step="0.1"
              :precision="1"
              style="width: 100%"
              readonly
            />
          </a-form-item>
        </a-form>
        
        <a-alert
          :message="`食材数量将按 ${servingsMultiplier}x 倍数调整`"
          type="info"
          show-icon
        />
      </div>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { message } from 'ant-design-vue'
import { listRecipes } from '@/api/recipeController'

interface Emits {
  (e: 'select', recipeId: number, servingsMultiplier: number): void
}

const emit = defineEmits<Emits>()

// 响应式数据
const loading = ref(false)
const searchKeyword = ref('')
const recipeList = ref<API.RecipeVO[]>([])
const selectedRecipe = ref<API.RecipeVO>()
const showServingsModal = ref(false)
const targetServings = ref(2)

// 分页配置
const pagination = reactive({
  current: 1,
  pageSize: 8,
  total: 0
})

// 计算属性
const servingsMultiplier = computed(() => {
  if (!selectedRecipe.value?.servings) return 1
  return Number((targetServings.value / selectedRecipe.value.servings).toFixed(1))
})

// 数据加载方法
const loadRecipes = async () => {
  loading.value = true
  try {
    const params: API.RecipeQueryRequest = {
      current: pagination.current,
      pageSize: pagination.pageSize
    }
    
    if (searchKeyword.value) {
      params.name = searchKeyword.value
    }

    const response = await listRecipes(params)
    
    if (response.data.code === 0 && response.data.data) {
      recipeList.value = response.data.data.records || []
      pagination.total = response.data.data.total || 0
    }
  } catch (error) {
    message.error('加载菜谱列表失败')
    console.error('Load recipes error:', error)
  } finally {
    loading.value = false
  }
}

// 事件处理方法
const handleSearch = () => {
  pagination.current = 1
  loadRecipes()
}

const selectRecipe = (recipe: API.RecipeVO) => {
  selectedRecipe.value = recipe
  targetServings.value = recipe.servings || 2
  showServingsModal.value = true
}

const confirmSelection = () => {
  if (!selectedRecipe.value) return
  
  emit('select', selectedRecipe.value.id!, servingsMultiplier.value)
  showServingsModal.value = false
}

// 生命周期
onMounted(() => {
  loadRecipes()
})

// 监听器
watch(searchKeyword, () => {
  handleSearch()
})
</script>

<style scoped lang="less">
.recipe-selector {
  .search-section {
    margin-bottom: 16px;
    
    .search-input {
      width: 100%;
    }
  }
  
  .recipe-list {
    max-height: 400px;
    overflow-y: auto;
    
    .recipe-item {
      border: 1px solid #f0f0f0;
      border-radius: 8px;
      padding: 12px;
      margin-bottom: 8px;
      cursor: pointer;
      transition: all 0.3s;
      
      &:hover {
        border-color: #1890ff;
        box-shadow: 0 2px 8px rgba(24, 144, 255, 0.1);
      }
      
      .recipe-content {
        display: flex;
        justify-content: space-between;
        align-items: flex-start;
        gap: 12px;
        
        .recipe-info {
          flex: 1;
          min-width: 0;
          
          .recipe-name {
            font-weight: 500;
            font-size: 14px;
            margin-bottom: 4px;
            word-break: break-word;
          }
          
          .recipe-meta {
            display: flex;
            align-items: center;
            gap: 8px;
            margin-bottom: 4px;
            flex-wrap: wrap;
            
            .recipe-servings {
              font-size: 12px;
              color: #8c8c8c;
            }
          }
          
          .recipe-intro {
            font-size: 12px;
            color: #8c8c8c;
            line-height: 1.4;
            display: -webkit-box;
            -webkit-line-clamp: 2;
            -webkit-box-orient: vertical;
            overflow: hidden;
          }
        }
        
        .recipe-actions {
          flex-shrink: 0;
        }
      }
    }
  }
  
  .pagination-section {
    margin-top: 16px;
    text-align: center;
  }
  
  .empty-state {
    padding: 40px 0;
    text-align: center;
  }
}

.servings-selector {
  .ant-alert {
    margin-top: 16px;
  }
}

@media (max-width: 576px) {
  .recipe-selector {
    .recipe-list .recipe-item .recipe-content {
      flex-direction: column;
      gap: 8px;
      
      .recipe-actions {
        align-self: stretch;
        
        .ant-btn {
          width: 100%;
        }
      }
    }
  }
}
</style>
