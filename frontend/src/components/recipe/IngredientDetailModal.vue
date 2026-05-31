<!-- src/components/recipe/IngredientDetailModal.vue -->
<template>
  <a-modal
    :open="visible"
    :title="modalTitle"
    :footer="null"
    :closable="true"
    @cancel="handleClose"
    :width="600"
    :mask-closable="false"
    class="ingredient-detail-modal"
  >
    <div class="modal-content">
      <!-- 编辑模式 -->
      <div v-if="mode === 'edit'" class="edit-mode">
        <a-form :model="editableIngredients" layout="vertical" class="ingredient-form">
          <div class="ingredient-list-edit">
            <div
              v-for="(ingredient, index) in editableIngredients"
              :key="ingredient.key || index"
              class="ingredient-item-edit"
            >
              <a-row :gutter="12" align="middle">
                <!-- 食材名称 -->
                <a-col :span="8">
                  <a-form-item
                    :label="index === 0 ? '食材名称' : ''"
                    :name="['ingredients', index, 'name']"
                  >
                    <!-- 已存在的食材：禁用输入 -->
                    <a-input
                      v-if="ingredient.isExisting"
                      v-model:value="ingredient.name"
                      placeholder="请输入食材名称"
                      disabled
                    />
                    <!-- 新添加的食材：搜索选择 -->
                    <a-auto-complete
                      v-else
                      v-model:value="ingredient.name"
                      :options="searchOptions"
                      placeholder="搜索并选择食材"
                      :filter-option="false"
                      @search="handleSearch"
                      @select="handleSelectIngredient($event, ingredient)"
                      :disabled="!isEditable"
                      allow-clear
                    />
                  </a-form-item>
                </a-col>
                
                <!-- 用量数值 -->
                <a-col :span="5">
                  <a-form-item
                    :label="index === 0 ? '用量' : ''"
                    :name="['ingredients', index, 'quantity']"
                  >
                    <a-input-number
                      v-model:value="ingredient.quantity"
                      placeholder="数量"
                      :min="0"
                      :max="9999"
                      :precision="2"
                      :disabled="!isEditable"
                      style="width: 100%"
                    />
                  </a-form-item>
                </a-col>
                
                <!-- 单位选择 -->
                <a-col :span="4">
                  <a-form-item
                    :label="index === 0 ? '单位' : ''"
                    :name="['ingredients', index, 'unit']"
                  >
                    <a-select
                      v-model:value="ingredient.unit"
                      placeholder="单位"
                      :disabled="!isEditable"
                      :options="unitOptions"
                    />
                  </a-form-item>
                </a-col>
                
                <!-- 分类选择 -->
                <a-col :span="4">
                  <a-form-item
                    :label="index === 0 ? '分类' : ''"
                    :name="['ingredients', index, 'category']"
                  >
                    <a-select
                      v-model:value="ingredient.category"
                      placeholder="分类"
                      :disabled="!isEditable"
                      :options="categoryOptions"
                    />
                  </a-form-item>
                </a-col>
                
                <!-- 操作按钮 -->
                <a-col :span="3">
                  <a-form-item :label="index === 0 ? '操作' : ''">
                    <a-space>
                      <a-button
                        v-if="isEditable"
                        type="text"
                        danger
                        :icon="h(DeleteOutlined)"
                        @click="removeIngredient(index)"
                        size="small"
                        title="删除食材"
                      />
                    </a-space>
                  </a-form-item>
                </a-col>
              </a-row>
              
              <!-- 备注信息 -->
              <a-row v-if="isEditable" :gutter="12">
                <a-col :span="24">
                  <a-form-item
                    :label="index === 0 ? '备注（可选）' : ''"
                    :name="['ingredients', index, 'note']"
                  >
                    <a-input
                      v-model:value="ingredient.note"
                      placeholder="如：切丝、切块等处理方式"
                      :disabled="!isEditable"
                    />
                  </a-form-item>
                </a-col>
              </a-row>
            </div>
          </div>

          <a-button
            v-if="isEditable"
            type="dashed"
            block
            @click="addIngredient"
            class="add-ingredient-btn"
          >
            <PlusOutlined /> 添加食材
          </a-button>
        </a-form>
      </div>

      <!-- 查看模式 -->
      <div v-else class="view-mode">
        <a-table
          :columns="viewColumns"
          :data-source="ingredients"
          :pagination="false"
          size="middle"
          :scroll="{ y: 400 }"
          class="ingredients-table"
        >
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'name'">
              <span class="ingredient-name">{{ record.name }}</span>
            </template>
            <template v-if="column.key === 'amount'">
              <span class="ingredient-amount">{{ record.amount }}</span>
            </template>
          </template>
        </a-table>
      </div>

      <!-- 底部操作按钮 -->
      <div class="modal-footer">
        <a-space>
          <a-button @click="handleClose">
            {{ mode === 'edit' ? '取消' : '关闭' }}
          </a-button>
          <a-button
            v-if="mode === 'edit' && isEditable"
            type="primary"
            @click="handleSave"
            :loading="saving"
          >
            保存
          </a-button>
        </a-space>
      </div>
    </div>
  </a-modal>
