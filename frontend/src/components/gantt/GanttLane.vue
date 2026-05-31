<template>
  <div 
    class="gantt-lane"
    :class="{ 'lane-even': index % 2 === 0, 'lane-odd': index % 2 === 1 }"
    :style="{
      top: topPosition + 'px',
      width: width + 'px',
      height: height + 'px',
      background: lane.color || (index % 2 === 0 ? '#fafafa' : '#ffffff')
    }"
  >
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { LAYOUT_CONFIG } from '@/utils/ganttConstants'

const props = defineProps({
  lane: {
    type: Object,
    required: true
  },
  index: {
    type: Number,
    required: true
  },
  width: {
    type: Number,
    required: true
  }
})

const topPosition = computed(() => {
  return props.index * LAYOUT_CONFIG.LANE_HEIGHT
})

const height = LAYOUT_CONFIG.LANE_HEIGHT
</script>

<style scoped>
.gantt-lane {
  position: absolute;
  left: 0;
  border-bottom: 1px solid #e0e0e0;
  transition: background-color 0.2s;
}

.gantt-lane:hover {
  background-color: #f5f5f5 !important;
}

.lane-even {
  background: #fafafa;
}

.lane-odd {
  background: #ffffff;
}
</style>
