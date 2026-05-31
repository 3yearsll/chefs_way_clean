import { defineStore } from 'pinia'
import { ref } from 'vue'

/**
 * 布局状态管理
 * 用于管理侧边栏收起状态等全局布局相关状态
 */
export const useLayoutStore = defineStore('layout', () => {
  // 侧边栏收起状态
  const collapsed = ref(false)
  
  /**
   * 切换侧边栏收起状态
   */
  const toggleCollapsed = () => {
    collapsed.value = !collapsed.value
  }
  
  /**
   * 设置侧边栏收起状态
   * @param value 收起状态
   */
  const setCollapsed = (value: boolean) => {
    collapsed.value = value
  }
  
  return {
    collapsed,
    toggleCollapsed,
    setCollapsed
  }
})
