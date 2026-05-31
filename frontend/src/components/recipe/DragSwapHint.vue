<template>
  <Teleport to="body">
    <Transition
      name="swap-hint"
      enter-active-class="swap-hint-enter-active"
      leave-active-class="swap-hint-leave-active"
      enter-from-class="swap-hint-enter-from"
      leave-to-class="swap-hint-leave-to"
    >
      <div
        v-if="visible"
        class="drag-swap-hint"
        :style="hintStyle"
      >
        <div class="hint-content">
          <div class="hint-icon">
            <SwapOutlined />
          </div>
          <div class="hint-text">
            {{ hintText }}
          </div>
          <div class="hint-arrow">
            <DownOutlined />
          </div>
        </div>
        
        <!-- 目标节点高亮指示器 -->
        <div
          v-if="targetHighlight"
          class="target-highlight"
          :style="targetHighlightStyle"
        />
      </div>
    </Transition>
  </Teleport>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { SwapOutlined, DownOutlined } from '@ant-design/icons-vue'
import type { Node } from '@vue-flow/core'

// Props 接口定义
interface Props {
  visible: boolean
  sourceNode: Node | null
  targetNode: Node | null
  position: { x: number; y: number }
  containerElement?: HTMLElement | null
  showTargetHighlight?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  visible: false,
  sourceNode: null,
  targetNode: null,
  position: () => ({ x: 0, y: 0 }),
  containerElement: null,
  showTargetHighlight: true,
})

// 响应式数据
const hintElement = ref<HTMLElement>()

// 计算属性
const hintText = computed(() => {
  return '松开换节点顺序'
})

const hintStyle = computed(() => {
  const baseStyle = {
    left: `${props.position.x}px`,
    top: `${props.position.y}px`,
    transform: 'translate(-50%, -100%)', // 居中并在指定位置上方显示
  }

  // 如果有容器元素，计算相对位置
  if (props.containerElement) {
    const containerRect = props.containerElement.getBoundingClientRect()
    return {
      ...baseStyle,
      left: `${props.position.x - containerRect.left}px`,
      top: `${props.position.y - containerRect.top}px`,
    }
  }

  return baseStyle
})

const targetHighlight = computed(() => {
  return props.showTargetHighlight && props.targetNode && props.visible
})

const targetHighlightStyle = computed(() => {
  if (!props.targetNode) return {}

  const target = props.targetNode
  const width = target.dimensions?.width || 220
  const height = target.dimensions?.height || 100

  let left = target.position.x
  let top = target.position.y

  // 如果有容器元素，计算相对位置
  if (props.containerElement) {
    const containerRect = props.containerElement.getBoundingClientRect()
    left = target.position.x - containerRect.left
    top = target.position.y - containerRect.top
  }

  return {
    left: `${left - 4}px`, // 外边距4px
    top: `${top - 4}px`,
    width: `${width + 8}px`,
    height: `${height + 8}px`,
  }
})

// 监听位置变化，确保提示始终在视口内
watch(() => props.position, (newPosition) => {
  if (!props.visible || !hintElement.value) return

  // 检查是否超出视口边界
  const rect = hintElement.value.getBoundingClientRect()
  const viewportWidth = window.innerWidth
  const viewportHeight = window.innerHeight

  // 如果超出边界，可以在这里添加位置调整逻辑
  if (rect.right > viewportWidth || rect.left < 0 || rect.top < 0 || rect.bottom > viewportHeight) {
    console.log('⚠️ 提示框可能超出视口边界')
  }
}, { immediate: true })
</script>

<style scoped>
/* 拖拽交换提示样式 */
.drag-swap-hint {
  position: fixed;
  z-index: 9999;
  pointer-events: none;
  user-select: none;
}

