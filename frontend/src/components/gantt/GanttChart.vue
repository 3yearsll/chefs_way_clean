<template>
  <div class="gantt-chart-container">
    <!-- 时间轴 -->
    <GanttTimeline 
      ref="timelineRef"
      :max-minutes="maxMinutes"
      :time-scale="timeScale"
    />
    
    <!-- 甘特图主体 - 支持横向滚动 -->
    <div class="gantt-body" :style="{ height: chartHeight + 'px' }">
      <!-- 泳道标签列（固定） -->
      <div class="lane-labels">
        <div 
          v-for="lane in lanes" 
          :key="lane.id"
          class="lane-label"
          :style="{ height: laneHeight + 'px' }"
        >
          <span class="lane-name">{{ lane.name }}</span>
        </div>
      </div>
      
      <!-- 任务区域（可滚动） -->
      <div class="tasks-scroll-wrapper" ref="tasksScrollRef" @scroll="handleScroll">
        <div 
          class="tasks-container" 
          :style="{ 
            width: chartWidth + 'px',
            minWidth: chartWidth + 'px'
          }"
        >
          <!-- 泳道背景 -->
          <GanttLane 
            v-for="(lane, index) in lanes"
            :key="lane.id"
            :lane="lane"
            :index="index"
            :width="chartWidth"
          />
          
          <!-- 任务条 -->
          <GanttTask
            v-for="task in tasks"
            :key="task.id"
            :task="task"
            @task-click="handleTaskClick"
          />
        </div>
      </div>
    </div>
    
    <!-- 空状态提示 -->
    <div v-if="!tasks || tasks.length === 0" class="gantt-empty">
      <a-empty description="暂无优化数据" />
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { LANE_CONFIG, LAYOUT_CONFIG } from '@/utils/ganttConstants'
import { 
  mapStepsToGanttTasks, 
  calculateGanttWidth, 
  calculateGanttHeight,
  debugStepsStatistics
} from '@/utils/ganttMapper'
import GanttTimeline from './GanttTimeline.vue'
import GanttLane from './GanttLane.vue'
import GanttTask from './GanttTask.vue'

const props = defineProps({
  steps: {
    type: Array,
    default: () => []
  },
  timeScale: {
    type: Number,
    default: 10
  }
})

const emit = defineEmits(['task-click'])

// Refs
const timelineRef = ref(null)
const tasksScrollRef = ref(null)

// 滚动同步
const handleScroll = (e) => {
  if (timelineRef.value && timelineRef.value.syncScroll) {
    timelineRef.value.syncScroll(e.target.scrollLeft)
  }
}

// 泳道配置
const lanes = LANE_CONFIG
const laneHeight = LAYOUT_CONFIG.LANE_HEIGHT

// 转换步骤数据为甘特图任务
const tasks = computed(() => {
  if (!props.steps || props.steps.length === 0) {
    return []
  }
  
  // 调试输出
  debugStepsStatistics(props.steps)
  
  return mapStepsToGanttTasks(props.steps)
})

// 计算最大时间
const maxMinutes = computed(() => {
  if (!props.steps || props.steps.length === 0) return 60
  return Math.max(...props.steps.map(s => s.endMinute || 0))
})

// 计算图表宽度和高度
const chartWidth = computed(() => calculateGanttWidth(props.steps))
const chartHeight = computed(() => calculateGanttHeight())

// 任务点击事件
const handleTaskClick = (task) => {
  emit('task-click', task)
}
</script>

<style scoped>
.gantt-chart-container {
  width: 100%;
  background: #ffffff;
  border: 1px solid #e0e0e0;
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
}

.gantt-body {
  display: flex;
  position: relative;
  overflow: hidden; /* 改为hidden，滚动由内层控制 */
}

.lane-labels {
  width: 150px; /* 增加宽度以适应新的BASE_X */
  flex-shrink: 0;
  background: #fafafa;
  border-right: 2px solid #e0e0e0;
  position: sticky;
  left: 0;
  z-index: 10;
}

.lane-label {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0 12px;
  font-size: 14px;
  font-weight: 500;
  border-bottom: 1px solid #e0e0e0;
  color: #424242;
  background: #fafafa;
}

.lane-name {
  text-align: center;
  word-break: keep-all;
  white-space: nowrap;
}

/* 新增：可滚动区域包装器 */
.tasks-scroll-wrapper {
  flex: 1;
  overflow-x: auto;
  overflow-y: hidden;
  position: relative;
}

.tasks-container {
  position: relative;
  background: #ffffff;
  height: 100%;
}

.gantt-empty {
  padding: 60px 0;
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 300px;
}

/* 滚动条样式优化 */
.tasks-scroll-wrapper::-webkit-scrollbar {
  height: 10px;
}

.tasks-scroll-wrapper::-webkit-scrollbar-track {
  background: #f5f5f5;
  border-radius: 5px;
}

.tasks-scroll-wrapper::-webkit-scrollbar-thumb {
  background: #bdbdbd;
  border-radius: 5px;
  border: 2px solid #f5f5f5;
}

.tasks-scroll-wrapper::-webkit-scrollbar-thumb:hover {
  background: #9e9e9e;
}
</style>
