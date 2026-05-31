<template>
  <div class="airbnb-profile-edit-layout">
    <a-layout>
      <!-- Global Header -->
      <GlobalHeader :hide-sider-toggle="true" back-to="/recipegallery" />
        
        <!-- Content Area -->
        <a-layout-content class="profile-edit-content">
          <a-spin :spinning="loading" tip="加载中...">
          <div class="page-container">
            <!-- Header Section -->
            <div class="header-section">
              <h1 class="page-title">我的个人资料</h1>
              <p class="page-subtitle">
                你的个人资料对知食煮意用户可见，可能在平台内多处显示，帮助建立用户社区的信任。
                <a href="#" class="learn-more">了解详情</a>
              </p>
            </div>

            <div class="content-wrapper">
              <!-- Left: Avatar -->
              <div class="avatar-section">
                <div class="avatar-container">
                  <img :src="displayAvatar" alt="Profile" class="avatar-image" />
                  <a-upload
                    name="file"
                    :show-upload-list="false"
                    :before-upload="beforeAvatarUpload"
                    :custom-request="handleAvatarUpload"
                    accept="image/jpeg,image/png,image/webp"
                  >
                    <button class="edit-avatar-btn" :disabled="avatarUploading">
                      <loading-outlined v-if="avatarUploading" />
                      <camera-outlined v-else />
                      {{ avatarUploading ? '上传中...' : '编辑' }}
                    </button>
                  </a-upload>
                </div>
              </div>

              <!-- Right: Form Grid -->
              <div class="form-section">
                <div class="info-grid">
                  <!-- User Name -->
                  <div class="info-item" @click="openModal('userName')">
                    <div class="item-icon"><user-outlined /></div>
                    <div class="item-content">
                      <div class="item-label">用户名</div>
                      <div class="item-value" :class="{ placeholder: !userData.userName }">
                        {{ userData.userName || '添加' }}
                      </div>
                    </div>
                  </div>

                  <!-- User Profile -->
                  <div class="info-item" @click="openModal('userProfile')">
                    <div class="item-icon"><profile-outlined /></div>
                    <div class="item-content">
                      <div class="item-label">个人简介</div>
                      <div class="item-value" :class="{ placeholder: !userData.userProfile }">
                        {{ userData.userProfile || '添加' }}
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            </div>

            <!-- Footer Action -->
            <div class="footer-action">
              <a-button type="primary" class="done-btn" :loading="saving" @click="handleDone">完成</a-button>
            </div>
          </div>
          </a-spin>
        </a-layout-content>
    </a-layout>

    <!-- Edit Modal -->
    <a-modal
      v-model:open="modalVisible"
      :footer="null"
      :closable="false"
      width="560px"
      class="airbnb-edit-modal"
      @cancel="closeModal"
      centered
    >
      <div class="modal-header">
        <button class="close-btn" @click="closeModal">
          <close-outlined />
        </button>
      </div>
      <div class="modal-content-body">
        <h2 class="modal-title">{{ currentConfig.title }}</h2>
        <p class="modal-desc">{{ currentConfig.desc }}</p>
        
        <div class="input-wrapper">
          <a-input 
            v-if="currentConfig.type === 'input'"
            v-model:value="currentValue" 
            :placeholder="currentConfig.placeholder"
            :maxlength="currentConfig.maxLength"
            size="large"
            class="airbnb-input"
          />
          <a-textarea
            v-else
            v-model:value="currentValue"
            :placeholder="currentConfig.placeholder"
            :maxlength="currentConfig.maxLength"
            :rows="4"
            class="airbnb-textarea"
          />
          <div class="char-count">
            还可输入 {{ (currentConfig.maxLength || 40) - (currentValue?.length || 0) }} 个字符
          </div>
        </div>
      </div>
      <div class="modal-footer-custom">
        <a-button type="primary" class="save-btn" @click="saveFieldLocally">保存</a-button>
      </div>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, reactive, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { 
  CameraOutlined,
  UserOutlined,
  ProfileOutlined,
  CloseOutlined,
  LoadingOutlined
} from '@ant-design/icons-vue';
import { useLoginUserStore } from '@/stores/userLoginStore';
import { updateMyUser } from '@/api/userController';
import { uploadUserAvatar } from '@/api/fileController';
import { message } from 'ant-design-vue';
import GlobalHeader from '@/components/common/GlobalHeader.vue';

const router = useRouter();
const loginUserStore = useLoginUserStore();

const loading = ref(false);
const saving = ref(false);
const avatarUploading = ref(false);

// Avatar state
const localAvatarUrl = ref<string | null>(null);
const newAvatarUrl = ref<string | null>(null);

const defaultAvatarUrl = 'https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?ixlib=rb-4.0.3&auto=format&fit=crop&w=200&q=80';

const userAvatar = computed(() => 
  loginUserStore.loginUser?.userAvatar || defaultAvatarUrl
);

