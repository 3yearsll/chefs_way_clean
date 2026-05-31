<template>
  <div id="global-header">
    <a-layout-header class="app-header">
      <div class="header-left">
        <!-- 侧边栏收起/展开按钮 -->
        <a-button
          v-if="!hideSiderToggle"
          type="text"
          :icon="layoutStore.collapsed ? h(MenuUnfoldOutlined) : h(MenuFoldOutlined)"
          @click="layoutStore.toggleCollapsed"
          class="control-btn sider-toggle"
          title="收起/展开侧边栏"
        />
        
        <!-- 分隔线 -->
        <a-divider v-if="!hideSiderToggle" type="vertical" class="divider" />
        
        <!-- 返回按钮 -->
        <a-button
          type="text"
          :icon="h(ArrowLeftOutlined)"
          @click="goBack"
          class="control-btn back-btn"
          title="返回上一页"
        />
      </div>

      <div class="header-right">
        <a-space :size="12">
          <!-- 通知按钮 -->
          <!-- <a-button 
            type="text" 
            :icon="h(BellOutlined)" 
            class="action-btn notification-btn"
            title="通知"
          />
           -->
          <!-- 设置按钮 -->
          <a-button 
            type="text" 
            :icon="h(SettingOutlined)" 
            class="action-btn settings-btn"
            title="设置"
            @click="$router.push('/user/settings')"
          />

          <!-- 用户头像下拉菜单 -->
          <a-dropdown placement="bottomRight">
            <div class="user-avatar-wrapper">
              <UserAvatar
                :src="userAvatar"
                :userName="userName"
                :userRole="userRole"
                size="medium"
                :clickable="true"
                :showOnlineStatus="true"
                :isOnline="true"
              />
            </div>
            <template #overlay>
              <a-menu class="user-menu">
                <a-menu-item @click="$router.push('/user/airbnb-profile')" class="menu-item">
                  <i class="fa fa-user menu-icon"></i>
                  个人资料
                </a-menu-item>
                <a-menu-divider />
                <a-menu-item @click="handleLogout" class="menu-item logout-item">
                  <i class="fa fa-sign-out menu-icon"></i>
                  退出登录
                </a-menu-item>
              </a-menu>
            </template>
          </a-dropdown>
        </a-space>
      </div>
    </a-layout-header>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch, h } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import {
  MenuFoldOutlined,
  MenuUnfoldOutlined,
  BellOutlined,
  SettingOutlined,
  ArrowLeftOutlined,
} from '@ant-design/icons-vue'
import { useLoginUserStore } from '@/stores/userLoginStore'
import { useLayoutStore } from '@/stores/layoutStore'
import { UserAvatar } from '@/components'
/**
 * 应用主布局组件
 * 包含侧边栏导航、顶部工具栏和主内容区域
 */

// Props
interface Props {
  hideSiderToggle?: boolean
  backTo?: string  // Custom back navigation path
}

const props = withDefaults(defineProps<Props>(), {
  hideSiderToggle: false,
  backTo: ''
})

const route = useRoute()
const router = useRouter()
const userStore = useLoginUserStore()
const layoutStore = useLayoutStore()

// 响应式状态
const selectedKeys = ref<string[]>([])

// 计算属性
const userName = computed(() => userStore.loginUser?.userName)
const userAvatar = computed(() => userStore.loginUser?.userAvatar)
const userRole = computed(() => userStore.loginUser?.userRole)

// 监听路由变化，更新选中的菜单项
watch(
  () => route.path,
  (newPath) => {
    if (newPath.includes('/recipegallery')) {
      selectedKeys.value = ['recipegallery']
    } else if (newPath.includes('/recipes')) {
      selectedKeys.value = ['recipes']
    } else if (newPath.includes('/collections')) {
      selectedKeys.value = ['collections']
    } else if (newPath.includes('/favorites')) {
      selectedKeys.value = ['favorites']
    } else if (newPath.includes('/grocery')) {
      selectedKeys.value = ['grocery']
    } else if (newPath.includes('/profile')) {
      selectedKeys.value = ['profile']
    }
  },
  { immediate: true },
)

