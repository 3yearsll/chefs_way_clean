<template>
  <a-modal
    :visible="visible"
    :title="isEdit ? '编辑商品' : '添加商品'"
    :confirm-loading="loading"
    @ok="handleSubmit"
    @cancel="handleCancel"
    width="500px"
    destroy-on-close
  >
    <a-form
      ref="formRef"
      :model="formData"
      :rules="rules"
      layout="vertical"
      @finish="handleSubmit"
    >
      <a-form-item label="食材" name="ingredientId" required>
        <a-select
          v-model:value="formData.ingredientId"
          placeholder="请选择食材"
          show-search
          :filter-option="filterIngredients"
          :loading="ingredientsLoading"
          @focus="loadIngredients"
          @change="handleIngredientChange"
        >
          <a-select-option
            v-for="ingredient in ingredientsList"
            :key="ingredient.id"
            :value="ingredient.id"
            :title="ingredient.description"
          >
            <div class="ingredient-option">
              <span class="ingredient-name">{{ ingredient.name }}</span>
              <a-tag 
                :color="getCategoryColor(ingredient.category)"
                size="small"
                class="ingredient-category"
              >
                {{ getCategoryText(ingredient.category) }}
              </a-tag>
            </div>
          </a-select-option>
        </a-select>
      </a-form-item>

      <a-row :gutter="16">
        <a-col :span="16">
          <a-form-item label="数量" name="quantity" required>
            <a-input-number
              v-model:value="formData.quantity"
              :min="0.01"
              :precision="2"
              :step="0.1"
              placeholder="请输入数量"
              style="width: 100%"
            />
          </a-form-item>
        </a-col>
        <a-col :span="8">
          <a-form-item label="单位" name="unit" required>
            <a-select v-model:value="formData.unit" placeholder="单位">
              <a-select-option value="g">克 (g)</a-select-option>
              <a-select-option value="kg">千克 (kg)</a-select-option>
            </a-select>
          </a-form-item>
        </a-col>
      </a-row>

      <a-form-item label="备注" name="note">
        <a-textarea
          v-model:value="formData.note"
          placeholder="可以添加购买地点、品牌偏好等备注信息"
          :rows="3"
          :maxlength="200"
          show-count
        />
      </a-form-item>

      <!-- 单位转换提示 -->
      <div v-if="showUnitConversion" class="unit-conversion-tip">
        <a-alert
          :message="unitConversionMessage"
          type="info"
          show-icon
          closable
          @close="showUnitConversion = false"
        />
      </div>
    </a-form>

    <!-- 从菜谱添加的快捷入口 -->
    <div class="quick-actions">
      <a-divider>快捷操作</a-divider>
      <a-space wrap>
        <a-button 
          type="dashed" 
          size="small"
          @click="showRecipeModal = true"
        >
         <span> <PlusOutlined />
          从菜谱添加</span>
        </a-button>
        <a-button 
          type="dashed" 
          size="small"
          @click="handleUnitConversion"
          :disabled="!formData.quantity || !formData.unit"
        >
          <span><SwapOutlined />
          单位转换</span>
        </a-button>
      </a-space>
    </div>

    <!-- 从菜谱选择模态框 -->
    <a-modal
      v-model:visible="showRecipeModal"
      title="从菜谱添加食材"
      width="600px"
      :footer="null"
    >
      <RecipeSelector @select="handleRecipeSelect" />
    </a-modal>
  </a-modal>
</template>

<script setup lang="ts">
import { ref, reactive, computed, watch, nextTick } from 'vue'
import { message } from 'ant-design-vue'
import type { FormInstance } from 'ant-design-vue'
import { PlusOutlined, SwapOutlined } from '@ant-design/icons-vue'
import {
  getAllIngredients
} from '@/api/ingredientsController'
import {
  updateShoppingListItem,
  addShoppingListItem,
  convertUnit,
  batchAddFromRecipe
} from '@/api/shoppingListController'
import RecipeSelector from './RecipeSelector.vue'

interface Props {
  visible: boolean
  item?: API.ShoppingListVO
}

interface Emits {
  (e: 'update:visible', visible: boolean): void
  (e: 'success'): void
}

const props = withDefaults(defineProps<Props>(), {
  visible: false,
  item: undefined
})

const emit = defineEmits<Emits>()

// 响应式数据
const loading = ref(false)
const ingredientsLoading = ref(false)
const formRef = ref<FormInstance>()
const ingredientsList = ref<API.IngredientVO[]>([])
const showRecipeModal = ref(false)
const showUnitConversion = ref(false)
const unitConversionMessage = ref('')

// 表单数据
const formData = reactive<{
  ingredientId?: number
  quantity?: number
  unit: string
  note?: string
}>({
  ingredientId: undefined,
  quantity: undefined,
  unit: 'g',
  note: ''
})

// 表单验证规则
const rules = {
  ingredientId: [
    { required: true, message: '请选择食材', trigger: 'change' }
  ],
  quantity: [
    { required: true, message: '请输入数量', trigger: 'blur' },
    { type: 'number', min: 0.01, message: '数量必须大于0', trigger: 'blur' }
  ],
  unit: [
    { required: true, message: '请选择单位', trigger: 'change' }
  ]
}

// 计算属性
const isEdit = computed(() => !!props.item)

// 工具方法
const getCategoryColor = (category: string) => {
  const colors: Record<string, string> = {
    main: 'red',
    auxiliary: 'orange',
    seasoning: 'green',
    other: 'default'
  }
  return colors[category] || 'default'
}

