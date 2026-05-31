<template>
  <div class="register-container">
    <div class="register-content">
      <!-- Logo和标题 -->
      <div class="register-header">
        <AppLogo size="large" variant="colored" text="知食煮意" :showText="true" />
        <p class="register-subtitle">创建您的账号</p>
      </div>

      <!-- 注册表单 -->
      <a-form
        ref="formRef"
        :model="formData"
        :rules="formRules"
        @finish="handleSubmit"
        @finish-failed="handleSubmitFailed"
        class="register-form"
        layout="vertical"
      >
        <a-form-item name="userAccount" label="邮箱">
          <a-input
            v-model:value="formData.userAccount"
            size="large"
            placeholder="请输入邮箱地址"
            autocomplete="email"
          >
            <template #prefix>
              <MailOutlined class="input-icon" />
            </template>
          </a-input>
        </a-form-item>

        <a-form-item name="userName" label="用户名">
          <a-input
            v-model:value="formData.userName"
            size="large"
            placeholder="请输入用户名"
            autocomplete="username"
          >
            <template #prefix>
              <UserOutlined class="input-icon" />
            </template>
          </a-input>
        </a-form-item>

        <a-form-item name="userPassword" label="密码">
          <a-input-password
            v-model:value="formData.userPassword"
            size="large"
            placeholder="请输入密码(6-15位)"
            autocomplete="new-password"
          >
            <template #prefix>
              <LockOutlined class="input-icon" />
            </template>
          </a-input-password>
        </a-form-item>

        <a-form-item name="checkPassword" label="确认密码">
          <a-input-password
            v-model:value="formData.checkPassword"
            size="large"
            placeholder="请再次输入密码"
            autocomplete="new-password"
          >
            <template #prefix>
              <LockOutlined class="input-icon" />
            </template>
          </a-input-password>
        </a-form-item>

        <a-form-item name="verificationCode" label="验证码">
          <div class="verification-input">
            <a-input
              v-model:value="formData.verificationCode"
              size="large"
              placeholder="请输入6位数字验证码"
              style="flex: 1"
            >
              <template #prefix>
                <SafetyOutlined class="input-icon" />
              </template>
            </a-input>
            <a-button
              size="large"
              class="send-code-btn"
              :disabled="codeCountdown > 0"
              :loading="sendingCode"
              @click="handleSendCode"
            >
              {{ codeCountdown > 0 ? `${codeCountdown}秒后重发` : '获取验证码' }}
            </a-button>
          </div>
        </a-form-item>

        <a-form-item>
          <a-button
            type="primary"
            html-type="submit"
            size="large"
            block
            :loading="loading"
            class="register-button"
          >
            注册
          </a-button>
        </a-form-item>

        <div class="login-link">
          <span>已有账号?</span>
          <router-link to="/user/login" class="login-text"> 立即登录 </router-link>
        </div>
      </a-form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import type { FormInstance, Rule } from 'ant-design-vue/es/form'
import { MailOutlined, LockOutlined, UserOutlined, SafetyOutlined } from '@ant-design/icons-vue'
import { userRegister, sendVerificationCode } from '@/api/userController'
import { AppLogo } from '@/components'

/**
 * 注册页面组件
 */

interface RegisterForm {
  userAccount: string
  userName: string
  userPassword: string
  checkPassword: string
  verificationCode: string
}

const router = useRouter()

// 表单引用
const formRef = ref<FormInstance>()

// 响应式状态
const loading = ref<boolean>(false)
const sendingCode = ref<boolean>(false)
const codeCountdown = ref<number>(0) // 存储生成的验证码

const formData = reactive<RegisterForm>({
  userAccount: '',
  userName: '',
  userPassword: '',
  checkPassword: '',
  verificationCode: '',
})

// 自定义密码确认验证器
const validatePasswordConfirm = async (_rule: any, value: string) => {
  if (!value) {
    return Promise.reject('请再次输入密码')
  }
  if (value !== formData.userPassword) {
    return Promise.reject('两次输入的密码不一致')
  }
  return Promise.resolve()
}

// 自定义验证码验证器
const validateVerificationCode = async (_rule: any, value: string) => {
  if (!value) {
    return Promise.reject('请输入验证码')
  }
  if (!/^\d{6}$/.test(value)) {
    return Promise.reject('验证码必须为6位数字')
  }
  return Promise.resolve()
}

// 表单验证规则
const formRules: Record<string, Rule[]> = {
  userAccount: [
    { required: true, message: '请输入邮箱地址', trigger: 'blur' },
    { type: 'email', message: '请输入有效的邮箱地址', trigger: 'blur' },
  ],
  userName: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 2, max: 20, message: '用户名长度为2-20个字符', trigger: 'blur' },
  ],
  userPassword: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 15, message: '密码长度为6-15个字符', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9]+$/, message: '密码只能包含数字和字母', trigger: 'blur' },
  ],
  checkPassword: [
    { required: true, validator: validatePasswordConfirm, trigger: 'blur' },
  ],
  verificationCode: [
    { required: true, validator: validateVerificationCode, trigger: 'blur' },
  ],
}

