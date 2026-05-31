import { ref, reactive } from 'vue'
import { message } from 'ant-design-vue'

// 提交阶段定义
interface SubmitStage {
  name: string
  description: string
  weight: number
  status: 'pending' | 'running' | 'success' | 'error'
  error?: string
}

// 渐进式提交管理器
export function useProgressiveSubmit() {
  // 提交状态
  const isSubmitting = ref(false)
  const currentProgress = ref(0)
  const currentStage = ref<string>('')
  
  // 提交阶段配置
  const stages = reactive<SubmitStage[]>([
    {
      name: 'upload-cover',
      description: '上传封面图片',
      weight: 30,
      status: 'pending'
    },
    {
      name: 'create-recipe',
      description: '创建菜谱基础信息',
      weight: 20,
      status: 'pending'
    },
    {
      name: 'add-ingredients',
      description: '保存食材信息',
      weight: 20,
      status: 'pending'
    },
    {
      name: 'upload-step-images',
      description: '上传步骤图片',
      weight: 20,
      status: 'pending'
    },
    {
      name: 'save-steps',
      description: '保存制作步骤',
      weight: 10,
      status: 'pending'
    }
  ])
  
  /**
   * 开始提交流程
   */
  const startSubmit = () => {
    isSubmitting.value = true
    currentProgress.value = 0
    currentStage.value = ''
    
    // 重置所有阶段状态
    stages.forEach(stage => {
      stage.status = 'pending'
      stage.error = undefined
    })
  }
  
  /**
   * 开始执行某个阶段
   */
  const startStage = (stageName: string) => {
    const stage = stages.find(s => s.name === stageName)
    if (stage) {
      stage.status = 'running'
      currentStage.value = stage.description
    }
  }
  
  /**
   * 完成某个阶段
   */
  const completeStage = (stageName: string) => {
    const stage = stages.find(s => s.name === stageName)
    if (stage) {
      stage.status = 'success'
      
      // 计算总进度
      const completedWeight = stages
        .filter(s => s.status === 'success')
        .reduce((total, s) => total + s.weight, 0)
      
      currentProgress.value = completedWeight
    }
  }
  
  /**
   * 阶段执行失败
   */
  const failStage = (stageName: string, error: string) => {
    const stage = stages.find(s => s.name === stageName)
    if (stage) {
      stage.status = 'error'
      stage.error = error
    }
  }
  
  /**
   * 完成整个提交流程
   */
  const completeSubmit = () => {
    isSubmitting.value = false
    currentProgress.value = 100
    currentStage.value = '创建完成'
  }
  
  /**
   * 提交失败
   */
  const failSubmit = (error: string) => {
    isSubmitting.value = false
    currentStage.value = '创建失败'
    message.error(error)
  }
  
  /**
   * 重置提交状态
   */
  const resetSubmit = () => {
    isSubmitting.value = false
    currentProgress.value = 0
    currentStage.value = ''
    stages.forEach(stage => {
      stage.status = 'pending'
      stage.error = undefined
    })
  }
  
  /**
   * 获取当前阶段信息
   */
  const getCurrentStageInfo = () => {
    const runningStage = stages.find(s => s.status === 'running')
    return runningStage || null
  }
  
  /**
   * 获取失败的阶段
   */
  const getFailedStages = () => {
    return stages.filter(s => s.status === 'error')
  }
  
  return {
    isSubmitting,
    currentProgress,
    currentStage,
    stages,
    startSubmit,
    startStage,
    completeStage,
    failStage,
    completeSubmit,
    failSubmit,
    resetSubmit,
    getCurrentStageInfo,
    getFailedStages
  }
}