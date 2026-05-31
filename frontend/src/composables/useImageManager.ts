import { reactive } from 'vue'
import { message } from 'ant-design-vue'

// 图片数据接口
interface ImageData {
  id: string
  file: File
  preview: string
  size: number
  type: string
  uploaded: boolean
  uploadUrl?: string
}

// 图片管理器
export function useImageManager() {
  // 存储所有图片数据
  const images = reactive<Map<string, ImageData>>(new Map())
  
  /**
   * 添加图片到管理器
   */
  const addImage = async (file: File, id?: string): Promise<string> => {
    try {
      // 验证文件
      if (!isValidImageFile(file)) {
        throw new Error('只支持 JPG、JPEG、PNG、GIF 格式的图片')
      }
      
      if (file.size > 5 * 1024 * 1024) {
        throw new Error('图片大小不能超过 5MB')
      }
      
      // 生成唯一ID
      const imageId = id || generateImageId()
      
      // 创建预览URL
      const preview = URL.createObjectURL(file)
      
      // 存储图片数据
      const imageData: ImageData = {
        id: imageId,
        file,
        preview,
        size: file.size,
        type: file.type,
        uploaded: false
      }
      
      images.set(imageId, imageData)
      
      return imageId
    } catch (error: any) {
      message.error(error.message || '添加图片失败')
      throw error
    }
  }
  
  /**
   * 移除图片
   */
  const removeImage = (imageId: string) => {
    const imageData = images.get(imageId)
    if (imageData) {
      URL.revokeObjectURL(imageData.preview)
      images.delete(imageId)
    }
  }
  
  /**
   * 获取图片预览URL
   */
  const getPreviewUrl = (imageId: string): string | null => {
    const imageData = images.get(imageId)
    return imageData ? imageData.preview : null
  }
  
  /**
   * 获取图片文件
   */
  const getImageFile = (imageId: string): File | null => {
    const imageData = images.get(imageId)
    return imageData ? imageData.file : null
  }
  
  /**
   * 标记图片为已上传
   */
  const markAsUploaded = (imageId: string, uploadUrl: string) => {
    const imageData = images.get(imageId)
    if (imageData) {
      imageData.uploaded = true
      imageData.uploadUrl = uploadUrl
    }
  }
  
  /**
   * 获取所有未上传的图片
   */
  const getUnuploadedImages = (): ImageData[] => {
    return Array.from(images.values()).filter(img => !img.uploaded)
  }
  
  /**
   * 清理所有图片
   */
  const clearAll = () => {
    images.forEach(imageData => {
      URL.revokeObjectURL(imageData.preview)
    })
    images.clear()
  }
  
  /**
   * 验证图片文件
   */
  const isValidImageFile = (file: File): boolean => {
    const validTypes = ['image/jpeg', 'image/jpg', 'image/png', 'image/gif']
    return validTypes.includes(file.type)
  }
  
  /**
   * 生成图片ID
   */
  const generateImageId = (): string => {
    return `img_${Date.now()}_${Math.random().toString(36).substr(2, 9)}`
  }
  
  return {
    images,
    addImage,
    removeImage,
    getPreviewUrl,
    getImageFile,
    markAsUploaded,
    getUnuploadedImages,
    clearAll
  }
}

// 全局图片管理器实例
let globalImageManager: ReturnType<typeof useImageManager> | null = null

export function getGlobalImageManager() {
  if (!globalImageManager) {
    globalImageManager = useImageManager()
  }
  return globalImageManager
}