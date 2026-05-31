<template>
  <div class="recipe-create-container">
    <!-- 步骤条 -->
    <div class="steps-container">
      <a-steps 
        :current="currentStep - 1" 
        :items="stepItems"
        @change="handleStepChange"
        class="recipe-steps"
      />
    </div>

    <!-- 当前阶段内容区域 -->
    <div class="content-container">
      <div class="step-content">
        <!-- 阶段1：基本信息 -->
        <BasicInfoStep 
          v-if="currentStep === 1"
          ref="basicInfoStepRef"
          v-model:formData="formData.basic"
          @validate="handleStepValidate"
        />
        
        <!-- 阶段2：食材配料 -->
        <IngredientsStep 
          v-if="currentStep === 2"
          ref="ingredientsStepRef"
          v-model:formData="formData.ingredients"
          @validate="handleStepValidate"
        />
        
        <!-- 阶段3：制作步骤 -->
        <StepsInputStep 
          v-if="currentStep === 3"
          ref="stepsInputStepRef"
          v-model:formData="formData.steps"
          @validate="handleStepValidate"
        />
      </div>
    </div>

    <!-- 操作按钮区 -->
    <div class="actions-container">
      <div class="actions-content">
        <a-button 
          v-if="currentStep > 1"
          @click="handlePrevStep"
          size="large"
        >
          上一步
        </a-button>
        
        <div class="right-actions">
          <a-button 
            @click="handleSaveDraft"
            :loading="savingDraft"
            size="large"
          >
            保存草稿
          </a-button>
          
          <a-button 
            v-if="currentStep < 3"
            type="primary"
            @click="handleNextStep"
            :loading="validating"
            size="large"
          >
            下一步
          </a-button>
          
          <a-button 
            v-if="currentStep === 3"
            type="primary"
            @click="handleSubmit"
            :loading="progressSubmit.isSubmitting.value"
            size="large"
          >
            完成创建
          </a-button>
        </div>
      </div>
    </div>

    <!-- 渐进式提交进度显示 -->
    <div v-if="progressSubmit.isSubmitting.value" class="progress-overlay">
      <div class="progress-container">
        <div class="progress-content">
          <h3>正在创建菜谱...</h3>
          <a-progress 
            :percent="progressSubmit.currentProgress.value" 
            :status="progressSubmit.currentProgress.value === 100 ? 'success' : 'active'"
            stroke-color="#f97316"
          />
          <p class="progress-stage">{{ progressSubmit.currentStage.value }}</p>
          
          <!-- 详细步骤显示 -->
          <div class="stages-list">
            <div 
              v-for="stage in progressSubmit.stages" 
              :key="stage.name"
              class="stage-item"
              :class="{
                'stage-pending': stage.status === 'pending',
                'stage-running': stage.status === 'running',
                'stage-success': stage.status === 'success',
                'stage-error': stage.status === 'error'
              }"
            >
              <div class="stage-icon">
                <a-spin v-if="stage.status === 'running'" size="small" />
                <span v-else-if="stage.status === 'success'" class="success-icon">✓</span>
                <span v-else-if="stage.status === 'error'" class="error-icon">✗</span>
                <span v-else class="pending-icon">○</span>
              </div>
              <span class="stage-text">{{ stage.description }}</span>
              <span v-if="stage.error" class="stage-error">{{ stage.error }}</span>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script lang="ts" setup>
import { ref, reactive, onMounted } from 'vue'
import { message } from 'ant-design-vue'
import { useRouter } from 'vue-router'
import BasicInfoStep from '@/components/recipe/BasicInfoStep.vue'
import IngredientsStep from '@/components/recipe/IngredientsStep.vue'
import StepsInputStep from '@/components/recipe/StepsInputStep.vue'
import { addRecipe, uploadRecipeCover, saveRecipeSteps } from '@/api/recipeController'
import { batchAddIngredientsToRecipe } from '@/api/recipeIngredientsController'
import { useProgressiveSubmit } from '@/composables/useProgressiveSubmit'
import { getGlobalImageManager } from '@/composables/useImageManager'

