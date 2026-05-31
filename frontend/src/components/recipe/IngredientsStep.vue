<template>
  <div class="ingredients-step">
    <div class="step-content">
      <!-- 人份数设置 -->
      <div class="servings-section">
        <h3 class="section-title">人份数设置</h3>
        <div class="servings-control">
          <span class="servings-label">制作份数：</span>
          <a-input-number
            v-model:value="formData.servings"
            :min="1"
            :max="20"
            size="large"
            @change="handleServingsChange"
          />
          <span class="servings-unit">人份</span>
        </div>
      </div>

      <!-- 添加食材区域 -->
      <div class="add-ingredient-section">
        <h3 class="section-title">添加食材</h3>
        <div class="ingredient-search-container">
          <a-auto-complete
            v-model:value="searchKeyword"
            :options="searchOptions"
            placeholder="搜索食材名称..."
            size="large"
            :loading="searching"
            @search="handleSearch"
            @select="handleSelectIngredient"
            class="ingredient-search"
          >
            <template #option="{ value, label, category }">
              <div class="search-option">
                <span class="ingredient-name">{{ label }}</span>
                <span class="ingredient-category">{{ category }}</span>
              </div>
            </template>
          </a-auto-complete>
          
          <a-button 
            type="primary" 
            size="large"
            @click="handleAddIngredient"
            :disabled="!selectedIngredient"
          >
            添加
          </a-button>
        </div>
      </div>

      <!-- 已添加食材列表 -->
      <div class="ingredients-list-section">
        <h3 class="section-title">
          已添加食材 
          <span class="ingredient-count">({{ formData.items.length }})</span>
        </h3>
        
        <div v-if="formData.items.length === 0" class="empty-state">
          <a-empty 
            description="还没有添加任何食材"
            :image="Empty.PRESENTED_IMAGE_SIMPLE"
          />
        </div>
        
        <div v-else class="ingredients-list">
          <!-- 按分类分组显示 -->
          <div 
            v-for="(categoryItems, category) in groupedIngredients" 
            :key="category"
            class="ingredient-category-group"
          >
            <h4 class="category-title">{{ category }}</h4>
            <div class="category-items">
              <div 
                v-for="(item, index) in categoryItems" 
                :key="item.ingredientId"
                class="ingredient-item"
              >
                <div class="ingredient-info">
                  <span class="ingredient-name">{{ item.ingredientName }}</span>
                  <div class="ingredient-quantity">
                    <a-input-number
                      v-model:value="item.quantity"
                      :min="0.1"
                      :step="0.1"
                      :precision="1"
                      size="small"
                      @change="validateIngredients"
                    />
                    <a-select
                      v-model:value="item.unit"
                      size="small"
                      style="width: 80px; margin-left: 8px;"
                      @change="validateIngredients"
                    >
                      <a-select-option 
                        v-for="unit in availableUnits" 
                        :key="unit" 
                        :value="unit"
                      >
                        {{ unit }}
                      </a-select-option>
                    </a-select>
                  </div>
                </div>
                
                <div class="ingredient-actions">
                  <a-button 
                    type="text" 
                    size="small"
                    @click="handleEditIngredient(item, index)"
                  >
                    编辑
                  </a-button>
                  <a-button 
                    type="text" 
                    danger
                    size="small"
                    @click="handleRemoveIngredient(index)"
                  >
                    删除
                  </a-button>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 编辑食材模态框 -->
    <a-modal
      v-model:open="editModalVisible"
      title="编辑食材"
      @ok="handleSaveEdit"
      @cancel="handleCancelEdit"
    >
      <a-form
        :model="editingIngredient"
        layout="vertical"
        ref="editFormRef"
      >
        <a-form-item label="食材名称">
          <a-input 
            v-model:value="editingIngredient.ingredientName" 
            disabled 
          />
        </a-form-item>
        
        <a-form-item 
          label="数量" 
          name="quantity"
          :rules="[{ required: true, message: '请输入数量' }]"
        >
          <a-input-number
            v-model:value="editingIngredient.quantity"
            :min="0.1"
            :step="0.1"
            :precision="1"
            style="width: 100%"
          />
        </a-form-item>
        
        <a-form-item 
          label="单位" 
          name="unit"
          :rules="[{ required: true, message: '请选择单位' }]"
        >
          <a-select v-model:value="editingIngredient.unit">
            <a-select-option 
              v-for="unit in availableUnits" 
              :key="unit" 
              :value="unit"
            >
              {{ unit }}
            </a-select-option>
          </a-select>
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script lang="ts" setup>
import { ref, reactive, computed, watch, onMounted } from 'vue'
import { message, Empty } from 'ant-design-vue'
import type { FormInstance } from 'ant-design-vue/es/form'
import { searchIngredientsByName, getAllUnits } from '@/api/ingredientsController'

