<template>
  <div class="basic-info-step">
    <div class="step-content">
      <!-- 桌面端：左右分栏布局 -->
      <a-row :gutter="[32, 24]" class="desktop-layout">
        <!-- 左侧：封面上传区域 -->
        <a-col :xs="24" :md="10" :lg="8">
          <div class="cover-upload-section">
            <h3 class="section-title">菜谱封面</h3>
            <div class="upload-container">
              <PictureUpload 
                :imageId="formData.coverImageId"
                :onSuccess="handleCoverUpload"
                :localMode="true"
                :dynamicHeight="true"
              />
            </div>
            <div class="upload-tips">
              <p>• 建议尺寸：16:9 或 1:1</p>
              <p>• 支持 JPG、PNG 格式</p>
              <p>• 文件大小不超过 5MB</p>
            </div>
          </div>
        </a-col>

        <!-- 右侧：基本信息表单 -->
        <a-col :xs="24" :md="14" :lg="16">
          <div class="form-section">
            <h3 class="section-title">基本信息</h3>
            
            <a-form
              :model="formData"
              :rules="formRules"
              layout="vertical"
              ref="formRef"
              @finish="handleFormSubmit"
              class="basic-info-form"
            >
              <!-- 菜谱名称 -->
              <a-form-item 
                label="菜谱名称" 
                name="name"
                :required="true"
                :validate-status="hasValidated && !formData.name ? 'error' : ''"
                :help="hasValidated && !formData.name ? '请输入菜谱名称' : ''"
              >
                <a-input
                  v-model:value="formData.name"
                  placeholder="请输入菜谱名称"
                  size="large"
                  :maxlength="50"
                  show-count
                />
              </a-form-item>

              <!-- 菜谱分类 -->
              <a-form-item 
                label="菜谱分类" 
                name="category"
                :required="true"
                :validate-status="hasValidated && !formData.category ? 'error' : ''"
                :help="hasValidated && !formData.category ? '请选择菜谱分类' : ''"
              >
                <a-select
                  v-model:value="formData.category"
                  placeholder="请选择菜谱分类"
                  size="large"
                  :loading="loadingCategories"
                  show-search
                  :filter-option="filterCategoryOption"
                >
                  <a-select-option 
                    v-for="category in categories" 
                    :key="category" 
                    :value="category"
                  >
                    {{ category }}
                  </a-select-option>
                </a-select>
              </a-form-item>

              <!-- 菜谱标签 -->
              <a-form-item 
                label="菜谱标签" 
                name="tags"
              >
                <div class="tags-input-container">
                  <a-select
                    v-model:value="formData.tags"
                    mode="tags"
                    placeholder="请输入或选择标签，按回车添加"
                    size="large"
                    :max-tag-count="5"
                    :max-tag-text-length="10"
                  >
                    <a-select-option 
                      v-for="tag in commonTags" 
                      :key="tag" 
                      :value="tag"
                    >
                      {{ tag }}
                    </a-select-option>
                  </a-select>
                  <div class="tags-tips">
                    <span>常用标签：</span>
                    <a-tag 
                      v-for="tag in commonTags.slice(0, 6)" 
                      :key="tag"
                      @click="addTag(tag)"
                      class="clickable-tag"
                    >
                      {{ tag }}
                    </a-tag>
                  </div>
                </div>
              </a-form-item>

              <!-- 菜谱简介 -->
              <a-form-item 
                label="菜谱简介" 
                name="introduction"
              >
                <a-textarea
                  v-model:value="formData.introduction"
                  placeholder="请简单介绍一下这道菜的特色、口感、适合场合等..."
                  :rows="4"
                  :maxlength="200"
                  show-count
                />
              </a-form-item>
            </a-form>
          </div>
        </a-col>
      </a-row>
    </div>
  </div>
</template>

<script lang="ts" setup>
import { ref, reactive, onMounted, watch } from 'vue'
import { message } from 'ant-design-vue'
import type { FormInstance, Rule } from 'ant-design-vue/es/form'
import PictureUpload from '../common/PictureUpload.vue'
import { RECIPE_CATEGORIES, FLAT_COMMON_TAGS } from '../../constants/recipeConstants'

// Props 和 Emits
interface Props {
  formData: API.RecipeAddRequest & { coverImageId?: string }
}

interface Emits {
  (e: 'update:formData', value: API.RecipeAddRequest & { coverImageId?: string }): void
  (e: 'validate', isValid: boolean): void
}

const props = defineProps<Props>()
const emit = defineEmits<Emits>()

// 表单引用
const formRef = ref<FormInstance>()

// 本地表单数据 - 扩展类型以包含 coverImageId
const formData = reactive<API.RecipeAddRequest & { coverImageId?: string }>({ ...props.formData })

// 分类数据 - 使用常量，无需加载状态
const categories = ref<string[]>([...RECIPE_CATEGORIES])
const loadingCategories = ref(false)

// 常用标签 - 使用常量
const commonTags = ref<string[]>([...FLAT_COMMON_TAGS])

// 是否已经进行过验证（用于控制是否显示错误提示）
const hasValidated = ref(false)