// 路由
const router = useRouter()

// 当前步骤
const currentStep = ref<number>(1)

// 组件引用
const basicInfoStepRef = ref()
const ingredientsStepRef = ref()
const stepsInputStepRef = ref()

// 渐进式提交管理器
const progressSubmit = useProgressiveSubmit()
const imageManager = getGlobalImageManager()

// 步骤配置
const stepItems = [
  {
    title: '基本信息',
    description: '菜谱名称、分类、标签等'
  },
  {
    title: '食材配料',
    description: '添加所需食材和用量'
  },
  {
    title: '制作步骤',
    description: '详细的制作过程'
  }
]

// 表单数据
const formData = reactive<{
  basic: API.RecipeAddRequest
  ingredients: {
    servings: number
    items: API.RecipeIngredientAddRequest[]
  }
  steps: API.RecipeStepUpsertItem[]
}>({
  basic: {
    name: '',
    category: '',
    tags: [],
    introduction: '',
    coverKey: '',
    coverImageId: '' // 新增：本地图片ID
  },
  ingredients: {
    servings: 2, // 默认2人份
    items: []
  },
  steps: []
})

// 加载状态
const validating = ref(false)
const savingDraft = ref(false)
const submitting = ref(false)

// 步骤验证状态
const stepValidationStatus = reactive({
  1: false,
  2: false,
  3: false
})

/**
 * 处理步骤切换
 */
const handleStepChange = async (step: number) => {
  const targetStep = step + 1
  
  // 如果是向前跳转，需要验证当前步骤
  if (targetStep > currentStep.value) {
    const isValid = await validateCurrentStep()
    if (!isValid) {
      return
    }
  }
  
  currentStep.value = targetStep
  saveFormDataToLocal()
}

/**
 * 上一步
 */
const handlePrevStep = () => {
  if (currentStep.value > 1) {
    currentStep.value--
    saveFormDataToLocal()
  }
}

/**
 * 下一步
 */
const handleNextStep = async () => {
  const isValid = await validateCurrentStep()
  if (isValid && currentStep.value < 3) {
    currentStep.value++
    saveFormDataToLocal()
  }
}

/**
 * 验证当前步骤
 */
const validateCurrentStep = async (): Promise<boolean> => {
  validating.value = true
  
  try {
    let isValid = false
    
    switch (currentStep.value) {
      case 1:
        // 调用基本信息步骤的验证方法
        if (basicInfoStepRef.value && basicInfoStepRef.value.triggerValidation) {
          await basicInfoStepRef.value.triggerValidation()
        }
        // 验证基本信息
        isValid = !!(formData.basic.name && formData.basic.category)
        if (!isValid) {
          message.error('请填写菜谱名称和分类')
        }
        break
      case 2:
        // 调用食材步骤的验证方法（如果有的话）
        if (ingredientsStepRef.value && ingredientsStepRef.value.triggerValidation) {
          await ingredientsStepRef.value.triggerValidation()
        }
        // 验证食材
        isValid = formData.ingredients.items.length > 0
        if (!isValid) {
          message.error('请至少添加一个食材')
        }
        break
      case 3:
        // 调用步骤输入的验证方法（如果有的话）
        if (stepsInputStepRef.value && stepsInputStepRef.value.triggerValidation) {
          await stepsInputStepRef.value.triggerValidation()
        }
        // 验证步骤
        isValid = formData.steps.length > 0
        if (!isValid) {
          message.error('请至少添加一个制作步骤')
        }
        break
    }
    
    stepValidationStatus[currentStep.value as keyof typeof stepValidationStatus] = isValid
    return isValid
  } finally {
    validating.value = false
  }
}

/**
 * 处理步骤验证回调
 */