// Props 和 Emits
interface Props {
  formData: {
    servings: number
    items: API.RecipeIngredientAddRequest[]
  }
}

interface Emits {
  (e: 'update:formData', value: Props['formData']): void
  (e: 'validate', isValid: boolean): void
}

const props = defineProps<Props>()
const emit = defineEmits<Emits>()

// 本地表单数据
const formData = reactive({ ...props.formData })

// 搜索相关
const searchKeyword = ref('')
const searchOptions = ref<Array<{
  value: string
  label: string
  category: string
  ingredientData: API.IngredientVO
}>>([])
const searching = ref(false)
const selectedIngredient = ref<API.IngredientVO | null>(null)

// 可用单位
const availableUnits = ref<string[]>([])

// 编辑相关
const editModalVisible = ref(false)
const editingIngredient = ref<API.RecipeIngredientAddRequest>({})
const editingIndex = ref(-1)
const editFormRef = ref<FormInstance>()

/**
 * 按分类分组的食材
 */
const groupedIngredients = computed(() => {
  const groups: Record<string, API.RecipeIngredientAddRequest[]> = {}
  
  formData.items.forEach(item => {
    const category = item.category || '其他'
    if (!groups[category]) {
      groups[category] = []
    }
    groups[category].push(item)
  })
  
  return groups
})

/**
 * 监听表单数据变化
 */
watch(
  formData,
  (newData) => {
    emit('update:formData', { ...newData })
    validateIngredients()
  },
  { deep: true }
)

/**
 * 监听父组件数据变化
 */
watch(
  () => props.formData,
  (newData) => {
    Object.assign(formData, newData)
  },
  { deep: true }
)

/**
 * 处理人份数变化
 */
const handleServingsChange = (value: number) => {
  if (value && value > 0) {
    formData.servings = value
  }
}

/**
 * 搜索食材
 */
const handleSearch = async (keyword: string) => {
  if (!keyword || keyword.length < 1) {
    searchOptions.value = []
    return
  }
  
  searching.value = true
  
  try {
    const response = await searchIngredientsByName({ name: keyword })
    
    if (response.data.code === 0 && response.data.data) {
      searchOptions.value = response.data.data.map(ingredient => ({
        value: ingredient.name || '',
        label: ingredient.name || '',
        category: ingredient.category || '其他',
        ingredientData: ingredient
      }))
    } else {
      searchOptions.value = []
    }
  } catch (error) {
    console.error('搜索食材失败:', error)
    message.error('搜索食材失败')
    searchOptions.value = []
  } finally {
    searching.value = false
  }
}

/**
 * 选择食材
 */
const handleSelectIngredient = (value: string, option: any) => {
  selectedIngredient.value = option.ingredientData
  searchKeyword.value = value
}

/**
 * 添加食材
 */
const handleAddIngredient = () => {
  if (!selectedIngredient.value) {
    message.warning('请先选择一个食材')
    return
  }
  
  // 检查是否已添加
  const exists = formData.items.some(item => 
    item.ingredientId === selectedIngredient.value?.id
  )
  
  if (exists) {
    message.warning('该食材已添加，请勿重复添加')
    return
  }
  
  // 添加到列表
  const newIngredient: API.RecipeIngredientAddRequest = {
    ingredientId: selectedIngredient.value.id,
    ingredientName: selectedIngredient.value.name,
    category: selectedIngredient.value.category,
    quantity: 1,
    unit: selectedIngredient.value.defaultUnit || availableUnits.value[0] || '个'
  }
  
  formData.items.push(newIngredient)
  
  // 清空搜索
  searchKeyword.value = ''
  selectedIngredient.value = null
  searchOptions.value = []
  
  message.success('食材添加成功')
}

/**
 * 编辑食材
 */
const handleEditIngredient = (item: API.RecipeIngredientAddRequest, index: number) => {
  editingIngredient.value = { ...item }
  editingIndex.value = index
  editModalVisible.value = true
}

/**
 * 保存编辑
 */
const handleSaveEdit = async () => {
  if (!editFormRef.value) return
  
  try {
    await editFormRef.value.validate()
    
    // 更新食材信息
    formData.items[editingIndex.value] = { ...editingIngredient.value }
    
    editModalVisible.value = false
    message.success('食材信息已更新')
  } catch (error) {
    console.error('验证失败:', error)
  }
}

/**
 * 取消编辑
 */
const handleCancelEdit = () => {
  editModalVisible.value = false
  editingIngredient.value = {}
  editingIndex.value = -1
}

/**
 * 删除食材
 */
const handleRemoveIngredient = (index: number) => {
  const ingredient = formData.items[index]
  formData.items.splice(index, 1)
  message.success(`已删除 ${ingredient.ingredientName}`)
}