</template>

<script setup lang="ts">
import { ref, computed, watch, h } from 'vue'
import { message } from 'ant-design-vue'
import { PlusOutlined, DeleteOutlined } from '@ant-design/icons-vue'
import { ingredientSyncService, type CachedIngredient } from '@/services/ingredientSyncService'

// 定义接口
interface Ingredient {
  key?: string
  name: string
  amount: string
  quantity?: number // 用量数值
  unit?: string // 单位
  category?: string // 分类
  note?: string // 备注
  isOptional?: boolean // 是否可选
  isExisting?: boolean // 是否为已存在的食材（用于判断是否可编辑名称）
  ingredientId?: number // 食材ID，用于标识具体的食材
}

interface Props {
  visible: boolean
  mode: 'edit' | 'view' // 编辑模式或查看模式
  ingredients: Ingredient[]
  title?: string
  editable?: boolean // 是否允许编辑（即使在edit模式下也可以设为false来只读）
}

// Props定义
const props = withDefaults(defineProps<Props>(), {
  visible: false,
  mode: 'view',
  ingredients: () => [],
  title: '',
  editable: true,
})

// Emits定义
const emit = defineEmits<{
  close: []
  save: [ingredients: Ingredient[]]
}>()

// 响应式数据
const editableIngredients = ref<Ingredient[]>([])
const saving = ref(false)
const searchOptions = ref<{ value: string; label: string; data?: any }[]>([])
const searchLoading = ref(false)

// 预设的单位选项（与后端保持一致）
const unitOptions = [
  { label: '克', value: 'g' },
  { label: '千克', value: 'kg' },
  { label: '毫升', value: 'ml' },
  { label: '升', value: 'l' },
  { label: '个', value: '个' },
  { label: '勺', value: '勺' },
  { label: '杯', value: '杯' },
  { label: '片', value: '片' },
  { label: '根', value: '根' },
  { label: '颗', value: '颗' },
]

// 分类选项
const categoryOptions = [
  { label: '主料', value: 'main' },
  { label: '辅料', value: 'auxiliary' },
  { label: '调料', value: 'seasoning' },
  { label: '其他', value: 'other' },
]

// 计算属性
const modalTitle = computed(() => {
  if (props.title) return props.title
  return props.mode === 'edit' ? '编辑食材清单' : '查看食材清单'
})

const isEditable = computed(() => {
  return props.mode === 'edit' && props.editable
})

// 查看模式的表格列配置
const viewColumns = [
  {
    title: '食材名称',
    dataIndex: 'name',
    key: 'name',
    width: '60%',
  },
  {
    title: '用量',
    dataIndex: 'amount',
    key: 'amount',
    width: '40%',
  },
]

// 解析用量字符串，提取数值和单位
const parseAmount = (amount: string): { quantity: number; unit: string } => {
  if (!amount) return { quantity: 0, unit: 'g' }
  
  // 匹配数字和单位的正则表达式
  const match = amount.match(/^(\d+(?:\.\d+)?)\s*(.*)$/)
  if (match) {
    const quantity = parseFloat(match[1]) || 0
    const unit = match[2].trim() || 'g'
    return { quantity, unit }
  }
  
  return { quantity: 0, unit: 'g' }
}

// 组合数值和单位为用量字符串
const combineAmount = (quantity: number, unit: string): string => {
  return `${quantity}${unit}`
}

// 监听props变化，初始化编辑数据
watch(
  () => [props.visible, props.ingredients],
  () => {
    if (props.visible) {
      editableIngredients.value = props.ingredients.map((item, index) => {
        const { quantity, unit } = parseAmount(item.amount)
        return {
          ...item,
          key: item.key || `ingredient-${index}`,
          quantity,
          unit,
          isExisting: item.isExisting || !!item.recipeIngredientId, // 根据recipeIngredientId判断是否为已存在食材
        }
      })
    }
  },
  { immediate: true, deep: true },
)

// 方法
const handleClose = () => {
  emit('close')
}

const handleSave = async () => {
  try {
    saving.value = true

    // 验证数据并组合用量字符串
    const validIngredients = editableIngredients.value
      .filter((item) => item.name.trim() && item.quantity && item.quantity > 0)
      .map((item) => ({
        ...item,
        amount: combineAmount(item.quantity!, item.unit!),
      }))

    if (validIngredients.length === 0) {
      message.warning('请至少添加一个有效的食材')
      return
    }

    // 发送保存事件
    emit('save', validIngredients)
    message.success('保存成功')
  } catch (error) {
    message.error('保存失败')
  } finally {
    saving.value = false
  }
}

const addIngredient = () => {
  editableIngredients.value.push({
    key: `new-ingredient-${Date.now()}`,
    name: '',
    amount: '',
    quantity: 0,
    unit: 'g',
    category: 'main',
    isExisting: false, // 新添加的食材
    recipeIngredientId: null, // 新增食材没有关联表ID
    ingredientId: null, // 新增食材初始时没有食材ID
  })
}