const handleStepValidate = (isValid: boolean) => {
  stepValidationStatus[currentStep.value as keyof typeof stepValidationStatus] = isValid
}

/**
 * 保存草稿
 */
const handleSaveDraft = async () => {
  savingDraft.value = true
  
  try {
    saveFormDataToLocal()
    message.success('草稿已保存')
  } catch (error) {
    message.error('保存草稿失败')
    console.error('保存草稿失败:', error)
  } finally {
    savingDraft.value = false
  }
}

/**
 * 提交创建菜谱 - 渐进式提交
 */
const handleSubmit = async () => {
  // 验证所有步骤
  const isValid = await validateCurrentStep()
  if (!isValid) {
    return
  }
  
  // 开始渐进式提交
  progressSubmit.startSubmit()
  
  try {
    let recipeId: number | null = null
    
    // 阶段1: 上传封面图片
    if (formData.basic.coverImageId) {
      progressSubmit.startStage('upload-cover')
      const coverFile = imageManager.getImageFile(formData.basic.coverImageId)
      if (coverFile) {
        const coverResponse = await uploadRecipeCover(
          0,
          true,
          coverFile
        )
        
        if (coverResponse.data.code === 0 && coverResponse.data.data) {
          formData.basic.coverKey = coverResponse.data.data
          imageManager.markAsUploaded(formData.basic.coverImageId, coverResponse.data.data)
          progressSubmit.completeStage('upload-cover')
        } else {
          throw new Error('封面上传失败: ' + coverResponse.data.message)
        }
      } else {
        progressSubmit.completeStage('upload-cover') // 没有封面图片，直接完成
      }
    } else {
      progressSubmit.completeStage('upload-cover') // 没有封面图片，直接完成
    }
    
    // 阶段2: 创建菜谱基础信息
    progressSubmit.startStage('create-recipe')
    const recipeData = {
      name: formData.basic.name,
      category: formData.basic.category,
      tags: formData.basic.tags,
      introduction: formData.basic.introduction,
      coverKey: formData.basic.coverKey
    }
    
    const recipeResponse = await addRecipe(recipeData)
    
    if (recipeResponse.data.code !== 0 || !recipeResponse.data.data) {
      throw new Error(recipeResponse.data.message || '创建菜谱失败')
    }
    
    recipeId = recipeResponse.data.data.id
    if (!recipeId) {
      throw new Error('获取菜谱ID失败')
    }
    
    progressSubmit.completeStage('create-recipe')
    
    // 阶段3: 添加食材
    progressSubmit.startStage('add-ingredients')
    if (formData.ingredients.items.length > 0) {
      const ingredientsRequest: API.RecipeIngredientBatchRequest = {
        recipeId: recipeId,
        ingredients: formData.ingredients.items.map(item => ({
          ...item,
          recipeId: recipeId
        }))
      }
      
      const ingredientsResponse = await batchAddIngredientsToRecipe(ingredientsRequest)
      
      if (ingredientsResponse.data.code !== 0) {
        console.warn('添加食材失败:', ingredientsResponse.data.message)
        progressSubmit.failStage('add-ingredients', '食材添加失败，但不影响菜谱创建')
      } else {
        progressSubmit.completeStage('add-ingredients')
      }
    } else {
      progressSubmit.completeStage('add-ingredients')
    }
    
    // 阶段4: 上传步骤图片 (暂时跳过)
    progressSubmit.completeStage('upload-step-images')
    
    // 阶段5: 保存制作步骤
    progressSubmit.startStage('save-steps')
    if (formData.steps.length > 0) {
      // 为步骤分配默认位置
      const stepsWithPositions = formData.steps.map((step, index) => {
        // 计算默认位置：垂直排列，每个步骤间隔150px
        const defaultX = 100 // 距离左边的固定距离
        const defaultY = 50 + (index * 150) // 垂直间隔150px
        
        return {
          ...step,
          positionX: step.positionX ?? defaultX,
          positionY: step.positionY ?? defaultY
        }
      })
      
      const stepsRequest: API.RecipeStepBulkSaveRequest = {
        recipeId: recipeId,
        items: stepsWithPositions
      }
      
      const stepsResponse = await saveRecipeSteps({
        recipeId: recipeId
      }, stepsRequest)
      
      if (stepsResponse.data.code !== 0) {
        console.warn('保存步骤失败:', stepsResponse.data.message)
        progressSubmit.failStage('save-steps', '步骤保存失败，但不影响菜谱创建')
      } else {
        progressSubmit.completeStage('save-steps')
      }
    } else {
      progressSubmit.completeStage('save-steps')
    }
    
    // 完成提交
    progressSubmit.completeSubmit()
    
    message.success('菜谱创建成功！')
    
    // 清除本地数据
    clearLocalFormData()
    imageManager.clearAll()
    
    // 延迟跳转，让用户看到完成状态
    setTimeout(() => {
      router.push(`/recipe/${recipeId}`)
    }, 1500)
    
  } catch (error: any) {
    progressSubmit.failSubmit(error.message || '创建菜谱失败')
    console.error('创建菜谱失败:', error)
  }
}

