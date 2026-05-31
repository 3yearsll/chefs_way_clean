<template>
  <div class="steps-input-step">
    <div class="step-content">
      <!-- 添加步骤按钮 -->
      <div class="add-step-section">
        <a-button 
          type="primary" 
          size="large"
          @click="handleAddStep"
          :icon="h(PlusOutlined)"
        >
          添加步骤
        </a-button>
      </div>

      <!-- 步骤列表 -->
      <div class="steps-list-section">
        <h3 class="section-title">
          制作步骤 
          <span class="steps-count">({{ formData.length }})</span>
        </h3>
        
        <div v-if="formData.length === 0" class="empty-state">
          <a-empty 
            description="还没有添加任何制作步骤"
            :image="Empty.PRESENTED_IMAGE_SIMPLE"
          >
            <a-button type="primary" @click="handleAddStep">
              添加第一个步骤
            </a-button>
          </a-empty>
        </div>
        
        <div v-else class="steps-list">
          <div 
            v-for="(step, index) in formData" 
            :key="step.id || index"
            class="step-item"
          >
            <div class="step-header">
              <div class="step-number">
                步骤 {{ index + 1 }}
              </div>
              <div class="step-actions">
                <a-button 
                  type="text" 
                  size="small"
                  :disabled="index === 0"
                  @click="handleMoveStep(index, 'up')"
                  :icon="h(UpOutlined)"
                  title="上移"
                />
                <a-button 
                  type="text" 
                  size="small"
                  :disabled="index === formData.length - 1"
                  @click="handleMoveStep(index, 'down')"
                  :icon="h(DownOutlined)"
                  title="下移"
                />
                <a-button 
                  type="text" 
                  danger
                  size="small"
                  @click="handleRemoveStep(index)"
                  :icon="h(DeleteOutlined)"
                  title="删除"
                />
              </div>
            </div>
            
            <div class="step-form">
              <a-form layout="vertical">
                <!-- 步骤标题 -->
                <a-form-item 
                  label="步骤标题"
                  :required="true"
                >
                  <a-input
                    v-model:value="step.title"
                    placeholder="请输入步骤标题，如：准备食材、炒制等"
                    size="large"
                    :maxlength="50"
                    show-count
                    @blur="validateSteps"
                  />
                </a-form-item>

                <!-- 步骤说明 -->
                <a-form-item 
                  label="详细说明"
                  :required="true"
                >
                  <a-textarea
                    v-model:value="step.note"
                    placeholder="请详细描述这个步骤的具体操作方法..."
                    :rows="4"
                    :maxlength="500"
                    show-count
                    @blur="validateSteps"
                  />
                </a-form-item>

                <!-- 预估时间和并行标记 -->
                <a-row :gutter="16">
                  <a-col :xs="24" :sm="12">
                    <a-form-item label="预估时间（分钟）">
                      <a-input-number
                        v-model:value="step.estMinutes"
                        :min="1"
                        :max="300"
                        placeholder="预估时间"
                        style="width: 100%"
                        @change="validateSteps"
                      />
                    </a-form-item>
                  </a-col>
                  <a-col :xs="24" :sm="12">
                    <a-form-item label="并行操作">
                      <a-checkbox 
                        v-model:checked="step.parallelizable"
                        @change="validateSteps"
                      >
                        可与其他步骤同时进行
                      </a-checkbox>
                    </a-form-item>
                  </a-col>
                </a-row>
              </a-form>
            </div>
          </div>
        </div>
      </div>

      <!-- 步骤模板快速添加 -->
      <div class="templates-section" v-if="stepTemplates.length > 0">
        <h4 class="templates-title">常用步骤模板</h4>
        <div class="templates-grid">
          <a-card 
            v-for="template in stepTemplates" 
            :key="template.title"
            size="small"
            hoverable
            @click="handleAddFromTemplate(template)"
            class="template-card"
          >
            <div class="template-content">
              <div class="template-title">{{ template.title }}</div>
              <div class="template-desc">{{ template.note?.substring(0, 30) }}...</div>
            </div>
          </a-card>
        </div>
      </div>
    </div>
  </div>
