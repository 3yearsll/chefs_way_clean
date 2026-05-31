<template>
  <div class="airbnb-settings-layout">
    <a-layout>
      <!-- Global Header -->
      <GlobalHeader :hide-sider-toggle="true" back-to="/recipegallery" />
        
        <!-- Content Area -->
        <a-layout-content class="settings-page-content">
          <div class="page-container">
            <!-- Left Sidebar -->
            <div class="sidebar">
              <h1 class="sidebar-title">账户设置</h1>
              
              <nav class="sidebar-nav">
                <div 
                  class="nav-item" 
                  :class="{ active: activeSection === 'security' }"
                  @click="activeSection = 'security'"
                >
                  <div class="nav-icon-wrapper">
                    <lock-outlined />
                  </div>
                  <span class="nav-text">登录与安全</span>
                </div>
                
                <!-- <div 
                  class="nav-item"
                  :class="{ active: activeSection === 'notifications' }"
                  @click="activeSection = 'notifications'"
                >
                  <div class="nav-icon-wrapper">
                    <bell-outlined />
                  </div>
                  <span class="nav-text">通知设置</span>
                </div> -->
              </nav>
            </div>

            <!-- Vertical Divider -->
            <div class="vertical-divider"></div>

            <!-- Right Content -->
            <div class="main-content">
              <!-- Security Section -->
              <div v-if="activeSection === 'security'" class="section-wrapper">
                <div class="header-section">
                  <h2 class="section-title">登录与安全</h2>
                  <p class="section-desc">管理您的账户密码和安全设置</p>
                </div>

                <!-- Settings List -->
                <div class="settings-list">
                  <!-- Password Setting -->
                  <div class="setting-item" @click="openPasswordModal">
                    <div class="setting-icon">
                      <key-outlined />
                    </div>
                    <div class="setting-content">
                      <div class="setting-label">密码</div>
                      <div class="setting-value">********</div>
                    </div>
                    <div class="setting-action">
                      <span class="action-text">修改</span>
                      <right-outlined class="action-arrow" />
                    </div>
                  </div>

                  <!-- Account Info (Read Only) -->
                  <div class="setting-item readonly">
                    <div class="setting-icon">
                      <user-outlined />
                    </div>
                    <div class="setting-content">
                      <div class="setting-label">账号</div>
                      <div class="setting-value">{{ userAccount }}</div>
                    </div>
                  </div>

                  <!-- Join Date (Read Only) -->
                  <div class="setting-item readonly">
                    <div class="setting-icon">
                      <calendar-outlined />
                    </div>
                    <div class="setting-content">
                      <div class="setting-label">注册时间</div>
                      <div class="setting-value">{{ joinDate }}</div>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </a-layout-content>
    </a-layout>

    <!-- Change Password Modal -->
    <a-modal
      v-model:open="passwordModalVisible"
      :footer="null"
      :closable="false"
      width="480px"
      class="airbnb-modal"
      @cancel="closePasswordModal"
      centered
    >
      <div class="modal-header">
        <button class="close-btn" @click="closePasswordModal">
          <close-outlined />
        </button>
      </div>
      <div class="modal-content-body">
        <h2 class="modal-title">修改密码</h2>
        <p class="modal-desc">为了您的账户安全，请设置一个至少8位的新密码</p>
        
        <a-form 
          ref="passwordFormRef"
          :model="passwordForm" 
          :rules="passwordRules"
          layout="vertical"
          class="password-form"
        >
          <a-form-item label="当前密码" name="oldPassword">
            <a-input-password 
              v-model:value="passwordForm.oldPassword"
              placeholder="请输入当前密码"
              size="large"
              class="airbnb-input"
            />
          </a-form-item>
          
          <a-form-item label="新密码" name="newPassword">
            <a-input-password 
              v-model:value="passwordForm.newPassword"
              placeholder="请输入新密码（至少8位）"
              size="large"
              class="airbnb-input"
            />
          </a-form-item>
          
          <a-form-item label="确认新密码" name="confirmPassword">
            <a-input-password 
              v-model:value="passwordForm.confirmPassword"
              placeholder="请再次输入新密码"
              size="large"
              class="airbnb-input"
            />
          </a-form-item>
        </a-form>
      </div>
      <div class="modal-footer-custom">
        <a-button class="cancel-btn" @click="closePasswordModal">取消</a-button>
        <a-button type="primary" class="save-btn" :loading="saving" @click="handleChangePassword">
          确认修改
        </a-button>
      </div>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, reactive } from 'vue';