/**
 * 保存表单数据到本地存储
 */
const saveFormDataToLocal = () => {
  try {
    const dataToSave = {
      currentStep: currentStep.value,
      formData: formData,
      timestamp: Date.now()
    }
    localStorage.setItem('recipe-create-draft', JSON.stringify(dataToSave))
  } catch (error) {
    console.error('保存本地数据失败:', error)
  }
}

/**
 * 从本地存储恢复表单数据
 */
const loadFormDataFromLocal = () => {
  try {
    const savedData = localStorage.getItem('recipe-create-draft')
    if (savedData) {
      const parsed = JSON.parse(savedData)
      
      // 检查数据是否过期（24小时）
      const isExpired = Date.now() - parsed.timestamp > 24 * 60 * 60 * 1000
      if (!isExpired) {
        currentStep.value = parsed.currentStep || 1
        Object.assign(formData, parsed.formData)
        message.info('已恢复上次编辑的草稿')
      } else {
        clearLocalFormData()
      }
    }
  } catch (error) {
    console.error('加载本地数据失败:', error)
    clearLocalFormData()
  }
}

/**
 * 清除本地表单数据
 */
const clearLocalFormData = () => {
  localStorage.removeItem('recipe-create-draft')
}

// 组件挂载时恢复草稿
onMounted(() => {
  loadFormDataFromLocal()
})
</script>