// Display avatar: local preview > new uploaded > stored > default
const displayAvatar = computed(() => 
  localAvatarUrl.value || newAvatarUrl.value || userAvatar.value
);

// Modal State
const modalVisible = ref(false);
const currentField = ref('');
const currentValue = ref('');

const fieldConfigs: Record<string, any> = {
  userName: {
    title: '你的用户名是什么?',
    desc: '这是你在知食煮意平台上的显示名称。',
    placeholder: '用户名：',
    maxLength: 40,
    type: 'input'
  },
  userProfile: {
    title: '介绍一下你自己',
    desc: '写一段简短的自我介绍，让其他用户更了解你。（最多30个字）',
    placeholder: '个人简介：',
    maxLength: 30,
    type: 'textarea'
  }
};

const currentConfig = computed(() => fieldConfigs[currentField.value] || {});

// Original data from server (for comparison)
const originalData = reactive({
  userName: '',
  userProfile: ''
});

// User Data State (local edits)
const userData = reactive({
  userName: '',
  userProfile: ''
});

// Track which fields have been modified
const modifiedFields = reactive(new Set<string>());

// Initialize from store
const initUserData = () => {
  const user = loginUserStore.loginUser;
  if (user) {
    originalData.userName = user.userName || '';
    originalData.userProfile = user.userProfile || '';
    userData.userName = user.userName || '';
    userData.userProfile = user.userProfile || '';
  }
  modifiedFields.clear();
};

const openModal = (field: string) => {
  currentField.value = field;
  currentValue.value = userData[field as keyof typeof userData] || '';
  modalVisible.value = true;
};

const closeModal = () => {
  modalVisible.value = false;
};

const saveFieldLocally = () => {
  if (!currentField.value) return;
  
  const field = currentField.value as keyof typeof userData;
  const newValue = currentValue.value;
  const originalValue = originalData[field];
  
  // Update local state
  userData[field] = newValue;
  
  // Track if field has been modified from original
  if (newValue !== originalValue) {
    modifiedFields.add(field);
  } else {
    modifiedFields.delete(field);
  }
  
  closeModal();
};

const handleDone = async () => {
  // If no fields modified, just navigate back
  if (modifiedFields.size === 0) {
    router.push('/user/airbnb-profile');
    return;
  }
  
  saving.value = true;
  try {
    // Build update request with only modified fields
    const updateRequest: API.UserUpdateMyRequest = {};
    
    if (modifiedFields.has('userName')) {
      updateRequest.userName = userData.userName;
    }
    if (modifiedFields.has('userProfile')) {
      updateRequest.userProfile = userData.userProfile;
    }
    
    // Call API to update
    const res = await updateMyUser(updateRequest);
    
    if (res.data.code === 0) {
      message.success('保存成功');
      // Refresh user data in store
      await loginUserStore.fetchLoginUser();
      router.push('/user/airbnb-profile');
    } else {
      message.error(res.data.message || '保存失败');
    }
  } catch (error) {
    console.error('保存失败:', error);
    message.error('保存失败，请重试');
  } finally {
    saving.value = false;
  }
};

// Avatar upload functions
const beforeAvatarUpload = (file: File) => {
  const isImage = ['image/jpeg', 'image/png', 'image/webp'].includes(file.type);
  if (!isImage) {
    message.error('只能上传 JPG、PNG 或 WebP 格式的图片!');
    return false;
  }
  const isLt1M = file.size / 1024 / 1024 < 1;
  if (!isLt1M) {
    message.error('图片大小必须小于1MB!');
    return false;
  }
  return true;
};

const handleAvatarUpload = async ({ file }: { file: File }) => {
  avatarUploading.value = true;
  
  // Create local preview
  const reader = new FileReader();
  reader.onload = (e) => {
    localAvatarUrl.value = e.target?.result as string;
  };
  reader.readAsDataURL(file);
  
  try {
    const res = await uploadUserAvatar(file);
    
    if (res.data.code === 0 && res.data.data) {
      // Upload successful, save the URL and update user profile
      newAvatarUrl.value = res.data.data;
      localAvatarUrl.value = null; // Clear local preview, use server URL
      
      // Update user avatar in backend
      const updateRes = await updateMyUser({
        userAvatar: res.data.data
      });
      
      if (updateRes.data.code === 0) {
        message.success('头像上传成功');
        // Refresh user data in store
        await loginUserStore.fetchLoginUser();
      } else {
        message.error(updateRes.data.message || '头像更新失败');
      }
    } else {
      message.error(res.data.message || '头像上传失败');
      localAvatarUrl.value = null; // Clear local preview on failure
    }
  } catch (error: any) {
    console.error('头像上传失败:', error);
    message.error('头像上传失败: ' + (error.message || '未知错误'));
    localAvatarUrl.value = null; // Clear local preview on failure
  } finally {
    avatarUploading.value = false;
  }
};

