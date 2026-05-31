/**
 * 简化版拖拽交换管理器
 * 专注于检测节点重合和显示交换提示
 */

import { ref, computed } from 'vue'
import type { Node } from '@vue-flow/core'

// 拖拽状态接口
interface DragState {
  isDragging: boolean
  draggedNode: Node | null
  targetNode: Node | null
  canSwap: boolean
}

// 碰撞检测配置
const COLLISION_CONFIG = {
  overlapThreshold: 0.6,    // 60%重叠才触发交换提示
  debounceDelay: 50,        // 检测防抖延迟
} as const

/**
 * 简化版拖拽交换管理器
 */
export function useDragSwapManager() {
  // 响应式状态
  const dragState = ref<DragState>({
    isDragging: false,
    draggedNode: null,
    targetNode: null,
    canSwap: false,
  })

  const lastCollisionCheck = ref(0)

  // 计算属性
  const isDragging = computed(() => dragState.value.isDragging)
  const canShowSwapHint = computed(() => 
    dragState.value.isDragging && 
    dragState.value.canSwap && 
    dragState.value.targetNode !== null
  )

  const swapHintPosition = computed(() => {
    if (!dragState.value.targetNode) return { x: 0, y: 0 }
    
    const target = dragState.value.targetNode
    const width = (target as any).dimensions?.width || 220
    return {
      x: target.position.x + width / 2,
      y: target.position.y - 40, // 在目标节点上方显示提示
    }
  })

  // 碰撞检测器
  
  /**
   * 计算重叠面积比例
   */
  function calculateOverlapRatio(rect1: DOMRect, rect2: DOMRect): number {
    const overlapLeft = Math.max(rect1.left, rect2.left)
    const overlapRight = Math.min(rect1.right, rect2.right)
    const overlapTop = Math.max(rect1.top, rect2.top)
    const overlapBottom = Math.min(rect1.bottom, rect2.bottom)

    if (overlapLeft >= overlapRight || overlapTop >= overlapBottom) {
      return 0 // 没有重叠
    }

    const overlapArea = (overlapRight - overlapLeft) * (overlapBottom - overlapTop)
    const rect1Area = rect1.width * rect1.height
    
    return rect1Area > 0 ? overlapArea / rect1Area : 0
  }

  /**
   * 获取节点的边界矩形
   */
  function getNodeBounds(node: Node): DOMRect {
    const width = 220 // 固定宽度
    const height = 100 // 固定高度
    
    return new DOMRect(
      node.position.x,
      node.position.y,
      width,
      height
    )
  }

  /**
   * 检测节点重合
   */
  function detectCollision(draggedNode: Node, allNodes: Node[]): Node | null {
    const draggedBounds = getNodeBounds(draggedNode)
    let bestTarget: Node | null = null
    let maxOverlap = 0

    for (const node of allNodes) {
      // 跳过自己和非步骤节点
      if (node.id === draggedNode.id || node.type !== 'recipeStep') {
        continue
      }

      const nodeBounds = getNodeBounds(node)
      const overlapRatio = calculateOverlapRatio(draggedBounds, nodeBounds)

      // 找到重叠度最高且超过阈值的节点
      if (overlapRatio > COLLISION_CONFIG.overlapThreshold && overlapRatio > maxOverlap) {
        maxOverlap = overlapRatio
        bestTarget = node
      }
    }

    return bestTarget
  }

  // 事件处理

  /**
   * 开始拖拽
   */
  function startDrag(node: Node) {
    console.log('🎯 开始拖拽节点:', node.id)
    
    dragState.value = {
      isDragging: true,
      draggedNode: node,
      targetNode: null,
      canSwap: false,
    }
  }

  /**
   * 拖拽过程中的实时检测
   */
  function updateDrag(node: Node, allNodes: Node[]) {
    if (!dragState.value.isDragging || dragState.value.draggedNode?.id !== node.id) {
      return
    }

    // 防抖优化
    const now = Date.now()
    if (now - lastCollisionCheck.value < COLLISION_CONFIG.debounceDelay) {
      return
    }
    lastCollisionCheck.value = now

    // 更新拖拽节点位置
    dragState.value.draggedNode = { ...node }

    // 检测重合
    const targetNode = detectCollision(node, allNodes)
    const previousTarget = dragState.value.targetNode

    // 更新目标节点和交换状态
    dragState.value.targetNode = targetNode
    dragState.value.canSwap = targetNode !== null

    // 目标节点变化时的反馈
    if (targetNode?.id !== previousTarget?.id) {
      if (targetNode) {
        console.log('🎯 检测到重合目标:', targetNode.id)
      } else {
        console.log('🎯 离开重合区域')
      }
    }
  }

  /**
   * 结束拖拽，返回交换信息
   */
  function endDrag(): { sourceNode: Node; targetNode: Node } | null {
    console.log('🎯 结束拖拽')
    
    const { draggedNode, targetNode, canSwap } = dragState.value
    let swapInfo = null

    // 如果可以交换，返回交换信息
    if (canSwap && draggedNode && targetNode) {
      swapInfo = {
        sourceNode: draggedNode,
        targetNode: targetNode,
      }
      console.log('✅ 准备执行交换:', swapInfo)
    }

    // 重置拖拽状态
    resetDragState()
    return swapInfo
  }

  /**
   * 重置拖拽状态
   */
  function resetDragState() {
    dragState.value = {
      isDragging: false,
      draggedNode: null,
      targetNode: null,
      canSwap: false,
    }
  }

  // 返回 API
  return {
    // 状态
    dragState,
    isDragging,
    canShowSwapHint,
    swapHintPosition,

    // 方法
    startDrag,
    updateDrag,
    endDrag,
    resetDragState,
  }
}

// 导出类型定义
export type { DragState }
export { COLLISION_CONFIG }