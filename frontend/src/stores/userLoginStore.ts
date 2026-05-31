import { defineStore } from "pinia";
import { ref } from "vue";
import { message } from 'ant-design-vue'
import { getLoginUser, userLogout } from "@/api/userController";
import { appInitService } from "@/services/appInitService";
import { useMenuPlannerStore } from "@/stores/menuPlannerStore";

/**
 * 用户登录状态Store
 * 管理用户登录信息和认证状态
 */
export const useLoginUserStore = defineStore("loginUser", () => {
  const loginUser = ref<API.LoginUserVO | null>(null);
  const menuPlannerStore = useMenuPlannerStore();

  /**
   * 获取当前登录用户信息
   */
  async function fetchLoginUser() {
    try {
      const res = await getLoginUser();
      if (res.data.code === 0 && res.data.data) {
        const wasLoggedIn = !!loginUser.value;
        const isSwitchUser = loginUser.value?.id !== res.data.data.id;

        if (isSwitchUser) {
          menuPlannerStore.clearAll();
          localStorage.removeItem('menu-planner');
        }

        loginUser.value = res.data.data;
        menuPlannerStore.setCurrentUserId(res.data.data.id ?? null);
        
        // 如果是新登录或切换账号，做初始化和缓存清理
        if (!wasLoggedIn || isSwitchUser) {
          console.log('👤 检测到用户登录，开始初始化应用数据...');
          // 异步执行初始化，不阻塞登录流程
          appInitService.onUserLogin().catch(error => {
            console.error('❌ 用户登录后初始化失败:', error);
          });
          // 登录后预加载用户菜谱，避免后续功能依赖旧缓存
          menuPlannerStore.loadUserRecipes().catch(error => {
            console.error('❌ 登录后预加载菜谱失败:', error);
          });
        }
        
        return res.data.data;
      } else {
        // 未登录或获取失败
        loginUser.value = null;
        return null;
      }
    } catch (error) {
      console.error('获取用户信息失败:', error);
      loginUser.value = null;
      return null;
    }
  }

  /**
   * 设置登录用户信息
   */
  function setLoginUser(newLoginUser: API.LoginUserVO | null) {
    const isSwitchUser = newLoginUser?.id && loginUser.value?.id && newLoginUser.id !== loginUser.value.id;
    if (isSwitchUser) {
      menuPlannerStore.clearAll();
      localStorage.removeItem('menu-planner');
    }
    menuPlannerStore.setCurrentUserId(newLoginUser?.id ?? null);
    loginUser.value = newLoginUser;
  }

  /**
   * 用户登出
   */
  async function logout() {
    try {
      const res = await userLogout();
      if (res.data.code === 0) {
        loginUser.value = null;
        // 清除菜单规划及流程优化的缓存，避免用户切换后看到旧数据
        menuPlannerStore.clearAll();
        localStorage.removeItem('menu-planner');
        menuPlannerStore.setCurrentUserId(null);
        
        // 触发用户登出清理
        appInitService.onUserLogout().catch(error => {
          console.error('❌ 用户登出清理失败:', error);
        });
        
        message.success('退出登录成功');
        return true;
      } else {
        message.error(res.data.message || '退出登录失败');
        return false;
      }
    } catch (error) {
      console.error('退出登录失败:', error);
      message.error('退出登录失败');
      return false;
    }
  }

  /**
   * 清除用户信息（用于强制登出）
   */
  function clearUser() {
    loginUser.value = null;
  }

  return { 
    loginUser, 
    setLoginUser, 
    fetchLoginUser, 
    logout,
    clearUser
  };
}
// TODO: 安装pinia-plugin-persistedstate后启用持久化
// , {
//   persist: {
//     key: 'chef-way-user',
//     storage: localStorage,
//     paths: ['loginUser']
//   }
// }
);