/**
 * 验证食材列表
 */
const validateIngredients = () => {
  const isValid = formData.items.length > 0 && 
    formData.items.every(item => item.quantity && item.quantity > 0 && item.unit)
  
  emit('validate', isValid)
}

/**
 * 加载可用单位
 */
const loadAvailableUnits = async () => {
  try {
    const response = await getAllUnits()
    
    if (response.data.code === 0 && response.data.data) {
      availableUnits.value = response.data.data
    } else {
      // 使用默认单位
      availableUnits.value = ['个', '克', '千克', '毫升', '升', '勺', '杯', '片', '根', '条']
    }
  } catch (error) {
    console.error('加载单位失败:', error)
    // 使用默认单位
    availableUnits.value = ['个', '克', '千克', '毫升', '升', '勺', '杯', '片', '根', '条']
  }
}

// 组件挂载时加载数据
onMounted(() => {
  loadAvailableUnits()
  validateIngredients()
})
</script>

<style scoped>
.ingredients-step {
  padding: 32px;
}

/* 宽屏幕优化 */
@media (min-width: 1200px) {
  .ingredients-step {
    padding: 48px;
  }
  
  .ingredient-search-container {
    max-width: 800px;
  }
  
  .ingredients-list {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 24px;
  }
  
  .ingredient-category {
    break-inside: avoid;
  }
}

.step-content {
  max-width: 100%;
}

.section-title {
  font-size: 18px;
  font-weight: 600;
  color: #c2410c;
  margin-bottom: 24px;
  border-bottom: 2px solid #f97316;
  padding-bottom: 8px;
}

/* 人份数设置 */
.servings-section {
  margin-bottom: 32px;
}

.servings-control {
  display: flex;
  align-items: center;
  gap: 12px;
}

.servings-label {
  font-weight: 500;
  color: #262626;
}

.servings-unit {
  color: #666;
}

/* 添加食材区域 */
.add-ingredient-section {
  margin-bottom: 32px;
}

.ingredient-search-container {
  display: flex;
  gap: 12px;
  align-items: flex-start;
}

.ingredient-search {
  flex: 1;
}

.search-option {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.ingredient-name {
  font-weight: 500;
}

.ingredient-category {
  font-size: 12px;
  color: #999;
  background: #f0f0f0;
  padding: 2px 6px;
  border-radius: 4px;
}

/* 食材列表 */
.ingredients-list-section {
  margin-bottom: 32px;
}

.ingredient-count {
  font-size: 14px;
  color: #666;
  font-weight: normal;
}

.empty-state {
  text-align: center;
  padding: 40px 0;
}

.ingredient-category-group {
  margin-bottom: 24px;
}

.category-title {
  font-size: 16px;
  font-weight: 600;
  color: #262626;
  margin-bottom: 12px;
  padding: 8px 12px;
  background: #f6f8fa;
  border-radius: 6px;
  border-left: 4px solid #1890ff;
}

.category-items {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.ingredient-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
  background: white;
  border: 1px solid #e8e8e8;
  border-radius: 6px;
  transition: all 0.2s;
}

.ingredient-item:hover {
  border-color: #1890ff;
  box-shadow: 0 2px 8px rgba(24, 144, 255, 0.1);
}

.ingredient-info {
  display: flex;
  align-items: center;
  gap: 16px;
  flex: 1;
}

.ingredient-name {
  font-weight: 500;
  color: #262626;
  min-width: 80px;
}

.ingredient-quantity {
  display: flex;
  align-items: center;
}

.ingredient-actions {
  display: flex;
  gap: 8px;
}

/* 响应式适配 */
@media (max-width: 768px) {
  .ingredients-step {
    padding: 16px;
  }
  
  .section-title {
    font-size: 16px;
    margin-bottom: 16px;
  }
  
  .ingredient-search-container {
    flex-direction: column;
    gap: 8px;
  }
  
  .ingredient-search-container .ant-btn {
    width: 100%;
  }
  
  .servings-control {
    flex-wrap: wrap;
    gap: 8px;
  }
  
  .ingredient-item {
    flex-direction: column;
    align-items: flex-start;
    gap: 12px;
  }
  
  .ingredient-info {
    width: 100%;
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
  }
  
  .ingredient-quantity {
    width: 100%;
    justify-content: space-between;
  }
  
  .ingredient-actions {
    width: 100%;
    justify-content: flex-end;
  }
}

@media (max-width: 480px) {
  .ingredients-step {
    padding: 12px;
  }
  
  .category-title {
    font-size: 14px;
    padding: 6px 10px;
  }
  
  .ingredient-item {
    padding: 10px 12px;
  }
  
  .ingredient-name {
    min-width: auto;
    font-size: 14px;
  }
}
</style>