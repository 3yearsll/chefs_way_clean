<template>
  <div class="gantt-timeline">
    <!-- 左侧占位（对齐泳道标签） -->
    <div class="timeline-label-spacer"></div>
    
    <!-- 时间刻度（可滚动） -->
    <div class="timeline-scroll-wrapper" ref="scrollWrapperRef">
      <div class="timeline-ticks" :style="{ width: timelineWidth + 'px', minWidth: timelineWidth + 'px' }">
        <div 
          v-for="tick in ticks"
          :key="tick.minute"
          class="timeline-tick"
          :style="{ left: (tick.x - baseX) + 'px' }"
        >
          <div class="tick-line"></div>
          <div class="tick-label">{{ tick.label }}</div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { LAYOUT_CONFIG } from '@/utils/ganttConstants'
import { generateTimeScale } from '@/utils/ganttMapper'

const props = defineProps({
  maxMinutes: {
    type: Number,
    required: true
  },
  timeScale: {
    type: Number,
    default: 10
  }
})

const baseX = LAYOUT_CONFIG.BASE_X
const scrollWrapperRef = ref(null)

// 生成时间刻度
const ticks = computed(() => {
  return generateTimeScale(props.maxMinutes)
})

// 时间轴总宽度
const timelineWidth = computed(() => {
  return props.maxMinutes * props.timeScale + 100
})

// 暴露同步滚动方法
const syncScroll = (scrollLeft) => {
  if (scrollWrapperRef.value) {
    scrollWrapperRef.value.scrollLeft = scrollLeft
  }
}

defineExpose({
  syncScroll
})
</script>

<style scoped>
.gantt-timeline {
  display: flex;
  height: 50px;
  background: #fafafa;
  border-bottom: 2px solid #e0e0e0;
  position: sticky;
  top: 0;
  z-index: 20;
}

.timeline-label-spacer {
  width: 150px; /* 与泳道标签宽度一致 */
  flex-shrink: 0;
  background: #fafafa;
  border-right: 2px solid #e0e0e0;
}

/* 新增：时间轴滚动包装器 */
.timeline-scroll-wrapper {
  flex: 1;
  overflow-x: auto;
  overflow-y: hidden;
  /* 隐藏滚动条，使用任务区域的滚动条 */
  scrollbar-width: none; /* Firefox */
  -ms-overflow-style: none; /* IE/Edge */
}

.timeline-scroll-wrapper::-webkit-scrollbar {
  display: none; /* Chrome/Safari/Opera */
}

.timeline-ticks {
  position: relative;
  background: #ffffff;
  height: 100%;
}

.timeline-tick {
  position: absolute;
  top: 0;
  transform: translateX(-50%);
}

.tick-line {
  width: 1px;
  height: 20px;
  background: #bdbdbd;
  margin: 0 auto;
}

.tick-label {
  margin-top: 4px;
  font-size: 12px;
  color: #757575;
  text-align: center;
  white-space: nowrap;
}
</style>
