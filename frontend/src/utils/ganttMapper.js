/**
 * 甘特图数据映射工具
 * Phase 1 MVP
 */

import { 
  LANE_INDEX_MAP, 
  TIME_CONFIG, 
  LAYOUT_CONFIG, 
  OPERATION_COLORS,
  OPERATION_LABELS,
  RESOURCE_LABELS
} from './ganttConstants'

/**
 * 将后端步骤数据转换为甘特图任务对象
 * @param {Array} steps - 优化后的步骤列表
 * @returns {Array} 甘特图任务对象列表
 */
export function mapStepsToGanttTasks(steps) {
  if (!Array.isArray(steps) || steps.length === 0) {
    console.warn('mapStepsToGanttTasks: 步骤数据为空')
    return []
  }
  
  console.log('======== 🔍 甘特图数据转换开始 ========')
  console.log('📊 原始步骤数据:', steps)
  
  const tasks = steps.map((step, index) => {
    // 构建资源键
    const laneKey = `${step.resourceType}-${step.resourceId}`
    const laneIndex = LANE_INDEX_MAP[laneKey]
    
    if (laneIndex === undefined) {
      console.warn(`❌ 未知的资源类型: ${laneKey}`, step)
    }
    
    // 计算位置（增加左侧边距，与时间轴对齐）
    const leftPadding = 30
    const x = LAYOUT_CONFIG.BASE_X + leftPadding + (step.startMinute || 0) * TIME_CONFIG.SCALE
    const y = LAYOUT_CONFIG.BASE_Y + (laneIndex || 0) * LAYOUT_CONFIG.LANE_HEIGHT + LAYOUT_CONFIG.LANE_PADDING
    const width = Math.max(((step.endMinute || 0) - (step.startMinute || 0)) * TIME_CONFIG.SCALE, 50)  // 最小宽度50px
    const height = LAYOUT_CONFIG.TASK_HEIGHT
    
    // 获取颜色
    const color = OPERATION_COLORS[step.operationType] || OPERATION_COLORS.default
    
    // 调试输出每个任务
    console.log(`\n📌 任务 ${index + 1}: ${step.title}`)
    console.log(`   ⏰ 时间: ${step.startMinute}分 → ${step.endMinute}分 (${step.estMinutes}分钟)`)
    console.log(`   🔧 资源: ${step.resourceType}-${step.resourceId} (泳道索引: ${laneIndex})`)
    console.log(`   🎨 操作类型: ${step.operationType}`)
    console.log(`   📐 位置: x=${x}, y=${y}, width=${width}px`)
    console.log(`   🔗 依赖: ${step.dependencies?.length || 0} 个`, step.dependencies)
    
    return {
      // 基本信息
      id: step.stepId,
      title: step.title || '未命名任务',
      recipeId: step.recipeId,
      recipeName: step.recipeName,
      note: step.note,
      
      // 时间信息
      startMinute: step.startMinute || 0,
      endMinute: step.endMinute || 0,
      duration: step.estMinutes || 0,
      
      // 资源信息
      operationType: step.operationType || 'prep',
      resourceType: step.resourceType || 'free',
      resourceId: step.resourceId || 0,
      laneIndex: laneIndex || 0,
      
      // 布局信息
      x: x,
      y: y,
      width: width,
      height: height,
      
      // 样式信息
      color: color,
      
      // 依赖信息
      dependencies: step.dependencies || [],
      dependencyType: step.dependencyType,
      canParallel: step.canParallel,
      
      // 原始数据
      originalStep: step
    }
  })
  
  // 分析任务重叠情况
  console.log('\n======== 📊 任务重叠分析 ========')
  const resourceGroups = {}
  tasks.forEach(task => {
    const key = `${task.resourceType}-${task.resourceId}`
    if (!resourceGroups[key]) {
      resourceGroups[key] = []
    }
    resourceGroups[key].push({
      title: task.title,
      start: task.startMinute,
      end: task.endMinute
    })
  })
  
  Object.entries(resourceGroups).forEach(([resource, taskList]) => {
    console.log(`\n🏊 泳道: ${resource}`)
    taskList.sort((a, b) => a.start - b.start)
    taskList.forEach((task, i) => {
      console.log(`   ${i + 1}. ${task.title}: ${task.start}-${task.end}分`)
      
      // 检查与下一个任务的重叠
      if (i < taskList.length - 1) {
        const nextTask = taskList[i + 1]
        if (task.end > nextTask.start) {
          console.warn(`   ⚠️ 时间重叠！${task.title}(${task.start}-${task.end}) 与 ${nextTask.title}(${nextTask.start}-${nextTask.end})`)
        }
      }
    })
  })
  
  console.log('\n======== ✅ 甘特图数据转换完成 ========\n')
  
  return tasks
}