import { 
  LockOutlined,
  KeyOutlined,
  UserOutlined,
  CalendarOutlined,
  RightOutlined,
  CloseOutlined
} from '@ant-design/icons-vue';
import { useLoginUserStore } from '@/stores/userLoginStore';
import { changePassword } from '@/api/userController';
import { message } from 'ant-design-vue';
import type { FormInstance, Rule } from 'ant-design-vue/es/form';
import GlobalHeader from '@/components/common/GlobalHeader.vue';

// Store
const loginUserStore = useLoginUserStore();

// State
const activeSection = ref('security');
const passwordModalVisible = ref(false);
const saving = ref(false);
const passwordFormRef = ref<FormInstance>();

// Computed
const userAccount = computed(() => {
  const user = loginUserStore.loginUser;
  // Display partial account for privacy
  if (user?.userName) {
    return user.userName;
  }
  return '用户';
});

const joinDate = computed(() => {
  if (!loginUserStore.loginUser?.createTime) return '未知';
  const date = new Date(loginUserStore.loginUser.createTime);
  return date.toLocaleDateString('zh-CN', {
    year: 'numeric',
    month: 'long',
    day: 'numeric'
  });
});

// Password Form
const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
});

const validateConfirmPassword = async (_rule: Rule, value: string) => {
  if (value && value !== passwordForm.newPassword) {
    return Promise.reject('两次输入的密码不一致');
  }
  return Promise.resolve();
};

const passwordRules: Record<string, Rule[]> = {
  oldPassword: [
    { required: true, message: '请输入当前密码', trigger: 'blur' }
  ],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 8, message: '密码长度不能小于8位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认新密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }
  ]
};

// Methods
const openPasswordModal = () => {
  passwordForm.oldPassword = '';
  passwordForm.newPassword = '';
  passwordForm.confirmPassword = '';
  passwordModalVisible.value = true;
};

const closePasswordModal = () => {
  passwordModalVisible.value = false;
  passwordFormRef.value?.resetFields();
};

const handleChangePassword = async () => {
  try {
    await passwordFormRef.value?.validate();
  } catch {
    return;
  }

  saving.value = true;
  try {
    const res = await changePassword({
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword,
      confirmPassword: passwordForm.confirmPassword
    });

    if (res.data.code === 0) {
      message.success('密码修改成功');
      closePasswordModal();
    } else {
      message.error(res.data.message || '密码修改失败');
    }
  } catch (error: any) {
    console.error('修改密码失败:', error);
    message.error(error.message || '密码修改失败，请重试');
  } finally {
    saving.value = false;
  }
};
</script>

<style scoped lang="less">
.airbnb-settings-layout {
  min-height: 100vh;
  background-color: #f5f5f5;
}

.settings-page-content {
  background-color: #fff;
  min-height: calc(100vh - 64px);
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif;
  color: #222;
}

.page-container {
  width: 100%;
  max-width: 1400px;
  margin: 0 auto;
  padding: 48px 40px;
  display: flex;
  gap: 32px;
}

/* Sidebar - 35% */
.sidebar {
  flex: 0 0 35%;
  max-width: 400px;
}

.sidebar-title {
  font-size: 32px;
  font-weight: 800;
  margin-bottom: 32px;
  color: #222;
}