// 表单验证规则
const formRules: Record<string, Rule[]> = {
  name: [
    { required: true, message: '请输入菜谱名称', trigger: 'blur' },
    { min: 2, max: 50, message: '菜谱名称长度应在2-50个字符之间', trigger: 'blur' }
  ],
  category: [
    { required: true, message: '请选择菜谱分类', trigger: 'change' }
  ],
  tags: [
    { 
      validator: (rule, value) => {
        if (value && value.length > 8) {
          return Promise.reject('标签数量不能超过8个')
        }
        return Promise.resolve()
      },
      trigger: 'change'
    }
  ],
  introduction: [
    { max: 200, message: '简介长度不能超过200个字符', trigger: 'blur' }
  ]
}

/**
 * 监听表单数据变化，同步到父组件
 */
watch(
  formData,
  (newData) => {
    emit('update:formData', { ...newData })
    validateForm()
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
 * 处理封面上传成功
 */
const handleCoverUpload = (imageId: string) => {
  formData.coverImageId = imageId
  // 移除这里的成功提示，避免重复显示
}

/**
 * 添加标签
 */
const addTag = (tag: string) => {
  if (!formData.tags) {
    formData.tags = []
  }
  
  if (!formData.tags.includes(tag) && formData.tags.length < 8) {
    formData.tags.push(tag)
  }
}

/**
 * 分类选项过滤
 */
const filterCategoryOption = (input: string, option: any) => {
  return option.children.toLowerCase().includes(input.toLowerCase())
}

/**
 * 验证单个字段
 */
const validateField = () => {
  // 只有在已经进行过验证后才进行实时验证
  if (hasValidated.value) {
    setTimeout(() => {
      validateForm()
    }, 100)
  }
}

/**
 * 验证整个表单
 */
const validateForm = async (showErrors: boolean = false) => {
  if (!formRef.value) return
  
  try {
    await formRef.value.validate()
    emit('validate', true)
  } catch (error) {
    emit('validate', false)
    // 只有在明确要求显示错误时才标记为已验证
    if (showErrors) {
      hasValidated.value = true
    }
  }
}

/**
 * 手动触发验证（用于下一步或保存草稿时调用）
 */
const triggerValidation = async () => {
  hasValidated.value = true
  return await validateForm(true)
}

// 暴露验证方法给父组件
defineExpose({
  triggerValidation
})

/**
 * 表单提交处理
 */
const handleFormSubmit = () => {
  validateForm()
}

/**
 * 初始化分类和标签数据
 * 现在使用前端常量，无需API调用
 */
const initializeData = () => {
  // 分类和标签已经通过常量初始化，这里可以做一些额外的处理
  console.log('菜谱分类和标签数据已加载:', {
    categoriesCount: categories.value.length,
    tagsCount: commonTags.value.length
  })
}

// 组件挂载时初始化数据
onMounted(() => {
  initializeData()
  // 移除初始验证，让表单在初始状态下不显示错误
})
</script>

<style scoped>
.basic-info-step {
  padding: 32px;
  max-width: 100%;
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

/* 封面上传区域 */
.cover-upload-section {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.upload-container {
  margin-bottom: 16px;
  flex: 1;
  display: flex;
  flex-direction: column;
}

.upload-container :deep(.picture-upload) {
  height: 100%;
  min-height: 300px;
}

.upload-tips {
  background: #f6f8fa;
  border-radius: 6px;
  padding: 12px;
  font-size: 13px;
  color: #666;
}

.upload-tips p {
  margin: 4px 0;
}

/* 表单区域 */
.form-section {
  height: 100%;
}

.basic-info-form {
  max-width: 100%;
}

.basic-info-form :deep(.ant-form-item-label) {
  font-weight: 500;
}

/* 标签输入区域 */
.tags-input-container {
  width: 100%;
}

.tags-tips {
  margin-top: 8px;
  font-size: 13px;
  color: #666;
}

.tags-tips span {
  margin-right: 8px;
}

.clickable-tag {
  cursor: pointer;
  margin: 2px 4px;
  transition: all 0.2s;
}

.clickable-tag:hover {
  background-color: #f97316;
  color: white;
  border-color: #f97316;
}

/* 宽屏幕优化 */
@media (min-width: 1200px) {
  .basic-info-step {
    padding: 48px;
  }
  
  .desktop-layout {
    margin: 0 -16px;
  }
  
  .desktop-layout > .ant-col {
    padding: 0 16px;
  }
  
  .upload-container :deep(.picture-upload) {
    min-height: 400px;
  }
}

/* 响应式适配 */
@media (max-width: 768px) {
  .basic-info-step {
    padding: 16px;
  }
  
  .desktop-layout {
    margin: 0 !important;
  }
  
  .desktop-layout > .ant-col {
    padding: 0 !important;
    margin-bottom: 24px;
  }
  
  .section-title {
    font-size: 16px;
    margin-bottom: 16px;
  }
  
  .upload-tips {
    font-size: 12px;
    padding: 8px;
  }
  
  .tags-tips {
    font-size: 12px;
  }
  
  .upload-container :deep(.picture-upload) {
    min-height: 250px;
  }
}

@media (max-width: 480px) {
  .basic-info-step {
    padding: 12px;
  }
  
  .section-title {
    font-size: 15px;
    margin-bottom: 12px;
  }
  
  .basic-info-form :deep(.ant-input),
  .basic-info-form :deep(.ant-select-selector),
  .basic-info-form :deep(.ant-input-number) {
    font-size: 16px; /* 防止iOS缩放 */
  }
}

/* 深色模式适配 */
@media (prefers-color-scheme: dark) {
  .upload-tips {
    background: #1f1f1f;
    color: #ccc;
  }
  
  .section-title {
    color: #fff;
  }
  
  .tags-tips {
    color: #ccc;
  }
}
</style>