/**
 * 计算甘特图的总宽度
 * @param {Array} steps - 步骤列表
 * @returns {Number} 总宽度（像素）
 */
export function calculateGanttWidth(steps) {
  if (!steps || steps.length === 0) {
    return LAYOUT_CONFIG.BASE_X + 1000
  }
  
  const maxEndMinute = Math.max(...steps.map(s => s.endMinute || 0))
  return LAYOUT_CONFIG.BASE_X + maxEndMinute * TIME_CONFIG.SCALE + 100  // 额外留100px边距
}

/**
 * 计算甘特图的总高度
 * @returns {Number} 总高度（像素）
 */
export function calculateGanttHeight() {
  const laneCount = Object.keys(LANE_INDEX_MAP).length
  return LAYOUT_CONFIG.BASE_Y + laneCount * LAYOUT_CONFIG.LANE_HEIGHT + 50
}

/**
 * 生成时间刻度
 * @param {Number} maxMinutes - 最大分钟数
 * @param {Number} interval - 刻度间隔
 * @returns {Array} 时间刻度数组 [{minute: 0, label: '0分钟', x: 120}, ...]
 */
export function generateTimeScale(maxMinutes, interval = TIME_CONFIG.TICK_INTERVAL) {
  const scales = []
  // 增加左侧留白，确保 0 分显示完整
  const leftPadding = 30
  for (let minute = 0; minute <= maxMinutes; minute += interval) {
    scales.push({
      minute: minute,
      label: `${minute}分`,
      x: LAYOUT_CONFIG.BASE_X + leftPadding + minute * TIME_CONFIG.SCALE
    })
  }
  return scales
}

/**
 * 获取操作类型的显示标签
 * @param {String} operationType - 操作类型代码
 * @returns {String} 中文标签
 */
export function getOperationLabel(operationType) {
  return OPERATION_LABELS[operationType] || OPERATION_LABELS.default
}

/**
 * 获取资源类型的显示标签
 * @param {String} resourceType - 资源类型代码
 * @param {Number} resourceId - 资源编号
 * @returns {String} 中文标签
 */
export function getResourceLabel(resourceType, resourceId) {
  const typeLabel = RESOURCE_LABELS[resourceType] || RESOURCE_LABELS.default
  if (resourceType === 'stove' && resourceId) {
    return `${typeLabel} #${resourceId}`
  }
  return typeLabel
}

/**
 * 格式化时间显示
 * @param {Number} minutes - 分钟数
 * @returns {String} 格式化的时间字符串
 */
export function formatMinutes(minutes) {
  if (minutes < 60) {
    return `${minutes}分钟`
  }
  const hours = Math.floor(minutes / 60)
  const mins = minutes % 60
  return mins > 0 ? `${hours}小时${mins}分钟` : `${hours}小时`
}

/**
 * 调试输出：打印步骤数据统计
 * @param {Array} steps - 步骤列表
 */
export function debugStepsStatistics(steps) {
  if (!steps || steps.length === 0) {
    console.warn('无步骤数据')
    return
  }
  
  console.group('📊 甘特图数据统计')
  console.log('总步骤数:', steps.length)
  console.log('总耗时:', Math.max(...steps.map(s => s.endMinute || 0)), '分钟')
  
  // 按资源类型统计
  const resourceStats = steps.reduce((acc, step) => {
    const key = `${step.resourceType}-${step.resourceId}`
    acc[key] = (acc[key] || 0) + 1
    return acc
  }, {})
  console.log('资源占用统计:', resourceStats)
  
  // 按操作类型统计
  const operationStats = steps.reduce((acc, step) => {
    acc[step.operationType] = (acc[step.operationType] || 0) + 1
    return acc
  }, {})
  console.log('操作类型统计:', operationStats)
  
  console.groupEnd()
}