.sidebar-nav {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.nav-item {
  display: flex;
  align-items: center;
  padding: 12px 16px;
  border-radius: 8px;
  cursor: pointer;
  transition: background-color 0.2s;
  color: #717171;
  
  &:hover {
    background-color: #f7f7f7;
  }
  
  &.active {
    background-color: #f7f7f7;
    color: #222;
    font-weight: 600;
  }
}

.nav-icon-wrapper {
  margin-right: 16px;
  font-size: 20px;
  display: flex;
  align-items: center;
}

.nav-text {
  font-size: 16px;
}

/* Vertical Divider */
.vertical-divider {
  width: 1px;
  background-color: #dddddd;
  height: auto;
  min-height: 400px;
  flex-shrink: 0;
}

/* Main Content - 65% */
.main-content {
  flex: 0 0 65%;
  min-width: 0;
  padding-left: 16px;
}

.section-wrapper {
  max-width: 600px;
}

/* Header */
.header-section {
  margin-bottom: 32px;

  .section-title {
    font-size: 28px;
    font-weight: 800;
    margin: 0 0 8px 0;
    line-height: 1.125;
    color: #222;
  }

  .section-desc {
    font-size: 16px;
    color: #717171;
    margin: 0;
  }
}

/* Settings List */
.settings-list {
  display: flex;
  flex-direction: column;
  gap: 0;
}

.setting-item {
  display: flex;
  align-items: center;
  padding: 24px 0;
  border-bottom: 1px solid #ebebeb;
  cursor: pointer;
  transition: background-color 0.2s;

  &:hover:not(.readonly) {
    background-color: #f7f7f7;
    margin: 0 -16px;
    padding: 24px 16px;
    border-radius: 8px;
  }

  &.readonly {
    cursor: default;
  }
}

.setting-icon {
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  color: #222;
  margin-right: 16px;
}

.setting-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.setting-label {
  font-size: 16px;
  font-weight: 600;
  color: #222;
}

.setting-value {
  font-size: 14px;
  color: #717171;
}

.setting-action {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #222;
}

.action-text {
  font-size: 14px;
  font-weight: 600;
  text-decoration: underline;
}

.action-arrow {
  font-size: 12px;
}

/* Responsive */
@media (max-width: 768px) {
  .page-container {
    flex-direction: column;
    gap: 24px;
    padding: 24px;
  }
  
  .sidebar {
    width: 100%;
    max-width: none;
  }
  
  .vertical-divider {
    display: none;
  }
  
  .main-content {
    padding-left: 0;
  }

  .section-wrapper {
    max-width: none;
  }
}

/* Modal Styles */
:deep(.airbnb-modal) {
  .ant-modal-content {
    border-radius: 12px;
    padding: 0;
    overflow: hidden;
  }
  
  .ant-modal-body {
    padding: 0;
  }
}

.modal-header {
  padding: 16px 24px;
  display: flex;
  align-items: center;
}

.close-btn {
  background: none;
  border: none;
  cursor: pointer;
  padding: 8px;
  margin: -8px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background-color 0.2s;
  font-size: 16px;
  color: #222;

  &:hover {
    background-color: #f7f7f7;
  }
}

.modal-content-body {
  padding: 0 24px 24px;
}

.modal-title {
  font-size: 24px;
  font-weight: 800;
  margin-bottom: 12px;
  color: #222;
  line-height: 1.125;
}

.modal-desc {
  font-size: 14px;
  color: #717171;
  margin-bottom: 24px;
  line-height: 1.5;
}

.password-form {
  :deep(.ant-form-item-label) {
    label {
      font-weight: 600;
      color: #222;
    }
  }
}

.airbnb-input {
  border-radius: 8px;
  
  :deep(.ant-input) {
    padding: 12px 16px;
    font-size: 16px;
  }
  
  :deep(.ant-input-password-icon) {
    color: #717171;
  }
  
  &:hover, &:focus-within {
    border-color: #222;
  }
}

.modal-footer-custom {
  padding: 16px 24px;
  border-top: 1px solid #dddddd;
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

.cancel-btn {
  height: 48px;
  padding: 0 24px;
  font-size: 16px;
  font-weight: 600;
  border-radius: 8px;
  border-color: #222;
  color: #222;

  &:hover {
    border-color: #000;
    color: #000;
  }
}

.save-btn {
  background-color: #222;
  border-color: #222;
  height: 48px;
  padding: 0 24px;
  font-size: 16px;
  font-weight: 600;
  border-radius: 8px;
  min-width: 120px;

  &:hover {
    background-color: #000;
    border-color: #000;
  }
}
</style>
