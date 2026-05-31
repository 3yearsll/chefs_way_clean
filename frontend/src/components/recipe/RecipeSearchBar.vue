<template>
  <div class="recipe-search-bar">
    <a-space :size="16" class="search-controls">
      <!-- 搜索输入框 -->
      <a-input
        v-model:value="searchText"
        placeholder="搜索食谱名称、介绍..."
        :loading="loading"
        allow-clear
        class="search-input"
        @input="handleSearchInput"
        @pressEnter="handleSearch"
        @clear="handleClear"
      >
        <template #prefix>
          <SearchOutlined class="search-icon" />
        </template>
      </a-input>

      <!-- 分类筛选 -->
      <a-select
        v-model:value="selectedCategory"
        placeholder="选择分类"
        allow-clear
        class="category-select"
        @change="handleCategoryChange"
      >
        <a-select-option value="">全部分类</a-select-option>
        <a-select-option
          v-for="category in categories"
          :key="category"
          :value="category"
        >
          {{ category }}
        </a-select-option>
      </a-select>

      <!-- 标签筛选 -->
      <a-select
        v-model:value="selectedTags"
        mode="multiple"
        placeholder="选择标签"
        allow-clear
        :max-tag-count="2"
        class="tags-select"
        @change="handleTagsChange"
      >
        <a-select-option
          v-for="tag in tags"
          :key="tag"
          :value="tag"
        >
          {{ tag }}
        </a-select-option>
      </a-select>

      <!-- 清除筛选按钮 -->
      <a-button
        v-if="hasActiveFilters"
        type="default"
        @click="handleClearAll"
        class="clear-button"
      >
        清除筛选
      </a-button>
    </a-space>

    <!-- 激活的筛选条件显示 -->
    <div v-if="hasActiveFilters" class="active-filters">
      <a-space :size="8">
        <span class="filter-label">当前筛选:</span>
        <a-tag
          v-if="searchText"
          closable
          @close="searchText = ''; handleSearch()"
        >
          搜索: {{ searchText }}
        </a-tag>
        <a-tag
          v-if="selectedCategory"
          closable
          @close="selectedCategory = ''; handleCategoryChange('')"
        >
          分类: {{ selectedCategory }}
        </a-tag>
        <a-tag
          v-for="tag in selectedTags"
          :key="tag"
          closable
          @close="handleRemoveTag(tag)"
        >
          标签: {{ tag }}
        </a-tag>
      </a-space>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { SearchOutlined } from '@ant-design/icons-vue'
import { debounce } from 'lodash-es'
import { RECIPE_CATEGORIES, FLAT_COMMON_TAGS } from '../../constants/recipeConstants'

/**
 * 食谱搜索筛选栏组件
 * 
 * @description 专用于RecipeGallery的搜索和筛选功能
 * @author Chef's Way Team
 */

interface FilterState {
  searchText: string
  category: string
  tags: string[]
  // 预留扩展字段
  // difficulty?: string
  // cookTimeRange?: [number, number]
  // servings?: number
}

interface Props {
  /** 是否加载中 */
  loading?: boolean
  /** 可选分类列表 */
  categories?: string[]
  /** 可选标签列表 */
  tags?: string[]
  /** 搜索防抖延迟（毫秒） */
  debounceDelay?: number
}

interface Emits {
  /** 搜索事件 */
  (e: 'search', filters: FilterState): void
  /** 筛选条件变化事件 */
  (e: 'filter-change', filters: FilterState): void
}

const props = withDefaults(defineProps<Props>(), {
  loading: false,
  categories: () => [...RECIPE_CATEGORIES],
  tags: () => [...FLAT_COMMON_TAGS.slice(0, 20)], // 取前20个常用标签
  debounceDelay: 300
})

const emit = defineEmits<Emits>()

// 响应式状态
const searchText = ref('')
const selectedCategory = ref('')
const selectedTags = ref<string[]>([])

// 计算属性
const hasActiveFilters = computed(() => {
  return !!(searchText.value || selectedCategory.value || selectedTags.value.length > 0)
})

const currentFilters = computed((): FilterState => ({
  searchText: searchText.value,
  category: selectedCategory.value,
  tags: selectedTags.value
}))

// 防抖搜索函数
const debouncedSearch = debounce(() => {
  emit('search', currentFilters.value)
}, props.debounceDelay)

// 监听筛选条件变化
watch(currentFilters, (newFilters) => {
  emit('filter-change', newFilters)
  debouncedSearch()
}, { deep: true })

// 事件处理器
const handleSearchInput = () => {
  // 输入时触发防抖搜索
  debouncedSearch()
}

const handleSearch = () => {
  // 立即搜索（回车或点击搜索时）
  debouncedSearch.cancel()
  emit('search', currentFilters.value)
}

const handleClear = () => {
  searchText.value = ''
  handleSearch()
}

