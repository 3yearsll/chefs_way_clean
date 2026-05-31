<template>
  <div class="flow-optimization-container">
    <!-- 顶部导航栏 -->
    <div class="page-header">
      <a-button type="text" @click="handleBack">
        <span><ArrowLeftOutlined /></span>
        返回修改菜单
      </a-button>
      <h2>烹饪流程优化</h2>
    </div>

    <!-- Loading 状态 -->
    <div v-if="isOptimizingFlow" class="loading-container">
      <a-spin size="large" tip="正在优化流程，请稍候..." />
    </div>

    <!-- 错误状态 -->
    <a-alert
      v-else-if="flowError"
      type="error"
      :message="flowError"
      closable
      show-icon
      @close="flowError = null"
      style="margin-bottom: 24px"
    />

    <!-- 主要内容 -->
    <div v-else-if="optimizedFlow" class="content-wrapper">
      <!-- 统计卡片 -->
      <a-row :gutter="16" class="stats-row">
        <a-col :span="6">
          <a-card class="stat-card">
            <a-statistic
              title="菜品数量"
              :value="menuItemCount"
              suffix="道"
            >
              <template #prefix>
                <AppstoreOutlined />
              </template>
            </a-statistic>
          </a-card>
        </a-col>
        <a-col :span="6">
          <a-card class="stat-card original">
            <a-statistic
              title="原始耗时"
              :value="optimizedFlow.originalTotalMinutes"
              suffix="分钟"
            >
              <template #prefix>
                <ClockCircleOutlined />
              </template>
            </a-statistic>
          </a-card>
        </a-col>
        <a-col :span="6">
          <a-card class="stat-card optimized">
            <a-statistic
              title="优化后耗时"
              :value="optimizedFlow.optimizedTotalMinutes"
              suffix="分钟"
              :value-style="{ color: '#3f8600' }"
            >
              <template #prefix>
                <ThunderboltOutlined />
              </template>
            </a-statistic>
          </a-card>
        </a-col>
        <a-col :span="6">
          <a-card class="stat-card saved">
            <a-statistic
              title="节省时间"
              :value="optimizedFlow.savedMinutes"
              suffix="分钟"
              :value-style="{ color: '#cf1322' }"
            >
              <template #prefix>
                <RiseOutlined />
              </template>
            </a-statistic>
          </a-card>
        </a-col>
      </a-row>

      <!-- AI 建议卡片 -->
      <a-card v-if="optimizedFlow.suggestion" class="suggestion-card" title="💡 优化建议">
        <p>{{ optimizedFlow.suggestion }}</p>
      </a-card>

      <!-- 流程图展示 -->
      <a-card class="flow-card" title="优化后的烹饪流程">
        <template #extra>
          <a-space>
            <a-tag color="blue">共 {{ optimizedFlow.optimizedSteps.length }} 个步骤</a-tag>
            <a-button size="small" @click="handleExportFlow" :loading="isExporting">
              <span><DownloadOutlined /> {{ isExporting ? '导出中...' : '导出流程' }}</span>
             
            </a-button>
          </a-space>
        </template>

        <!-- Phase 1: 使用甘特图展示流程优化 -->
        <GanttChart
          ref="ganttChartRef"
          v-if="optimizedFlow.optimizedSteps && optimizedFlow.optimizedSteps.length > 0"
          :steps="optimizedFlow.optimizedSteps"
          @task-click="handleTaskClick"
        />
        
        <!-- 降级展示：步骤列表 -->
        <a-collapse v-else accordion class="steps-collapse">
          <a-collapse-panel
            v-for="(step, index) in optimizedFlow.optimizedSteps"
            :key="step.stepId"
            :header="`步骤 ${index + 1}: 【${step.recipeName}】${step.title}`"
          >
            <template #extra>
              <a-space>
                <a-tag v-if="step.estMinutes" color="orange">
                  <ClockCircleOutlined />
                  {{ step.estMinutes }} 分钟
                </a-tag>
                <a-tag v-if="step.canParallel" color="green">
                  <ThunderboltOutlined />
                  可并行
                </a-tag>
              </a-space>
            </template>
            <p v-if="step.note" class="step-note">{{ step.note }}</p>
            <p v-if="step.explanation" class="step-explanation">
              <BulbOutlined /> {{ step.explanation }}
            </p>
          </a-collapse-panel>
        </a-collapse>
      </a-card>
    </div>

    <!-- 空状态 -->
    <a-empty v-else description="暂无优化结果" />

    <!-- 底部操作栏 -->
    <div class="footer-actions">
      <a-space>
        <a-button @click="handleBack">
          <span><ArrowLeftOutlined />
          返回修改菜单
          </span></a-button>
        <a-button 
          v-if="optimizedFlow" 
          @click="handleSaveFlow"
          :loading="isSaving"
        >
          <span><SaveOutlined />
          保存流程
          </span>
        </a-button>
        <a-button 
          v-if="optimizedFlow" 
          danger
          @click="handleClearFlow"
        >
          <span><DeleteOutlined />
          清除流程
          </span>
          
        </a-button>
        <a-button 
          v-if="optimizedFlow" 
          @click="handleReOptimize" 
          :loading="isOptimizingFlow"
        >
          <span><ThunderboltOutlined />
          重新优化
          </span>
          
        </a-button>
        <a-button type="primary" @click="handleContinue" :disabled="!hasOptimizedFlow" :loading="isAddingToShoppingList">
         
          <span>
             {{ isAddingToShoppingList ? '添加中...' : '继续生成购物清单' }}
            <ArrowRightOutlined /></span>
        </a-button>
      </a-space>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { toPng } from 'html-to-image'