// 发送验证码
const handleSendCode = async () => {
  // 先验证邮箱
  try {
    await formRef.value?.validateFields(['userAccount'])
  } catch (error) {
    return
  }

  sendingCode.value = true

  try {
    const res = await sendVerificationCode({ email: formData.userAccount })
    
    if (res.data.code === 0 && res.data.data) {
      const result = res.data.data

      if (result.emailExists) {
        message.warning(result.message || '该邮箱已注册，请直接登录或找回密码')
        return
      }

      if (!result.canSend) {
        message.warning(result.message || '发送过于频繁，请稍后再试')

        if (typeof result.remainingSeconds === 'number' && result.remainingSeconds > 0) {
          codeCountdown.value = Math.floor(result.remainingSeconds)
          const timer = setInterval(() => {
            codeCountdown.value--
            if (codeCountdown.value <= 0) {
              clearInterval(timer)
            }
          }, 1000)
        }

        return
      }

      message.success(result.message || '验证码已发送到您的邮箱，请查收')
      
      // 开始倒计时
      codeCountdown.value = 60
      const timer = setInterval(() => {
        codeCountdown.value--
        if (codeCountdown.value <= 0) {
          clearInterval(timer)
        }
      }, 1000)
    } else {
      message.error(res.data.message || '验证码发送失败')
    }
  } catch (error: any) {
    console.error('发送验证码失败:', error)
    const errorMessage = error.response?.data?.message || error.message || '验证码发送失败，请检查网络连接'
    message.error(errorMessage)
  } finally {
    sendingCode.value = false
  }
}

// 事件处理器
const handleSubmit = async (values: RegisterForm) => {
  loading.value = true

  try {
    const res = await userRegister({
      userAccount: values.userAccount,
      userPassword: values.userPassword,
      checkPassword: values.checkPassword,
      verificationCode: values.verificationCode,
    })

    if (res.data.code === 0) {
      message.success('注册成功！即将跳转到登录页面...')

      // 延迟跳转到登录页面
      setTimeout(() => {
        router.push({
          path: '/user/login',
          query: { from: 'register' }
        })
      }, 1500)
    } else {
      message.error(res.data.message || '注册失败')
    }
  } catch (error: any) {
    console.error('注册失败:', error)
    const errorMessage =
      error.response?.data?.message || error.message || '注册失败，请检查网络连接'
    message.error(errorMessage)
  } finally {
    loading.value = false
  }
}

const handleSubmitFailed = (errorInfo: any) => {
  console.log('表单验证失败:', errorInfo)
  message.error('请检查表单填写')
}
</script>

<style lang="less" scoped>
.register-container {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #fff8f0 0%, #ffe4d6 100%);
  padding: 24px;
}

.register-content {
  background: #fff;
  border-radius: 24px;
  padding: 48px;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.1);
  width: 100%;
  max-width: 480px;
}

.register-header {
  text-align: center;
  margin-bottom: 32px;

  .register-subtitle {
    margin-top: 12px;
    margin-bottom: 0;
    color: #666;
    font-size: 16px;
  }
}

.register-form {
  :deep(.ant-form-item-label > label) {
    font-weight: 500;
    color: #1a1a1a;
  }

  .input-icon {
    color: #999;
  }

  .verification-input {
    display: flex;
    gap: 12px;

    .send-code-btn {
      border-radius: 8px;
      border-color: #ff7a00;
      color: #ff7a00;
      white-space: nowrap;
      min-width: 120px;

      &:hover:not(:disabled) {
        background: #fff5ec;
        border-color: #ff7a00;
        color: #ff7a00;
      }

      &:disabled {
        border-color: #d9d9d9;
        color: #00000040;
      }
    }
  }

  .code-display {
    margin-top: 8px;
    padding: 8px 12px;
    background: #fff5ec;
    border-radius: 8px;
    color: #666;
    font-size: 14px;

    .code-text {
      font-size: 20px;
      font-weight: 600;
      color: #ff7a00;
      letter-spacing: 4px;
      margin-left: 8px;
    }
  }

  .register-button {
    height: 48px;
    font-size: 16px;
    font-weight: 500;
    border-radius: 12px;
    background: #ff7a00;
    border-color: #ff7a00;
    margin-top: 8px;

    &:hover {
      background: rgba(255, 122, 0, 0.9);
      border-color: rgba(255, 122, 0, 0.9);
    }
  }
}

.login-link {
  text-align: center;
  margin-top: 24px;
  color: #666;

  .login-text {
    color: #ff7a00;
    font-weight: 500;
    margin-left: 8px;
    text-decoration: none;

    &:hover {
      text-decoration: underline;
    }
  }
}

// 响应式适配
@media (max-width: 480px) {
  .register-content {
    padding: 32px 24px;
    border-radius: 16px;
  }

  .verification-input {
    flex-direction: column;
    gap: 8px !important;

    .send-code-btn {
      width: 100% !important;
    }
  }
}
</style>