onMounted(() => {
  initUserData();
});
</script>

<style scoped lang="less">
.airbnb-profile-edit-layout {
  min-height: 100vh;
  background-color: #fff;
}

.profile-edit-content {
  background-color: #fff;
  min-height: calc(100vh - 64px);
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif;
  color: #222;
}

.page-container {
  width: 100%;
  max-width: 1120px;
  margin: 0 auto;
  padding: 48px 80px;
}

.header-section {
  margin-bottom: 48px;
  
  .page-title {
    font-size: 32px;
    font-weight: 800;
    margin-bottom: 16px;
    color: #222;
  }

  .page-subtitle {
    font-size: 16px;
    color: #717171;
    line-height: 1.5;
    max-width: 600px;

    .learn-more {
      color: #222;
      text-decoration: underline;
      font-weight: 600;
      margin-left: 4px;
    }
  }
}

.content-wrapper {
  display: flex;
  gap: 64px;
  margin-bottom: 48px;
}

/* Avatar Section */
.avatar-section {
  flex: 0 0 240px;
}

.avatar-container {
  position: relative;
  width: 240px;
  height: 240px;
  
  .avatar-image {
    width: 100%;
    height: 100%;
    border-radius: 50%;
    object-fit: cover;
  }

  .edit-avatar-btn {
    position: absolute;
    bottom: 16px;
    left: 50%;
    transform: translateX(-50%);
    background: #fff;
    border: 1px solid #dddddd;
    border-radius: 20px;
    padding: 6px 16px;
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 14px;
    font-weight: 600;
    color: #222;
    cursor: pointer;
    box-shadow: 0 2px 4px rgba(0,0,0,0.08);
    transition: transform 0.1s, box-shadow 0.1s;

    &:hover {
      transform: translateX(-50%) scale(1.02);
      box-shadow: 0 4px 8px rgba(0,0,0,0.12);
    }
  }
}

/* Form Grid */
.form-section {
  flex: 1;
}

.info-grid {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.info-item {
  display: flex;
  align-items: flex-start;
  gap: 16px;
  padding: 8px 0;
  border-bottom: 1px solid transparent;
  transition: border-color 0.2s;

  &:hover {
    border-bottom-color: #dddddd;
    cursor: pointer;
  }
}

.item-icon {
  font-size: 24px;
  color: #222;
  margin-top: 2px;
}

.item-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.item-label {
  font-size: 16px;
  font-weight: 600;
  color: #222;
}

.item-value {
  font-size: 14px;
  color: #717171;
  display: flex;
  align-items: center;
  gap: 8px;

  &.placeholder {
    color: #717171;
  }

  .arrow-icon {
    font-size: 12px;
  }
}

/* Footer */
.footer-action {
  display: flex;
  justify-content: flex-end;
  padding-top: 24px;
  border-top: 1px solid #dddddd;
}

.done-btn {
  background-color: #222;
  border-color: #222;
  height: 48px;
  padding: 0 24px;
  font-size: 16px;
  font-weight: 600;
  border-radius: 8px;

  &:hover {
    background-color: #000;
    border-color: #000;
  }
}

/* Responsive */
@media (max-width: 768px) {
  .page-container {
    padding: 24px;
  }

  .content-wrapper {
    flex-direction: column;
    align-items: center;
    gap: 32px;
  }

  .info-grid {
    flex-direction: column;
  }

  .avatar-section {
    flex: 0 0 auto;
  }
}

/* Modal Styles */
:deep(.airbnb-edit-modal) {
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
  font-size: 26px;
  font-weight: 800;
  margin-bottom: 16px;
  color: #222;
  line-height: 1.125;
}

.modal-desc {
  font-size: 16px;
  color: #717171;
  margin-bottom: 32px;
  line-height: 1.5;
}

.input-wrapper {
  margin-bottom: 16px;
}

.airbnb-input {
  border-radius: 8px;
  padding: 12px 16px;
  font-size: 16px;
  border-color: #b0b0b0;
  
  &:hover, &:focus {
    border-color: #222;
    box-shadow: none;
  }
}

.airbnb-textarea {
  border-radius: 8px;
  padding: 12px 16px;
  font-size: 16px;
  border-color: #b0b0b0;
  resize: none;
  
  &:hover, &:focus {
    border-color: #222;
    box-shadow: none;
  }
}

.char-count {
  text-align: right;
  font-size: 12px;
  color: #717171;
  margin-top: 8px;
  font-weight: 600;
}

.modal-footer-custom {
  padding: 16px 24px;
  border-top: 1px solid #dddddd;
  display: flex;
  justify-content: flex-end;
}

.save-btn {
  background-color: #222;
  border-color: #222;
  height: 48px;
  padding: 0 24px;
  font-size: 16px;
  font-weight: 600;
  border-radius: 8px;
  min-width: 100px;

  &:hover {
    background-color: #000;
    border-color: #000;
  }
}
</style>