import {
  ArrowLeftOutlined,
  ArrowRightOutlined,
  ClockCircleOutlined,
  ThunderboltOutlined,
  AppstoreOutlined,
  RiseOutlined,
  DownloadOutlined,
  BulbOutlined,
  SaveOutlined,
  DeleteOutlined
} from '@ant-design/icons-vue'
import { useMenuPlannerStore } from '@/stores/menuPlannerStore'
import { storeToRefs } from 'pinia'
import GanttChart from '@/components/gantt/GanttChart.vue'

const router = useRouter()

// 导出功能相关
const ganttChartRef = ref<InstanceType<typeof GanttChart> | null>(null)
const isExporting = ref(false)
const isSaving = ref(false)
const isAddingToShoppingList = ref(false)
const menuPlannerStore = useMenuPlannerStore()

// 从 store 中获取状态
const { 
  optimizedFlow, 
  isOptimizingFlow, 
  flowError,
  menuPlan,
  hasOptimizedFlow
} = storeToRefs(menuPlannerStore)

// 计算菜品数量
const menuItemCount = computed(() => {
  return menuPlan.value?.items.length || 0
})

// 转换后端优化数据为 RecipeStepFlow 组件需要的格式
// ✅ 修复：RecipeStepFlow 期望直接接收步骤数组，而不是菜谱对象数组
const flowChartData = computed(() => {
  if (!optimizedFlow.value || !optimizedFlow.value.optimizedSteps) {
    return []
  }

  // 按 optimizedOrder 排序（按优化后的执行顺序）
  const sortedSteps = [...optimizedFlow.value.optimizedSteps].sort(
    (a, b) => (a.optimizedOrder || 0) - (b.optimizedOrder || 0)
  )

  console.log('📊 优化步骤总数:', sortedSteps.length)

  // 转换为 RecipeStepFlow 期望的步骤格式
  // 注意：直接返回步骤数组，不要包装成 [{recipeId, steps}] 格式
  const steps = sortedSteps.map((step, index) => ({
    id: index + 1,                                      // ✅ 自动生成连续ID（从1开始）
    orderIndex: index,                                   // ✅ 连续的顺序索引（从0开始）
    title: `【${step.recipeName}】${step.title}`,         // 标题包含菜谱名称
    note: step.note || '',                               // 步骤说明
    estMinutes: step.estMinutes || 0,                    // 预计时长
    parallelizable: step.canParallel ? 1 : 0,            // 是否可并行
    positionX: null,                                     // 位置由自动布局决定
    positionY: null,
    
    // 保留优化信息用于高级显示（以 _ 开头的自定义字段）
    _recipeName: step.recipeName,
    _recipeId: step.recipeId,
    _parallelGroup: step.parallelGroup,
    _startMinute: step.startMinute,
    _endMinute: step.endMinute,
    _optimizedOrder: step.optimizedOrder,
    _explanation: step.explanation
  }))

  console.log('✅ 生成步骤数组 - 总数:', steps.length)
  console.log('📋 前3个步骤预览:', steps.slice(0, 3).map(s => ({
    order: s.orderIndex,
    title: s.title,
    time: `${s._startMinute}-${s._endMinute}分钟`
  })))

  // ✅ 直接返回步骤数组（RecipeStepFlow 会当成步骤列表处理）
  return steps
})

// 根据步骤类型返回颜色
const getStepColor = (step: any) => {
  if (step.canParallel) return 'green'
  if (step.parallelGroup !== null && step.parallelGroup !== undefined) return 'purple'
  return 'blue'
}

// 为不同菜谱分配颜色
const recipeColors = ['blue', 'green', 'orange', 'purple', 'cyan', 'magenta']
const recipeColorMap = new Map<string, string>()

