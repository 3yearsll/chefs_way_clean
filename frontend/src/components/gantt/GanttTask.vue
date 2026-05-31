<template>
  <a-tooltip placement="top" :mouseEnterDelay="0.3">
    <template #title>
      <div class="task-tooltip">
        <h4 style="margin: 0 0 8px 0; color: #fff;">{{ task.title }}</h4>
        <p style="margin: 4px 0;"><strong>菜品：</strong>{{ task.recipeName }}</p>
        <p style="margin: 4px 0;"><strong>时间：</strong>{{ task.startMinute }} - {{ task.endMinute }} 分钟</p>
        <p style="margin: 4px 0;"><strong>耗时：</strong>{{ formattedDuration }}</p>
        <p style="margin: 4px 0;"><strong>操作：</strong>{{ operationLabel }}</p>
        <p style="margin: 4px 0;"><strong>资源：</strong>{{ resourceLabel }}</p>
        <p v-if="task.note" style="margin: 4px 0;"><strong>备注：</strong>{{ task.note }}</p>
      </div>
    </template>
    
    <div 
      class="gantt-task"
      :class="taskClasses"
      :style="taskStyle"
      @click="handleClick"
    >
      <div class="task-content">
        <div class="task-title">{{ task.title }}</div>
        <div class="task-duration">{{ formattedDuration }}</div>
      </div>
    </div>
  </a-tooltip>
</template>

<script setup>
import { computed } from 'vue'
import { getOperationLabel, getResourceLabel, formatMinutes } from '@/utils/ganttMapper'

const props = defineProps({
  task: {
    type: Object,
    required: true
  }
})

const emit = defineEmits(['task-click'])

// 导入布局配置
import { LAYOUT_CONFIG } from '@/utils/ganttConstants'

// 任务样式
const taskStyle = computed(() => {
  return {
    left: (props.task.x - LAYOUT_CONFIG.BASE_X) + 'px',  // 减去泳道标签宽度（150px）
    top: (props.task.y - LAYOUT_CONFIG.BASE_Y) + 'px',    // 减去时间轴高度（60px）
    width: props.task.width + 'px',
    height: props.task.height + 'px',
    backgroundColor: props.task.color,
    borderColor: props.task.color
  }
})

// 任务类名
const taskClasses = computed(() => {
  const classes = []
  if (props.task.canParallel) {
    classes.push('task-parallel')
  }
  if (props.task.operationType === 'stew') {
    classes.push('task-waiting')
  }
  return classes
})

// 格式化耗时
const formattedDuration = computed(() => {
  return formatMinutes(props.task.duration)
})

// 操作类型标签
const operationLabel = computed(() => {
  return getOperationLabel(props.task.operationType)
})

// 资源标签
const resourceLabel = computed(() => {
  return getResourceLabel(props.task.resourceType, props.task.resourceId)
})

// 点击事件
const handleClick = () => {
  emit('task-click', props.task)
}
</script>

<style scoped>
.gantt-task {
  position: absolute;
  border: 2px solid;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.2s;
  display: flex;
  align-items: center;
  padding: 8px 12px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
  overflow: hidden;
}

.gantt-task:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
  z-index: 100;
}

/* 等待型任务（炖煮）视觉弱化 */
.gantt-task.task-waiting {
  opacity: 0.7;
  border-style: dashed;
}

.gantt-task.task-parallel {
  border-width: 3px;
}

.task-content {
  width: 100%;
  overflow: hidden;
}

.task-title {
  font-size: 13px;
  font-weight: 500;
  color: #ffffff;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  text-shadow: 0 1px 2px rgba(0, 0, 0, 0.3);
}

.task-duration {
  font-size: 11px;
  color: rgba(255, 255, 255, 0.9);
  margin-top: 2px;
  text-shadow: 0 1px 2px rgba(0, 0, 0, 0.3);
}

.task-tooltip {
  max-width: 300px;
}

.task-tooltip p {
  color: rgba(255, 255, 255, 0.9);
  font-size: 13px;
}
</style>