const getCategoryText = (category: string) => {
  const texts: Record<string, string> = {
    main: '主料',
    auxiliary: '辅料',
    seasoning: '调料',
    other: '其他'
  }
  return texts[category] || '其他'
}

const filterIngredients = (input: string, option: any) => {
  const ingredient = ingredientsList.value.find(item => item.id === option.value)
  if (!ingredient) return false
  
  return ingredient.name?.toLowerCase().includes(input.toLowerCase()) ||
         ingredient.category?.toLowerCase().includes(input.toLowerCase())
}

// 数据加载方法
const loadIngredients = async () => {
  if (ingredientsList.value.length > 0) return
  
  ingredientsLoading.value = true
  try {
    const response = await getAllIngredients()
    if (response.data.code === 0 && response.data.data) {
      ingredientsList.value = response.data.data
    }
  } catch (error) {
    message.error('加载食材列表失败')
    console.error('Load ingredients error:', error)
  } finally {
    ingredientsLoading.value = false
  }
}

// 事件处理方法
const handleIngredientChange = (ingredientId: number) => {
  const ingredient = ingredientsList.value.find(item => item.id === ingredientId)
  if (ingredient && ingredient.defaultUnit) {
    // 如果食材有默认单位，自动设置
    if (ingredient.defaultUnit === 'g' || ingredient.defaultUnit === 'kg') {
      formData.unit = ingredient.defaultUnit
    }
  }
}

const handleUnitConversion = async () => {
  if (!formData.quantity || !formData.unit) return
  
  try {
    const targetUnit = formData.unit === 'g' ? 'kg' : 'g'
    const response = await convertUnit({
      quantity: formData.quantity.toString(),
      fromUnit: formData.unit,
      toUnit: targetUnit
    })
    
    if (response.data.code === 0 && response.data.data) {
      const convertedQuantity = parseFloat(response.data.data)
      unitConversionMessage.value = `${formData.quantity} ${formData.unit} = ${convertedQuantity} ${targetUnit}`
      showUnitConversion.value = true
      
      // 询问是否要应用转换
      setTimeout(() => {
        if (confirm(`是否将单位转换为 ${convertedQuantity} ${targetUnit}？`)) {
          formData.quantity = convertedQuantity
          formData.unit = targetUnit
        }
      }, 100)
    }
  } catch (error) {
    message.error('单位转换失败')
    console.error('Unit conversion error:', error)
  }
}

const handleRecipeSelect = async (recipeId: number, servingsMultiplier: number = 1) => {
  try {
    const response = await batchAddFromRecipe({
      recipeId,
      servingsMultiplier
    })
    
    const addedCount = response.data.code === 0 ? (response.data.data || 0) : 0
    message.success(`成功从菜谱添加了 ${addedCount} 个食材`)
    
    showRecipeModal.value = false
    emit('success')
    handleCancel()
  } catch (error) {
    message.error('从菜谱添加食材失败')
    console.error('Add from recipe error:', error)
  }
}

const handleSubmit = async () => {
  if (!formRef.value) return
  
  try {
    await formRef.value.validate()
    
    loading.value = true
    
    if (isEdit.value && props.item) {
      // 编辑模式
      await updateShoppingListItem({
        id: props.item.id!,
        quantity: formData.quantity!,
        unit: formData.unit,
        note: formData.note || undefined
      })
      
      message.success('更新成功')
    } else {
      // 新增模式
      await addShoppingListItem({
        ingredientId: formData.ingredientId!,
        quantity: formData.quantity!,
        unit: formData.unit,
        note: formData.note || undefined
      })
      
      message.success('添加成功')
    }
    
    emit('success')
    handleCancel()
  } catch (error: any) {
    if (error.fields) {
      // 表单验证错误
      return
    }
    
    message.error(isEdit.value ? '更新失败' : '添加失败')
    console.error('Submit error:', error)
  } finally {
    loading.value = false
  }
}

const handleCancel = () => {
  emit('update:visible', false)
  resetForm()
}

const resetForm = () => {
  formData.ingredientId = undefined
  formData.quantity = undefined
  formData.unit = 'g'
  formData.note = ''
  showUnitConversion.value = false
  
  nextTick(() => {
    formRef.value?.resetFields()
  })
}

// 监听器
watch(() => props.visible, (visible) => {
  if (visible) {
    loadIngredients()
    
    if (isEdit.value && props.item) {
      // 编辑模式，填充表单数据
      formData.ingredientId = props.item.ingredientId
      formData.quantity = props.item.quantity
      formData.unit = props.item.unit || 'g'
      formData.note = props.item.note || ''
    } else {
      // 新增模式，重置表单
      resetForm()
    }
  }
})
</script>

<style scoped lang="less">
.ingredient-option {
  display: flex;
  justify-content: space-between;
  align-items: center;
  
  .ingredient-name {
    flex: 1;
    margin-right: 8px;
  }
  
  .ingredient-category {
    flex-shrink: 0;
  }
}

.unit-conversion-tip {
  margin-top: 16px;
}

.quick-actions {
  margin-top: 16px;
  
  :deep(.ant-divider) {
    margin: 12px 0;
  }
}

@media (max-width: 576px) {
  :deep(.ant-modal) {
    width: 95vw !important;
    max-width: none;
  }
  
  .ingredient-option {
    flex-direction: column;
    align-items: flex-start;
    gap: 4px;
  }
}
</style>
