<template>
  <div id="global-sider">
    <a-layout-sider
      :collapsed="layoutStore.collapsed"
      :trigger="null"
      collapsible
      width="256"
      :collapsedWidth="64"
      class="app-sider"
    >
      <div class="logo">
        <AppLogo
          :size="layoutStore.collapsed ? 'small' : 'medium'"
          variant="colored"
          :showText="!layoutStore.collapsed"
          text="Recipe Hub"
        />
      </div>

      <a-menu
        :selectedKeys="selectedKeys"
        :mode="'inline'"
        theme="light"
        class="app-menu"
        @click="doMenuClick"
      >
        <template v-for="item in menuItems">
          <a-tooltip
            v-if="layoutStore.collapsed"
            :key="`tooltip-${item.key}`"
            :title="item.label"
            placement="right"
            :overlayClassName="'sider-menu-tooltip'"
          >
            <a-menu-item :key="item.key">
              <component :is="item.icon" />
            </a-menu-item>
          </a-tooltip>
          <a-menu-item v-else :key="`menu-${item.key}`">
            <component :is="item.icon" />
            <span>{{ item.label }}</span>
          </a-menu-item>
        </template>
      </a-menu>
    </a-layout-sider>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch, h } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { type MenuProps, message } from 'ant-design-vue'
import {
  DashboardOutlined,
  BookOutlined,
  HeartOutlined,
  StarOutlined,
  ShoppingCartOutlined,
  RobotOutlined,
  ThunderboltOutlined,
} from '@ant-design/icons-vue'

import { AppLogo, UserAvatar } from '@/components'
import { useLayoutStore } from '@/stores/layoutStore'
import { useMenuPlannerStore } from '@/stores/menuPlannerStore'

/**
 * 应用主布局组件
 * 包含侧边栏导航、顶部工具栏和主内容区域
 */

const route = useRoute()
const router = useRouter()
const layoutStore = useLayoutStore()
const menuPlannerStore = useMenuPlannerStore()

// 菜单项配置
const menuItems = [
  // {
  //   key: '/dashboard',
  //   label: '仪表板',
  //   title: '仪表板',
  //   icon: DashboardOutlined,
  // },
  // {
  //   key: '/recipes',
  //   label: '食谱浏览',
  //   title: '食谱浏览',
  //   icon: BookOutlined,
  // },
  {
    key: '/recipegallery',
    label: '我的食谱',
    title: '我的食谱',
    icon: HeartOutlined,
  },
  {
    key: '/shopping-list',
    label: '购物清单',
    title: '购物清单',
    icon: ShoppingCartOutlined,
  },
  {
    key: '/menu-planner',
    label: 'AI菜单规划',
    title: 'AI菜单规划',
    icon: ThunderboltOutlined,
  },
  {
    key: '/ai-assistant',
    label: 'AI烹饪助手',
    title: 'AI烹饪助手',
    icon: RobotOutlined,
  },
]

// 响应式状态
const selectedKeys = ref<string[]>([])
router.afterEach((to) => {
  selectedKeys.value = [to.path]
})

const doMenuClick = ({ key }: { key: string }) => {
  // 移除前缀，获取真实的路由路径
  const realPath = key.startsWith('menu-') ? key.replace('menu-', '') : key
  
  // ✅ 智能导航逻辑：针对 AI 菜单规划
  if (realPath === '/menu-planner') {
    // 检查是否已有优化流程结果
    if (menuPlannerStore.optimizedFlow) {
      // 有优化结果，直接跳转到流程优化页
      router.push('/menu-planner/flow').catch(err => {
        console.error('Navigation error:', err)
      })
      return
    }
    // 如果没有优化结果，正常跳转到菜单规划首页
  }
  
  // 其他菜单项正常跳转
  router.push(realPath).catch(err => {
    console.error('Navigation error:', err)
    console.error('Failed to navigate to:', realPath)
  })
}


// 监听路由变化，更新选中的菜单项
// watch(
//   () => route.path,
//   (newPath) => {
//     if (newPath.includes('/dashboard')) {
//       selectedKeys.value = ['dashboard']
//     } else if (newPath.includes('/recipes')) {
//       selectedKeys.value = ['recipes']
//     } else if (newPath.includes('/collections')) {
//       selectedKeys.value = ['collections']
//     } else if (newPath.includes('/favorites')) {
//       selectedKeys.value = ['favorites']
//     } else if (newPath.includes('/grocery')) {
//       selectedKeys.value = ['grocery']
//     } else if (newPath.includes('/profile')) {
//       selectedKeys.value = ['profile']
//     }
//   },
//   { immediate: true }
// )