<style scoped>
.recipe-create-container {
  min-height: 100vh;
  background: linear-gradient(135deg, #fff7ed 0%, #fed7aa 100%);
  display: flex;
  flex-direction: column;
}

.steps-container {
  background: linear-gradient(135deg, #fdba74 0%, #fb923c 100%);
  padding: 24px;
  box-shadow: 0 4px 16px rgba(253, 186, 116, 0.12);
  position: sticky;
  top: 0;
  z-index: 100;
}

.recipe-steps {
  max-width: 1200px;
  margin: 0 auto;
}

.steps-container :deep(.ant-steps-item-title) {
  color: white !important;
  font-weight: 500;
}

.steps-container :deep(.ant-steps-item-description) {
  color: rgba(255, 255, 255, 0.8) !important;
}

.steps-container :deep(.ant-steps-item-icon) {
  background: rgba(255, 255, 255, 0.2) !important;
  border-color: rgba(255, 255, 255, 0.3) !important;
}

.steps-container :deep(.ant-steps-item-process .ant-steps-item-icon) {
  background: white !important;
  border-color: white !important;
}

.steps-container :deep(.ant-steps-item-process .ant-steps-item-icon .ant-steps-icon) {
  color: #fb923c !important;
}

.steps-container :deep(.ant-steps-item-finish .ant-steps-item-icon) {
  background: #fdba74 !important;
  border-color: #fdba74 !important;
}

.steps-container :deep(.ant-steps-item-finish .ant-steps-item-icon .ant-steps-icon) {
  color: white !important;
}

.content-container {
  flex: 1;
  padding: 24px;
}

.step-content {
  max-width: 1200px;
  margin: 0 auto;
  background: white;
  border-radius: 12px;
  box-shadow: 0 4px 16px rgba(234, 88, 12, 0.1);
  min-height: 500px;
  border: 1px solid #fed7aa;
}

.actions-container {
  background: linear-gradient(135deg, #fef7f0 0%, #fed7aa 100%);
  padding: 16px 24px;
  box-shadow: 0 -2px 8px rgba(234, 88, 12, 0.1);
  position: sticky;
  bottom: 0;
  z-index: 100;
  border-top: 1px solid #fed7aa;
}

.actions-content {
  max-width: 1200px;
  margin: 0 auto;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.right-actions {
  display: flex;
  gap: 12px;
}

.actions-content :deep(.ant-btn-primary) {
  background: #f97316;
  border-color: #f97316;
}

.actions-content :deep(.ant-btn-primary:hover) {
  background: #ea580c;
  border-color: #ea580c;
}

.actions-content :deep(.ant-btn-default) {
  border-color: #f97316;
  color: #f97316;
}

.actions-content :deep(.ant-btn-default:hover) {
  border-color: #ea580c;
  color: #ea580c;
}

/* 响应式适配 */
@media (max-width: 768px) {
  .steps-container {
    padding: 16px;
  }
  
  .content-container {
    padding: 16px;
  }
  
  .actions-container {
    padding: 12px 16px;
  }
  
  .actions-content {
    flex-direction: column;
    gap: 12px;
  }
  
  .right-actions {
    width: 100%;
    justify-content: center;
  }
  
  .recipe-steps :deep(.ant-steps-item-description) {
    display: none;
  }
}

@media (max-width: 480px) {
  .right-actions {
    flex-direction: column;
    width: 100%;
  }
  
  .right-actions .ant-btn {
    width: 100%;
  }
}

/* 渐进式提交进度样式 */
.progress-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.7);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
}

.progress-container {
  background: white;
  border-radius: 12px;
  padding: 32px;
  max-width: 500px;
  width: 90%;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.3);
}

.progress-content h3 {
  text-align: center;
  margin-bottom: 24px;
  color: #333;
  font-size: 18px;
}

.progress-stage {
  text-align: center;
  margin-top: 16px;
  color: #666;
  font-size: 14px;
}

.stages-list {
  margin-top: 24px;
  max-height: 200px;
  overflow-y: auto;
}

.stage-item {
  display: flex;
  align-items: center;
  padding: 8px 0;
  border-bottom: 1px solid #f0f0f0;
}

.stage-item:last-child {
  border-bottom: none;
}

.stage-icon {
  width: 24px;
  height: 24px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 12px;
  font-size: 14px;
}

.stage-text {
  flex: 1;
  font-size: 14px;
}

.stage-error {
  font-size: 12px;
  color: #ff4d4f;
  margin-left: 8px;
}

.stage-pending .stage-icon {
  color: #d9d9d9;
}

.stage-running .stage-icon {
  color: #f97316;
}

.stage-success .stage-icon {
  color: #52c41a;
}

.stage-error .stage-icon {
  color: #ff4d4f;
}

.success-icon, .error-icon, .pending-icon {
  font-weight: bold;
}

/* 响应式适配 */
@media (max-width: 768px) {
  .progress-container {
    padding: 24px;
    margin: 16px;
  }
  
  .progress-content h3 {
    font-size: 16px;
  }
  
  .stage-text {
    font-size: 13px;
  }
}
</style>