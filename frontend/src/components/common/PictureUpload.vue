<template>
  <div class="picture-upload">
    <div 
      ref="imageContainerRef"
      class="recipe-image-container"
      :class="{ 'dynamic-height': dynamicHeight }"
      :style="dynamicHeight ? { height: containerHeight + 'px' } : {}"
    >
      <a-image
        :src="displayImageUrl"
        class="recipe-image"
        :class="{ 'dynamic-image': dynamicHeight }"
        @load="handleImageLoad"
      />
    </div>
    <div class="picture-upload-button">
        <a-upload
        name="file"
        :show-upload-list="false"
        :before-upload="beforeUpload"
        :custom-request="handleUpload" 
        >
        <div >
            <loading-outlined v-if="loading"></loading-outlined>
            <a-button v-if="hasImage">
                <span><upload-outlined></upload-outlined>
                更新封面
                </span>
            </a-button>
        <a-button v-else>
        <upload-outlined></upload-outlined>
        上传封面
        </a-button>
        </div>
        </a-upload>
    </div>
  </div>
</template>
<script lang="ts" setup>
import { computed, ref, nextTick, onMounted, onUnmounted } from 'vue'
import { PlusOutlined, LoadingOutlined,UploadOutlined } from '@ant-design/icons-vue'
import { message } from 'ant-design-vue'
import type { UploadChangeParam, UploadProps } from 'ant-design-vue'
import { uploadRecipeCover } from '@/api/recipeController'
import defaultCoverUrlPath from '@/assest/images/DefaultImage.jpg'
import { getGlobalImageManager } from '@/composables/useImageManager'

interface Props {
    recipeId?:string
  url?:string
  onSuccess?: (newPicture: string) => void
  isCreating?: boolean
  dynamicHeight?: boolean // 新增：是否启用动态高度
  localMode?: boolean // 新增：本地预览模式
  imageId?: string // 新增：图片ID（本地模式使用）
}

const defaultCoverUrl = ref<string>(defaultCoverUrlPath)
const props = withDefaults(defineProps<Props>(), {
  dynamicHeight: false,
  localMode: false
})

const loading = ref<boolean>(false)
const imageManager = getGlobalImageManager()

const hasImage= computed(()=>{
    if (props.localMode && props.imageId) {
        return imageManager.getPreviewUrl(props.imageId) !== null
    }
    return props.url===null?false:true
})

// 计算显示的图片URL
const displayImageUrl = computed(() => {
    if (props.localMode && props.imageId) {
        return imageManager.getPreviewUrl(props.imageId) || defaultCoverUrl.value
    }
    return props.url || defaultCoverUrl.value
})

// 动态高度相关
const imageContainerRef = ref<HTMLElement>()
const containerHeight = ref<number>(300) // 默认高度
const imageLoaded = ref<boolean>(false)

/**
 * 处理图片加载完成
 */
const handleImageLoad = async (event: Event) => {
  if (!props.dynamicHeight) return
  
  await nextTick()
  
  const img = event.target as HTMLImageElement
  if (!img || !imageContainerRef.value) return
  
  const { naturalWidth, naturalHeight } = img
  if (naturalWidth === 0 || naturalHeight === 0) return
  
  const containerWidth = imageContainerRef.value.offsetWidth
  if (containerWidth === 0) return
  
  // 计算基于容器宽度的高度
  const calculatedHeight = (containerWidth * naturalHeight) / naturalWidth
  
  // 设置合理的高度范围
  const minHeight = 200
  const maxHeight = 600
  const finalHeight = Math.max(minHeight, Math.min(maxHeight, calculatedHeight))
  
  containerHeight.value = finalHeight
  imageLoaded.value = true
}

/**
 * 处理窗口大小变化
 */
const handleResize = () => {
  if (!props.dynamicHeight || !imageLoaded.value || !imageContainerRef.value) return
  
  // 重新触发图片加载事件来重新计算高度
  const img = imageContainerRef.value.querySelector('img')
  if (img && img.complete) {
    handleImageLoad({ target: img } as Event)
  }
}

// 监听窗口大小变化
onMounted(() => {
  if (props.dynamicHeight) {
    window.addEventListener('resize', handleResize)
    
    // 如果图片已经加载，立即计算高度
    nextTick(() => {
      const img = imageContainerRef.value?.querySelector('img')
      if (img && img.complete) {
        handleImageLoad({ target: img } as unknown as Event)
      }
    })
  }
})