const handleCategoryChange = (value: string) => {
  selectedCategory.value = value
  // 分类变化时立即搜索
  debouncedSearch.cancel()
  emit('search', currentFilters.value)
}

const handleTagsChange = (values: string[]) => {
  selectedTags.value = values
  // 标签变化时立即搜索
  debouncedSearch.cancel()
  emit('search', currentFilters.value)
}

const handleRemoveTag = (tag: string) => {
  selectedTags.value = selectedTags.value.filter(t => t !== tag)
  handleSearch()
}

const handleClearAll = () => {
  searchText.value = ''
  selectedCategory.value = ''
  selectedTags.value = []
  handleSearch()
}

// 暴露方法
defineExpose({
  clearAll: handleClearAll,
  getFilters: () => currentFilters.value
})
</script>

<style lang="less" scoped>
.recipe-search-bar {
  background: #fff;
  padding: 20px 24px;
  border-radius: 20px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.03);
  margin-bottom: 24px;
  transition: all 0.3s ease;

  &:hover {
    box-shadow: 0 8px 24px rgba(0, 0, 0, 0.06);
  }

  .search-controls {
    width: 100%;
    flex-wrap: wrap;
    display: flex;
    align-items: center;

    .search-input {
      min-width: 300px;
      flex: 1;

      :deep(.ant-input-affix-wrapper) {
        height: 44px;
        border-radius: 22px;
        border-color: #f0f0f0;
        background: #f9f9f9;
        transition: all 0.3s;
        padding-left: 16px;

        &:hover, &:focus-within {
          border-color: #ff7a00;
          background: #fff;
          box-shadow: 0 0 0 3px rgba(255, 122, 0, 0.1);
        }

        .ant-input {
          background: transparent;
        }

        .search-icon {
          color: #999;
          font-size: 16px;
        }
      }
    }
    
    .category-select {
      min-width: 140px;
      
      :deep(.ant-select-selector) {
        height: 44px !important;
        border-radius: 22px !important;
        border-color: #f0f0f0 !important;
        background: #f9f9f9 !important;
        
        .ant-select-selection-item {
          line-height: 42px;
          font-weight: 500;
        }
      }

      :deep(.ant-select-focused .ant-select-selector) {
        border-color: #ff7a00 !important;
        box-shadow: 0 0 0 3px rgba(255, 122, 0, 0.1) !important;
      }
    }
    
    .tags-select {
      min-width: 180px;
      
      :deep(.ant-select-selector) {
        height: 44px !important;
        border-radius: 22px !important;
        border-color: #f0f0f0 !important;
        background: #f9f9f9 !important;
        padding-top: 4px;
        padding-bottom: 4px;
        
        .ant-select-selection-overflow {
          min-height: 36px;
          align-items: center;
        }
        
        .ant-select-selection-item {
          line-height: 24px;
          margin-top: 2px;
          margin-bottom: 2px;
          height: 26px;
          font-size: 12px;
          background: #fff2e8;
          color: #ff7a00;
          border: none;
          border-radius: 13px;
        }
      }

      :deep(.ant-select-focused .ant-select-selector) {
        border-color: #ff7a00 !important;
        box-shadow: 0 0 0 3px rgba(255, 122, 0, 0.1) !important;
      }
    }
    
    .clear-button {
      flex-shrink: 0;
      height: 44px;
      border-radius: 22px;
      padding: 0 20px;
      border-color: #f0f0f0;
      color: #666;
      
      &:hover {
        color: #ff7a00;
        border-color: #ff7a00;
        background: #fff2e8;
      }
    }
  }
  
  .active-filters {
    margin-top: 16px;
    padding-top: 12px;
    border-top: 1px dashed #f0f0f0;
    
    .filter-label {
      font-size: 13px;
      color: #999;
      font-weight: 500;
    }
    
    :deep(.ant-tag) {
      margin: 2px 8px 2px 0;
      border-radius: 12px;
      padding: 2px 10px;
      background: #fff7e6;
      border-color: #ffd591;
      color: #fa8c16;
      font-size: 12px;
      
      .anticon-close {
        color: #fa8c16;
        &:hover {
          color: #d46b08;
        }
      }
    }
  }
}

// 响应式适配
@media (max-width: 768px) {
  .recipe-search-bar {
    padding: 16px;
    
    .search-controls {
      gap: 12px;
      
      :deep(.ant-space-item) {
        width: 100%;
        margin-right: 0 !important;
      }
      
      .search-input {
        min-width: unset;
      }
      
      .category-select,
      .tags-select {
        min-width: unset;
        width: 100%;
      }
    }
  }
}

@media (max-width: 480px) {
  .recipe-search-bar {
    .search-controls {
      flex-direction: column;
      
      :deep(.ant-space) {
        width: 100%;
        
        .ant-space-item {
          width: 100%;
        }
      }
    }
    
    .active-filters {
      .filter-label {
        display: block;
        margin-bottom: 4px;
      }
    }
  }
}

// 深色模式适配 - 已移除，使用统一亮色主题
</style>