const removeIngredient = (index: number) => {
  editableIngredients.value.splice(index, 1)
}

// 搜索食材（使用本地缓存）
const handleSearch = (searchText: string) => {
  if (!searchText || searchText.trim().length < 1) {
    searchOptions.value = []
    return
  }

  try {
    searchLoading.value = true
    
    // 使用本地缓存进行搜索
    const results = ingredientSyncService.searchIngredients(searchText.trim(), 10)
    
    searchOptions.value = results.map((ingredient: CachedIngredient) => ({
      value: ingredient.name,
      label: `${ingredient.name} (${getCategoryLabel(ingredient.category)})`,
      data: ingredient
    }))
    
    console.log('🔍 本地搜索结果:', {
      keyword: searchText.trim(),
      resultCount: results.length
    })
    
  } catch (error) {
    console.error('❌ 本地搜索失败:', error)
    searchOptions.value = []
  } finally {
    searchLoading.value = false
  }
}

// 获取分类标签
const getCategoryLabel = (category: string): string => {
  const categoryMap: Record<string, string> = {
    'main': '主料',
    'auxiliary': '辅料', 
    'seasoning': '调料',
    'other': '其他'
  }
  return categoryMap[category] || category
}

// 选择食材
const handleSelectIngredient = (value: string, ingredient: Ingredient) => {
  const selectedOption = searchOptions.value.find(option => option.value === value)
  if (selectedOption && selectedOption.data) {
    // 设置食材信息
    ingredient.name = selectedOption.data.name
    ingredient.unit = selectedOption.data.defaultUnit || 'g'
    ingredient.category = selectedOption.data.category || 'main'
    ingredient.ingredientId = selectedOption.data.id
    
    // 🔥 关键修复：检查这个食材是否已经在当前菜谱中存在
    const existingIngredient = props.ingredients.find(ing => 
      ing.ingredientId === selectedOption.data.id && ing.recipeIngredientId
    )
    
    if (existingIngredient) {
      // 如果食材已存在于菜谱中，标记为更新操作
      ingredient.isExisting = true
      ingredient.recipeIngredientId = existingIngredient.recipeIngredientId
      console.log(`🔄 食材 "${ingredient.name}" 已存在，标记为更新操作`, {
        ingredientId: ingredient.ingredientId,
        recipeIngredientId: ingredient.recipeIngredientId
      })
    } else {
      // 如果是全新的食材，保持新增状态
      ingredient.isExisting = false
      ingredient.recipeIngredientId = null
      console.log(`✨ 食材 "${ingredient.name}" 为新增食材`, {
        ingredientId: ingredient.ingredientId
      })
    }
  }
}
</script>

<style lang="less" scoped>
.ingredient-detail-modal :deep(.ant-modal-body) {
  padding: 24px;
}

.modal-content {
  min-height: 300px;
}

.edit-mode {
  .ingredient-form {
    margin-bottom: 24px;
  }

  .ingredient-list-edit {
    max-height: 400px;
    overflow-y: auto;
    margin-bottom: 16px;
  }

  .ingredient-item-edit {
    margin-bottom: 16px;
    padding: 16px;
    border: 1px solid #f0f0f0;
    border-radius: 8px;
    background: #fafafa;
    transition: all 0.3s ease;

    &:hover {
      border-color: #ff7a00;
      background: #fff9f0;
      box-shadow: 0 2px 8px rgba(255, 122, 0, 0.1);
    }
  }

  .existing-ingredient-hint {
    font-size: 12px;
    color: #999;
    margin-top: 4px;
    font-style: italic;
  }

  .add-ingredient-btn {
    border-color: #ff7a00;
    color: #ff7a00;

    &:hover {
      border-color: #e66d00;
      color: #e66d00;
    }
  }
}

.view-mode {
  .ingredients-table {
    border: 1px solid #f0f0f0;
    border-radius: 6px;
    overflow: hidden;
  }

  .ingredients-table :deep(.ant-table-thead > tr > th) {
    background-color: #fafafa;
    color: #6b6b6b;
    font-weight: 500;
    border-bottom: 1px solid #f0f0f0;
    text-align: center;
  }

  .ingredients-table :deep(.ant-table-tbody > tr > td) {
    border-bottom: 1px solid #f5f5f5;
    padding: 12px 16px;
  }

  .ingredients-table :deep(.ant-table-tbody > tr:hover > td) {
    background-color: #fff9f0;
  }

  .ingredient-name {
    font-weight: 500;
    color: #4a4a4a;
  }

  .ingredient-amount {
    color: #7a7a7a;
    font-weight: 500;
  }
}

.modal-footer {
  margin-top: 24px;
  padding-top: 16px;
  border-top: 1px solid #f0f0f0;
  text-align: right;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .ingredient-detail-modal :deep(.ant-modal) {
    width: 90% !important;
    margin: 20px auto;
  }

  .edit-mode .ingredient-item-edit .ant-col {
    margin-bottom: 8px;
  }
}
</style>