onUnmounted(() => {
  if (props.dynamicHeight) {
    window.removeEventListener('resize', handleResize)
  }
})
const handleUpload = async ({ file }: any) => {
  loading.value = true
  try {
    if (props.localMode) {
      // 本地模式：只保存到内存，不上传
      const imageId = await imageManager.addImage(file, props.imageId)
      
      message.success('封面已添加')
      
      // 重置图片加载状态，准备重新计算高度
      if (props.dynamicHeight) {
        imageLoaded.value = false
        containerHeight.value = 300
      }
      
      // 通知父组件图片ID
      props.onSuccess?.(imageId)
      
      // 等待新图片加载完成后重新计算高度
      if (props.dynamicHeight) {
        await nextTick()
        setTimeout(() => {
          const img = imageContainerRef.value?.querySelector('img')
          if (img && img.complete) {
            handleImageLoad({ target: img } as unknown as Event)
          }
        }, 100)
      }
    } else {
      // 云端模式：直接上传到服务器
      const res = await uploadRecipeCover(
        props.recipeId || 0,
        props.isCreating || false,
        file
      )

      if ((res.data as any).code == 0 && (res.data as any).data) {
        message.success('封面上传成功')
        console.log((res.data as any).data)
        
        // 重置图片加载状态，准备重新计算高度
        if (props.dynamicHeight) {
          imageLoaded.value = false
          containerHeight.value = 300
        }
        
        props.onSuccess?.((res.data as any).data)
        
        // 等待新图片加载完成后重新计算高度
        if (props.dynamicHeight) {
          await nextTick()
          setTimeout(() => {
            const img = imageContainerRef.value?.querySelector('img')
            if (img && img.complete) {
              handleImageLoad({ target: img } as unknown as Event)
            }
          }, 100)
        }
      } else {
        message.error('封面上传失败' + (res.data as any).message)
      }
    }
  } catch (error: any) {
    message.error('处理图片失败: ' + error.message)
    console.error('处理图片失败:', error)
  }
  loading.value = false
}

const beforeUpload = (file: any) => {
  const isJpgOrPng = file.type === 'image/jpeg' || file.type === 'image/png'
  if (!isJpgOrPng) {
    message.error('只能上传 JPG 或 PNG 格式的图片!')
  }
  const isLt3M = file.size / 1024 / 1024 < 5
  if (!isLt3M) {
    message.error('图片大小必须小于5MB!')
  }
  return isJpgOrPng && isLt3M
}
</script>
<style scoped>

.recipe-image-container {
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.12);
  transition: transform 0.3s ease, height 0.3s ease;
  width: 100%;
  position: relative;
}

.recipe-image-container:hover {
  transform: translateY(-5px);
}

.recipe-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
  transition: transform 0.5s ease;
}

.recipe-image-container:hover .recipe-image {
  transform: scale(1.03);
}

/* 动态高度模式样式 */
.recipe-image-container.dynamic-height {
  height: auto !important;
  min-height: 200px;
  max-height: 600px;
}

.recipe-image.dynamic-image {
  object-fit: contain;
  height: auto;
  max-height: 100%;
}

/* 手机端 - 小屏幕 */
@media (max-width: 767px) {
  .recipe-image-container {
    height: 200px;
    max-height: 200px;
  }
}

/* 平板端 - 中等屏幕 */
@media (min-width: 768px) and (max-width: 1023px) {
  .recipe-image-container {
    height: 300px;
    max-height: 300px;
  }
  
  .picture-upload-button {
    margin-top: 24px;
  }
}

/* 桌面端 - 大屏幕 */
@media (min-width: 1024px) {
  .recipe-image-container {
    height: 500px;
    max-height: 500px;
  }
  
  .picture-upload-button {
    margin-top: 32px;
  }
}

/* 超大屏幕优化 */
@media (min-width: 1440px) {
  .recipe-image-container {
    height: 500px;
    max-height: 500px;
  }
}

.picture-upload :deep(.ant-upload) {
  width: 100% !important;
  height: 100% !important;
  min-width: 152px;
  min-height: 152px;
}

.avatar-uploader > .ant-upload {
  width: 128px;
  height: 128px;
}

.ant-upload-select-picture-card i {
  font-size: 32px;
  color: #999;
}

.ant-upload-select-picture-card .ant-upload-text {
  margin-top: 8px;
  color: #666;
}

.picture-upload img {
  max-width: 100%;
}

.picture-upload-button {
  display: flex;
  justify-content: center;
  align-items: center;
  text-align: center;
  margin-top: 16px;
}

.picture-upload-button > div {
  display: flex;
  justify-content: center;
  align-items: center;
}

/* 按钮响应式优化 */
@media (max-width: 767px) {
  .picture-upload-button .ant-btn {
    font-size: 14px;
  }
}

@media (min-width: 768px) {
  .picture-upload-button .ant-btn {
    font-size: 16px;
  }
}
</style>