// 事件处理
const handleLogout = async () => {
  try {
    // 调用登出API，清除前端状态和后端Session/Redis缓存
    const success = await userStore.logout()
    if (success) {
      // 跳转到登录页面
      await router.push('/user/login')
    }
  } catch (error) {
    console.error('退出登录失败:', error)
    message.error('退出登录失败')
  }
}

// 返回上一页功能
const goBack = () => {
  // 如果指定了自定义返回路径，使用该路径
  if (props.backTo) {
    router.push(props.backTo)
    return
  }
  // 否则使用浏览器历史返回
  if (window.history.length > 1) {
    router.go(-1)
  } else {
    router.push('/recipegallery')
  }
}
</script>

<style lang="less" scoped>
.app-header {
  position: sticky;
  top: 0;
  left: 0;
  right: 0;
  background: rgba(255, 255, 255, 0.78);
  backdrop-filter: blur(6px) saturate(120%);
  padding: 0 24px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-shadow: 0 6px 20px rgba(0, 0, 0, 0.06);
  border-bottom: 1px solid rgba(0, 0, 0, 0.04);
  z-index: 60;

  .header-left {
    display: flex;
    align-items: center;
    gap: 12px;
    
    .control-btn {
      display: flex;
      align-items: center;
      justify-content: center;
      width: 40px;
      height: 40px;
      border-radius: 10px;
      transition: transform 180ms ease, background-color 180ms ease, box-shadow 180ms ease;
      background: transparent;
      box-shadow: none;

      :deep(.anticon) {
        font-size: 16px;
      }

      &:hover {
        color: #ff7a00;
        background-color: rgba(255, 122, 0, 0.06);
        transform: translateY(-2px);
        box-shadow: 0 6px 18px rgba(255, 122, 0, 0.06);
      }

      &:active {
        transform: translateY(0);
      }
    }
    
    .sider-toggle {
      border: none;
    }
    
    .back-btn {
      border: none;
    }
    
    .divider {
      height: 24px;
      margin: 0 6px;
      border-color: rgba(0,0,0,0.06);
      opacity: 0.7;
    }
  }

  .header-right {
    display: flex;
    align-items: center;
    
    .action-btn {
      display: flex;
      align-items: center;
      justify-content: center;
      width: 36px;
      height: 36px;
      border-radius: 8px;
      border: none;
      transition: transform 180ms ease, background-color 180ms ease, box-shadow 180ms ease;
      background: transparent;
      :deep(.anticon) {
        font-size: 16px;
      }

      &:hover {
        color: #ff7a00;
        background-color: rgba(255, 122, 0, 0.06);
        transform: translateY(-2px);
      }

      &:active {
        transform: translateY(0);
      }
    }
    
    .user-avatar-wrapper {
      cursor: pointer;
      border-radius: 50%;
      transition: transform 180ms ease, box-shadow 180ms ease;
      
      &:hover {
        transform: translateY(-2px) scale(1.03);
        box-shadow: 0 10px 30px rgba(255, 122, 0, 0.12);
      }
    }
  }
}

// 全局用户菜单样式
:deep(.user-menu) {
  .menu-item {
    display: flex;
    align-items: center;
    padding: 8px 16px;
    transition: all 0.3s ease;
    
    .menu-icon {
      margin-right: 8px;
      width: 16px;
      text-align: center;
    }
    
    &:hover {
      background-color: #fff2e8;
      color: #ff7a00;
    }
  }
  
  .logout-item {
    &:hover {
      background-color: #fff2f0;
      color: #ff4d4f;
    }
  }
}

// 响应式适配
@media (max-width: 768px) {
  .app-header {
    padding: 0 16px;
    
    .header-left {
      gap: 8px;
      
      .control-btn {
        width: 36px;
        height: 36px;
        
        :deep(.anticon) {
          font-size: 14px;
        }
      }
      
      .divider {
        height: 20px;
      }
    }
    
    .header-right {
      .action-btn {
        width: 32px;
        height: 32px;
        
        :deep(.anticon) {
          font-size: 14px;
        }
      }
    }
  }
}

@media (max-width: 480px) {
  .app-header {
    padding: 0 12px;
    
    .header-left {
      gap: 6px;
      
      .control-btn {
        width: 32px;
        height: 32px;
      }
    }
  }
}
</style>