const getRecipeColor = (recipeId: string) => {
  if (!recipeColorMap.has(recipeId)) {
    const colorIndex = recipeColorMap.size % recipeColors.length
    recipeColorMap.set(recipeId, recipeColors[colorIndex])
  }
  return recipeColorMap.get(recipeId)
}


// 返回菜单页（跳转到菜单编辑页，而不是场景选择页）
const handleBack = () => {
  router.push('/menu-planner/menu')
}

// 导出流程为图片
const handleExportFlow = async () => {
  if (!ganttChartRef.value) {
    message.warning('甘特图未加载完成')
    return
  }

  isExporting.value = true
  
  try {
    // 获取 GanttChart 组件的根 DOM 元素
    const element = ganttChartRef.value.$el as HTMLElement
    if (!element) {
      throw new Error('无法获取甘特图元素')
    }

    // 找到滚动容器和内容容器
    const scrollWrapper = element.querySelector('.tasks-scroll-wrapper') as HTMLElement
    const tasksContainer = element.querySelector('.tasks-container') as HTMLElement
    
    if (!scrollWrapper || !tasksContainer) {
      throw new Error('无法获取甘特图内部元素')
    }

    // 保存原始样式
    const originalScrollWrapperStyle = {
      overflow: scrollWrapper.style.overflow,
      width: scrollWrapper.style.width
    }
    const originalElementStyle = {
      width: element.style.width,
      maxWidth: element.style.maxWidth
    }

    // 临时展开滚动区域以显示完整内容
    const fullWidth = tasksContainer.scrollWidth + 150 // 加上左侧标签列宽度
    scrollWrapper.style.overflow = 'visible'
    scrollWrapper.style.width = `${tasksContainer.scrollWidth}px`
    element.style.width = `${fullWidth}px`
    element.style.maxWidth = 'none'

    // 等待重绘
    await new Promise(resolve => setTimeout(resolve, 100))

    // 转换为 PNG
    const dataUrl = await toPng(element, {
      backgroundColor: '#ffffff',
      pixelRatio: 2, // 2x 分辨率，更清晰
      cacheBust: true,
      width: fullWidth,
      style: {
        overflow: 'visible'
      }
    })

    // 恢复原始样式
    scrollWrapper.style.overflow = originalScrollWrapperStyle.overflow
    scrollWrapper.style.width = originalScrollWrapperStyle.width
    element.style.width = originalElementStyle.width
    element.style.maxWidth = originalElementStyle.maxWidth

    // 创建下载链接
    const link = document.createElement('a')
    const timestamp = new Date().toISOString().slice(0, 10) // YYYY-MM-DD
    link.download = `烹饪流程-${timestamp}.png`
    link.href = dataUrl
    link.click()

    message.success('导出成功！')
  } catch (error: any) {
    console.error('导出失败:', error)
    message.error('导出失败，请重试')
  } finally {
    isExporting.value = false
  }
}

// Phase 1 新增：处理任务点击事件
const handleTaskClick = (task: any) => {
  console.log('任务点击:', task)
  // Phase 2 可以添加更多交互，如显示详情弹窗、高亮依赖链等
  message.info(`点击了任务：${task.title}（${task.recipeName}）`)
}

// 保存流程到本地存储（持久化由 pinia-plugin-persistedstate 处理）
const handleSaveFlow = async () => {
  if (!optimizedFlow.value) {
    message.warning('没有可保存的流程')
    return
  }

  isSaving.value = true
  try {
    // 持久化已由 pinia-plugin-persistedstate 自动处理
    // 这里只需要确认保存成功
    message.success('流程已保存！下次进入将自动加载')
  } catch (error: any) {
    console.error('保存失败:', error)
    message.error('保存失败，请重试')
  } finally {
    isSaving.value = false
  }
}

// 清除当前流程
const handleClearFlow = () => {
  // 清除优化流程
  menuPlannerStore.clearOptimizedFlow()
  // 清除菜单
  menuPlannerStore.clearMenu()
  // 清除场景配置
  menuPlannerStore.clearAll()
  
  message.success('流程已清除')
  // 跳转到场景选择页面
  router.push('/menu-planner')
}

// 重新优化流程（保留菜单，只重新优化）
const handleReOptimize = async () => {
  try {
    // 清除旧的优化结果
    menuPlannerStore.clearOptimizedFlow()
    
    // 重新调用优化接口
    const success = await menuPlannerStore.optimizeFlow()
    if (success) {
      message.success('流程重新优化完成！')
    }
  } catch (error: any) {
    message.error(error.message || '重新优化失败')
  }
}

