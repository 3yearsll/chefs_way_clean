/**
 * 甘特图常量配置
 * Phase 1 MVP
 */

// 泳道配置（固定顺序）
export const LANE_CONFIG = [
  { id: 'stove-1', name: '🔥 灶台 #1', resourceType: 'stove', resourceId: 1, color: '#FFF3E0' },
  { id: 'stove-2', name: '🔥 灶台 #2', resourceType: 'stove', resourceId: 2, color: '#FFF3E0' },
  { id: 'cutting-0', name: '🔪 案板', resourceType: 'cutting', resourceId: 0, color: '#E3F2FD' },
  { id: 'worker-0', name: '👨‍🍳 人工操作', resourceType: 'worker', resourceId: 0, color: '#F1F8E9' },
  { id: 'free-0', name: '⏳ 自由任务', resourceType: 'free', resourceId: 0, color: '#F5F5F5' }
]

// 泳道索引映射（用于快速查找）
export const LANE_INDEX_MAP = LANE_CONFIG.reduce((map, lane, index) => {
  map[lane.id] = index
  return map
}, {})

// 泳道颜色映射
export const LANE_COLOR_MAP = LANE_CONFIG.reduce((map, lane) => {
  map[lane.id] = lane.color
  return map
}, {})

// 时间比例配置
export const TIME_CONFIG = {
  SCALE: 20,              // 每分钟的像素数（增加宽度，原10改为20）
  MIN_SCALE: 10,          // 最小比例（增加）
  MAX_SCALE: 50,          // 最大比例（增加）
  TICK_INTERVAL: 5        // 时间刻度间隔（分钟）
}

// 布局配置
export const LAYOUT_CONFIG = {
  LANE_HEIGHT: 80,        // 泳道高度
  LANE_PADDING: 10,       // 泳道内边距
  TASK_HEIGHT: 60,        // 任务条高度
  BASE_X: 150,            // 起始X坐标（留给泳道标签，增加宽度）
  BASE_Y: 60,             // 起始Y坐标（留给时间轴）
  TIMELINE_HEIGHT: 50     // 时间轴高度
}

// 操作类型颜色
export const OPERATION_COLORS = {
  wash: '#4CAF50',        // 绿色 - 洗涤
  cut: '#2196F3',         // 蓝色 - 切配
  fry: '#FF9800',         // 橙色 - 煎炒
  stew: '#9E9E9E',        // 灰色 - 炖煮
  boil: '#00BCD4',        // 青色 - 煮制
  steam: '#03A9F4',       // 浅蓝 - 蒸制
  prep: '#8BC34A',        // 浅绿 - 准备
  default: '#757575'      // 默认灰
}

// 操作类型中文名称
export const OPERATION_LABELS = {
  wash: '洗涤',
  cut: '切配',
  fry: '煎炒',
  stew: '炖煮',
  boil: '煮制',
  steam: '蒸制',
  prep: '准备',
  default: '其他'
}

// 资源类型中文名称
export const RESOURCE_LABELS = {
  stove: '灶台',
  cutting: '案板',
  worker: '人工',
  free: '自由',
  default: '未知'
}

// 依赖类型样式
export const DEPENDENCY_STYLES = {
  hard: {
    stroke: '#424242',
    strokeWidth: 2,
    strokeDasharray: '0',
    label: '必须等待'
  },
  soft: {
    stroke: '#BDBDBD',
    strokeWidth: 2,
    strokeDasharray: '5,5',
    label: '可并行'
  }
}