.hint-content {
  background: linear-gradient(135deg, #ff7a00 0%, #ff9500 100%);
  color: white;
  padding: 8px 16px;
  border-radius: 20px;
  box-shadow: 
    0 4px 12px rgba(255, 122, 0, 0.3),
    0 2px 6px rgba(0, 0, 0, 0.1);
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  font-weight: 600;
  white-space: nowrap;
  backdrop-filter: blur(8px);
  border: 2px solid rgba(255, 255, 255, 0.2);
}

.hint-icon {
  display: flex;
  align-items: center;
  font-size: 16px;
  animation: swap-pulse 1.5s ease-in-out infinite;
}

.hint-text {
  line-height: 1.2;
  max-width: 300px;
  overflow: hidden;
  text-overflow: ellipsis;
}

.hint-arrow {
  display: flex;
  align-items: center;
  font-size: 12px;
  opacity: 0.8;
  animation: bounce-down 1s ease-in-out infinite;
}

/* 目标节点高亮指示器 */
.target-highlight {
  position: fixed;
  border: 3px solid #ff7a00;
  border-radius: 12px;
  background: rgba(255, 122, 0, 0.1);
  pointer-events: none;
  animation: highlight-pulse 1s ease-in-out infinite;
  box-shadow: 
    0 0 0 2px rgba(255, 122, 0, 0.3),
    inset 0 0 20px rgba(255, 122, 0, 0.1);
}

/* 动画定义 */
@keyframes swap-pulse {
  0%, 100% {
    transform: scale(1);
  }
  50% {
    transform: scale(1.1);
  }
}

@keyframes bounce-down {
  0%, 100% {
    transform: translateY(0);
  }
  50% {
    transform: translateY(2px);
  }
}

@keyframes highlight-pulse {
  0%, 100% {
    opacity: 1;
    transform: scale(1);
  }
  50% {
    opacity: 0.7;
    transform: scale(1.02);
  }
}

/* 进入/离开动画 */
.swap-hint-enter-active {
  transition: all 0.2s cubic-bezier(0.4, 0, 0.2, 1);
}

.swap-hint-leave-active {
  transition: all 0.15s cubic-bezier(0.4, 0, 1, 1);
}

.swap-hint-enter-from {
  opacity: 0;
  transform: translate(-50%, -100%) scale(0.8) translateY(10px);
}

.swap-hint-leave-to {
  opacity: 0;
  transform: translate(-50%, -100%) scale(0.9) translateY(-5px);
}

/* 响应式设计 */
@media (max-width: 768px) {
  .hint-content {
    padding: 6px 12px;
    font-size: 13px;
    border-radius: 16px;
  }

  .hint-text {
    max-width: 200px;
  }

  .hint-icon {
    font-size: 14px;
  }

  .hint-arrow {
    font-size: 10px;
  }
}

/* 高对比度模式支持 */
@media (prefers-contrast: high) {
  .hint-content {
    background: #000;
    border: 2px solid #fff;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.5);
  }

  .target-highlight {
    border-color: #000;
    background: rgba(255, 255, 255, 0.3);
  }
}

/* 减少动画模式支持 */
@media (prefers-reduced-motion: reduce) {
  .hint-icon,
  .hint-arrow,
  .target-highlight {
    animation: none;
  }

  .swap-hint-enter-active,
  .swap-hint-leave-active {
    transition: opacity 0.2s ease;
  }

  .swap-hint-enter-from,
  .swap-hint-leave-to {
    transform: translate(-50%, -100%);
  }
}
</style>

<style>
/* 全局样式：拖拽状态下的视觉反馈 */
body.dragging-node {
  cursor: grabbing !important;
}

body.dragging-node * {
  cursor: grabbing !important;
}

/* 交换动画相关的全局样式 */
.swapping-source {
  z-index: 1000 !important;
  box-shadow: 0 8px 24px rgba(255, 122, 0, 0.4) !important;
  transform: scale(1.05) !important;
}

.swapping-target {
  z-index: 999 !important;
  box-shadow: 0 4px 16px rgba(255, 122, 0, 0.3) !important;
  border-color: #ff7a00 !important;
  border-width: 3px !important;
}

/* Vue Flow 节点在拖拽状态下的样式调整 */
.vue-flow__node.dragging {
  z-index: 1001 !important;
  box-shadow: 0 12px 32px rgba(0, 0, 0, 0.2) !important;
}

/* 禁用文本选择（拖拽时） */
body.dragging-node {
  -webkit-user-select: none;
  -moz-user-select: none;
  -ms-user-select: none;
  user-select: none;
}
</style>