// 继续生成购物清单
const handleContinue = async () => {
  if (!menuPlan.value || menuPlan.value.items.length === 0) {
    message.warning('菜单为空，无法生成购物清单')
    return
  }

  isAddingToShoppingList.value = true

  try {
    // 获取所有有本地菜谱ID的菜单项
    // 注意：matchedLocalRecipeId 是字符串类型的雪花ID，不能用 Number() 转换（会丢失精度）
    const recipeIds = menuPlan.value.items
      .filter(item => item.matchedLocalRecipeId)
      .map(item => item.matchedLocalRecipeId as string)

    if (recipeIds.length === 0) {
      message.warning('菜单中没有可添加的本地菜谱')
      return
    }

    // 批量添加每个菜谱的原材料到购物清单
    const { batchAddFromRecipe } = await import('@/api/shoppingListController')
    
    let successCount = 0
    let failCount = 0

    for (const recipeId of recipeIds) {
      try {
        // 使用 BigInt 或直接传字符串让后端解析
        // @ts-ignore - 后端会正确解析字符串形式的ID
        const response = await batchAddFromRecipe({
          recipeId: recipeId as any,
          servingsMultiplier: 1 // 默认1份，可以根据人数调整
        })
        if (response.data) {
          successCount++
        }
      } catch (e) {
        console.error(`添加菜谱 ${recipeId} 到购物清单失败:`, e)
        failCount++
      }
    }

    if (successCount > 0) {
      message.success(`已将 ${successCount} 道菜的原材料添加到购物清单！`)
      // 跳转到购物清单页面
      router.push('/shopping-list')
    } else {
      message.error('添加购物清单失败，请重试')
    }
  } catch (error: any) {
    console.error('生成购物清单失败:', error)
    message.error(error.message || '生成购物清单失败，请重试')
  } finally {
    isAddingToShoppingList.value = false
  }
}

// 页面加载时自动优化流程
onMounted(async () => {
  // 如果没有菜单数据，返回菜单页
  if (!menuPlan.value || menuPlan.value.items.length === 0) {
    message.warning('请先生成菜单')
    router.push('/menu-planner')
    return
  }

  // 如果已经有优化结果，不再重复优化
  if (optimizedFlow.value) {
    return
  }

  // 自动调用优化接口
  const success = await menuPlannerStore.optimizeFlow()
  if (success) {
    message.success('流程优化完成！')
  }
})
</script>

<style scoped lang="less">
.flow-optimization-container {
  padding: 24px;
  max-width: 1400px;
  margin: 0 auto;
  min-height: calc(100vh - 64px);
  display: flex;
  flex-direction: column;
}

.page-header {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 24px;

  h2 {
    margin: 0;
    font-size: 24px;
    font-weight: 600;
  }
}

.loading-container {
  flex: 1;
  display: flex;
  justify-content: center;
  align-items: center;
}

.content-wrapper {
  flex: 1;
}

.stats-row {
  margin-bottom: 24px;

  .stat-card {
    text-align: center;

    &.original {
      background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
      color: white;

      :deep(.ant-statistic-title),
      :deep(.ant-statistic-content) {
        color: white;
      }
    }

    &.optimized {
      background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
      color: white;

      :deep(.ant-statistic-title),
      :deep(.ant-statistic-content) {
        color: white;
      }
    }

    &.saved {
      background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%);
      color: white;

      :deep(.ant-statistic-title),
      :deep(.ant-statistic-content) {
        color: white;
      }
    }
  }
}

.suggestion-card {
  margin-bottom: 24px;
  border-left: 4px solid #1890ff;

  p {
    margin: 0;
    font-size: 14px;
    line-height: 1.6;
    color: rgba(0, 0, 0, 0.65);
  }
}

.flow-card {
  margin-bottom: 24px;
  
  // RecipeStepFlow 组件容器样式
  :deep(.recipe-step-flow) {
    border-radius: 8px;
    overflow: hidden;
  }
}

// 折叠面板样式（降级展示）
.steps-collapse {
  margin-top: 16px;

  .step-note {
    margin: 8px 0;
    padding: 8px 12px;
    background: #f5f5f5;
    border-radius: 4px;
    font-size: 14px;
    color: rgba(0, 0, 0, 0.65);
  }

  .step-explanation {
    margin: 8px 0 0;
    padding: 8px 12px;
    background: #e6f7ff;
    border-left: 3px solid #1890ff;
    border-radius: 4px;
    font-size: 13px;
    color: rgba(0, 0, 0, 0.65);
  }
}

.footer-actions {
  position: sticky;
  bottom: 0;
  padding: 16px 0;
  background: white;
  border-top: 1px solid #f0f0f0;
  display: flex;
  justify-content: center;
}
</style>