</template>

<script lang="ts" setup>
import { ref, reactive, watch, onMounted, h } from 'vue'
import { message, Empty } from 'ant-design-vue'
import { 
  PlusOutlined, 
  UpOutlined, 
  DownOutlined, 
  DeleteOutlined 
} from '@ant-design/icons-vue'

// Props 和 Emits
interface Props {
  formData: API.RecipeStepUpsertItem[]
}

interface Emits {
  (e: 'update:formData', value: API.RecipeStepUpsertItem[]): void
  (e: 'validate', isValid: boolean): void
}

const props = defineProps<Props>()
const emit = defineEmits<Emits>()

// 本地表单数据
const formData = reactive<API.RecipeStepUpsertItem[]>([...props.formData])

// 步骤模板
const stepTemplates = ref<API.RecipeStepUpsertItem[]>([
  {
    title: '准备食材',
    note: '将所有食材洗净，按照用量准备好，切配完成',
    estMinutes: 10,
    parallelizable: false,
    positionX: 100,
    positionY: 50
  },
  {
    title: '热锅下油',
    note: '热锅，倒入适量食用油，油温升至6-7成热',
    estMinutes: 2,
    parallelizable: false,
    positionX: 100,
    positionY: 200
  },
  {
    title: '爆炒调味',
    note: '下入调料爆炒出香味，注意火候控制',
    estMinutes: 3,
    parallelizable: false,
    positionX: 100,
    positionY: 350
  },
  {
    title: '焖煮入味',
    note: '加入适量水或高汤，盖锅焖煮至食材软烂入味',
    estMinutes: 15,
    parallelizable: false,
    positionX: 100,
    positionY: 500
  },
  {
    title: '装盘上桌',
    note: '关火装盘，撒上葱花或香菜点缀，趁热享用',
    estMinutes: 2,
    parallelizable: false,
    positionX: 100,
    positionY: 650
  }
])

/**
 * 监听表单数据变化
 */
watch(
  formData,
  (newData) => {
    emit('update:formData', [...newData])
    validateSteps()
  },
  { deep: true }
)

/**
 * 监听父组件数据变化
 */
watch(
  () => props.formData,
  (newData) => {
    formData.splice(0, formData.length, ...newData)
  },
  { deep: true }
)

/**
 * 添加新步骤
 */
const handleAddStep = () => {
  // 计算新步骤的默认位置
  const stepIndex = formData.length
  const defaultX = 100 // 距离左边的固定距离
  const defaultY = 50 + (stepIndex * 150) // 垂直间隔150px
  
  const newStep: API.RecipeStepUpsertItem = {
    title: '',
    note: '',
    estMinutes: 5,
    parallelizable: false,
    positionX: defaultX,
    positionY: defaultY
  }
  
  formData.push(newStep)
  message.success('已添加新步骤')
}

/**
 * 从模板添加步骤
 */
const handleAddFromTemplate = (template: API.RecipeStepUpsertItem) => {
  // 计算新步骤的默认位置
  const stepIndex = formData.length
  const defaultX = 100 // 距离左边的固定距离
  const defaultY = 50 + (stepIndex * 150) // 垂直间隔150px
  
  const newStep: API.RecipeStepUpsertItem = {
    ...template,
    positionX: defaultX,
    positionY: defaultY
  }
  
  formData.push(newStep)
  message.success(`已添加步骤：${template.title}`)
}

/**
 * 移动步骤
 */
const handleMoveStep = (index: number, direction: 'up' | 'down') => {
  const targetIndex = direction === 'up' ? index - 1 : index + 1
  
  if (targetIndex < 0 || targetIndex >= formData.length) {
    return
  }
  
  // 交换位置
  const temp = formData[index]
  formData[index] = formData[targetIndex]
  formData[targetIndex] = temp
  
  message.success('步骤顺序已调整')
}

/**
 * 删除步骤
 */