// 事件处理
const handleLogout = async () => {
  try {
    // TODO: 调用登出API
    // await userStore.logout()
    message.success('退出登录成功')
    await router.push('/user/login')
  } catch (error) {
    message.error('退出登录失败')
  }
}
</script>

<style lang="less" scoped>
.app-sider {
  background: linear-gradient(180deg, #ffffff 0%, #fffdfa 100%);
  box-shadow: 0 8px 30px rgba(29, 31, 33, 0.06);
  position: relative;
  z-index: 90;
  border-right: 0;
  border-top-right-radius: 14px;
  border-bottom-right-radius: 14px;
  overflow: visible;
  transition: transform 220ms ease, box-shadow 220ms ease;

  // 轻微浮动效果
  &:hover {
    transform: translateY(-2px);
    box-shadow: 0 18px 40px rgba(29, 31, 33, 0.08);
  }

  .logo {
    height: 72px;
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 0 18px;
    border-bottom: none;
    transition: all 0.28s ease;
    overflow: hidden;
    
    .ant-layout-sider-collapsed & {
      padding: 0 10px;
    }
  }

  .app-menu {
    border-right: none;
    padding: 12px 8px;

    :deep(.ant-menu-item) {
      margin: 6px 8px;
      border-radius: 12px;
      display: flex;
      align-items: center;
      gap: 12px;
      padding: 10px 14px;
      transition: transform 180ms ease, background-color 180ms ease, color 180ms ease;
      position: relative;

      .anticon {
        margin-right: 0;
        width: 28px;
        text-align: center;
        font-size: 18px;
        transition: color 180ms ease, transform 180ms ease;
      }

      &:hover {
        transform: translateX(3px);
        background-color: rgba(255, 122, 0, 0.06);
        color: #ff7a00;
      }

      &:not(.ant-menu-item-selected) {
        color: rgba(0,0,0,0.75);
      }

      &.ant-menu-item-selected {
        background: rgba(255, 122, 0, 0.06);
        color: #ff7a00;

        .anticon {
          color: #ff7a00;
        }

        // 左侧强调条
        &::before {
          content: '';
          position: absolute;
          left: 6px;
          top: 8px;
          bottom: 8px;
          width: 4px;
          border-radius: 4px;
          background: linear-gradient(180deg, #ff7a00, #ff9500);
        }
      }
    }

    &.ant-menu-inline-collapsed {
      :deep(.ant-menu-item) {
        margin: 6px 6px;
        text-align: center;
        padding: 10px 8px;
        position: relative;
        border-radius: 8px;
        
        .anticon {
          font-size: 18px;
        }
        
        &:hover {
          transform: translateX(2px);
        }
      }
    }

  }
}

// 响应式适配
@media (max-width: 768px) {
  .app-sider {
    position: fixed;
    z-index: 1000;
    height: 100vh;
    
    .logo {
      padding: 0 8px;
    }
    
    .app-menu {
      padding: 12px 0;
      
      :deep(.ant-menu-item) {
        margin: 2px 8px;
        
        .anticon {
          font-size: 14px;
        }
      }
      
      &.ant-menu-inline-collapsed {
        :deep(.ant-menu-item) {
          margin: 2px 4px;
          padding: 0 12px;
          
          .anticon {
            font-size: 16px;
          }
        }
      }
    }
  }
}

// 收起状态下的整体动画
.ant-layout-sider-collapsed {
  .app-sider {
    .logo, .app-menu {
      transition: all 0.3s ease;
    }
  }
}
</style>

<!-- 全局Tooltip样式，解决透明度问题 -->
<style lang="less">
// 专门针对侧边栏菜单的Tooltip样式 - 淡橙色主题
.sider-menu-tooltip.ant-tooltip {
  z-index: 1200 !important; // 确保在侧边栏之上
  
  .ant-tooltip-inner {
    background-color: #ffb366 !important; // 淡橙色
    border-radius: 6px !important;
    font-size: 12px !important;
    padding: 6px 12px !important;
    border: none !important;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15) !important;
    color: #fff !important;
    opacity: 1 !important;
  }
  
  &.ant-tooltip-placement-right {
    .ant-tooltip-arrow {
      &::before {
        background-color: #ffb366 !important;
        border: none !important;
      }
      &::after {
        background-color: #ffb366 !important;
        border: none !important;
      }
    }
  }
  
  // 确保整个Tooltip完全不透明
  opacity: 1 !important;
}

// 确保所有相关的tooltip都使用统一样式
.sider-menu-tooltip {
  &.ant-tooltip {
    z-index: 1200 !important;
  }
}
</style>