const handleRemoveStep = (index: number) => {
  const step = formData[index]
  formData.splice(index, 1)
  message.success(`已删除步骤：${step.title || '未命名步骤'}`)
}

/**
 * 验证步骤
 */
const validateSteps = () => {
  const isValid = formData.length > 0 && 
    formData.every(step => step.title && step.title.trim() && step.note && step.note.trim())
  
  emit('validate', isValid)
}

// 组件挂载时验证
onMounted(() => {
  validateSteps()
})
</script>

<style scoped>
.steps-input-step {
  padding: 32px;
}

/* 宽屏幕优化 */
@media (min-width: 1200px) {
  .steps-input-step {
    padding: 48px;
  }
  
  .steps-list {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 24px;
    align-items: start;
  }
  
  .step-item {
    break-inside: avoid;
  }
  
  .templates-grid {
    grid-template-columns: repeat(auto-fill, minmax(250px, 1fr));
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

/* 添加步骤区域 */
.add-step-section {
  margin-bottom: 32px;
  text-align: center;
}

/* 步骤计数 */
.steps-count {
  font-size: 14px;
  color: #666;
  font-weight: normal;
}

/* 空状态 */
.empty-state {
  text-align: center;
  padding: 40px 0;
}

/* 步骤列表 */
.steps-list {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.step-item {
  background: white;
  border: 1px solid #e8e8e8;
  border-radius: 8px;
  overflow: hidden;
  transition: all 0.2s;
}

.step-item:hover {
  border-color: #1890ff;
  box-shadow: 0 4px 12px rgba(24, 144, 255, 0.1);
}

/* 步骤头部 */
.step-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 20px;
  background: #f6f8fa;
  border-bottom: 1px solid #e8e8e8;
}

.step-number {
  font-size: 16px;
  font-weight: 600;
  color: #1890ff;
}

.step-actions {
  display: flex;
  gap: 4px;
}

/* 步骤表单 */
.step-form {
  padding: 20px;
}

.step-form :deep(.ant-form-item-label) {
  font-weight: 500;
}

/* 模板区域 */
.templates-section {
  margin-top: 40px;
  padding-top: 24px;
  border-top: 1px solid #e8e8e8;
}

.templates-title {
  font-size: 16px;
  font-weight: 600;
  color: #262626;
  margin-bottom: 16px;
}

.templates-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 12px;
}

.template-card {
  cursor: pointer;
  transition: all 0.2s;
}

.template-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.template-content {
  padding: 4px 0;
}

.template-title {
  font-weight: 500;
  color: #262626;
  margin-bottom: 4px;
}

.template-desc {
  font-size: 12px;
  color: #666;
  line-height: 1.4;
}

/* 响应式适配 */
@media (max-width: 768px) {
  .steps-input-step {
    padding: 16px;
  }
  
  .section-title {
    font-size: 16px;
    margin-bottom: 16px;
  }
  
  .step-header {
    padding: 10px 16px;
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
  }
  
  .step-actions {
    align-self: flex-end;
  }
  
  .step-form {
    padding: 16px;
  }
  
  .templates-grid {
    grid-template-columns: 1fr;
  }
  
  .templates-section {
    margin-top: 24px;
    padding-top: 16px;
  }
}

@media (max-width: 480px) {
  .steps-input-step {
    padding: 12px;
  }
  
  .step-header {
    padding: 8px 12px;
  }
  
  .step-form {
    padding: 12px;
  }
  
  .step-number {
    font-size: 14px;
  }
  
  .template-card {
    margin-bottom: 8px;
  }
}

/* 深色模式适配 */
@media (prefers-color-scheme: dark) {
  .step-item {
    background: #1f1f1f;
    border-color: #333;
  }
  
  .step-header {
    background: #2a2a2a;
    border-color: #333;
  }
  
  .section-title {
    color: #fff;
  }
  
  .step-number {
    color: #40a9ff;
  }
  
  .template-title {
    color: #fff;
  }
  
  .template-desc {
    color: #ccc;
  }
}
</style>