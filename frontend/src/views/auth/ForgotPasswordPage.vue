<template>
  <div class="forgot-password-container">
    <div class="forgot-password-content">
      <!-- Logo和标题 -->
      <div class="forgot-password-header">
        <AppLogo size="large" variant="colored" text="知食煮意" :showText="true" />
        <h2 class="page-title">重置密码</h2>
        <p class="page-description">请输入您的邮箱地址，我们将发送验证码到您的邮箱</p>
      </div>

      <!-- 重置密码表单 -->
      <a-form
        ref="formRef"
        :model="formData"
        :rules="formRules"
        @finish="handleSubmit"
        class="forgot-password-form"
        layout="vertical"
      >
        <a-form-item name="email" label="邮箱">
          <a-input
            v-model:value="formData.email"
            size="large"
            placeholder="请输入注册时使用的邮箱"
            :disabled="codeSent"
          >
            <template #prefix>
              <MailOutlined class="input-icon" />
            </template>
          </a-input>
        </a-form-item>

        <!-- 发送验证码按钮 -->
        <a-form-item v-if="!codeSent">
          <a-button
            type="primary"
            size="large"
            block
            :loading="sendingCode"
            @click="handleSendCode"
            class="send-code-button"
          >
            发送验证码
          </a-button>
        </a-form-item>

        <!-- 验证码和密码输入（验证码发送后显示） -->
        <template v-if="codeSent">
          <a-form-item name="verificationCode" label="验证码">
            <a-input
              v-model:value="formData.verificationCode"
              size="large"
              placeholder="请输入6位验证码"
              maxlength="6"
            >
              <template #prefix>
                <SafetyOutlined class="input-icon" />
              </template>
              <template #suffix>
                <a-button
                  type="link"
                  size="small"
                  :disabled="countdown > 0"
                  @click="handleResendCode"
                >
                  {{ countdown > 0 ? `${countdown}秒后重发` : '重新发送' }}
                </a-button>
              </template>
            </a-input>
          </a-form-item>

          <a-form-item name="newPassword" label="新密码">
            <a-input-password
              v-model:value="formData.newPassword"
              size="large"
              placeholder="请输入新密码（6-15位数字字母）"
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
              placeholder="请再次输入新密码"
            >
              <template #prefix>
                <LockOutlined class="input-icon" />
              </template>
            </a-input-password>
          </a-form-item>

          <a-form-item>
            <a-button
              type="primary"
              html-type="submit"
              size="large"
              block
              :loading="loading"
              class="reset-button"
            >
              重置密码
            </a-button>
          </a-form-item>
        </template>

        <div class="back-link">
          <router-link to="/user/login" class="back-text">
            <ArrowLeftOutlined /> 返回登录
          </router-link>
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
import {
  MailOutlined,
  LockOutlined,
  SafetyOutlined,
  ArrowLeftOutlined,
} from '@ant-design/icons-vue'
import { AppLogo } from '@/components'
import { sendResetPasswordCodeUsingGet, resetPasswordUsingPost } from '@/api/userController'

interface ForgotPasswordForm {
  email: string
  verificationCode: string
  newPassword: string
  checkPassword: string
}

const router = useRouter()

// 表单引用
const formRef = ref<FormInstance>()

// 响应式状态
const loading = ref<boolean>(false)
const sendingCode = ref<boolean>(false)
const codeSent = ref<boolean>(false)
const countdown = ref<number>(0)
let countdownTimer: number | null = null

const formData = reactive<ForgotPasswordForm>({
  email: '',
  verificationCode: '',
  newPassword: '',
  checkPassword: '',
})

// 自定义验证规则：检查两次密码是否一致
const validateCheckPassword = async (_rule: Rule, value: string) => {
  if (value === '') {
    return Promise.reject('请再次输入密码')
  } else if (value !== formData.newPassword) {
    return Promise.reject('两次输入的密码不一致')
  } else {
    return Promise.resolve()
  }
}

// 表单验证规则
const formRules: Record<string, Rule[]> = {
  email: [
    { required: true, message: '请输入邮箱地址', trigger: 'blur' },
    { type: 'email', message: '请输入有效的邮箱地址', trigger: 'blur' },
  ],
  verificationCode: [
    { required: true, message: '请输入验证码', trigger: 'blur' },
    { len: 6, message: '验证码长度为6位', trigger: 'blur' },
  ],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 15, message: '密码长度为6-15个字符', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9]+$/, message: '密码只能包含数字和字母', trigger: 'blur' },
  ],
  checkPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    { validator: validateCheckPassword, trigger: 'blur' },
  ],
}

// 发送验证码
const handleSendCode = async () => {
  try {
    // 验证邮箱
    await formRef.value?.validateFields(['email'])

    sendingCode.value = true
    const res = await sendResetPasswordCodeUsingGet({ email: formData.email })

    if (res.data.code === 0 && res.data.data) {
      const result = res.data.data
      if (result.canSend) {
        message.success(result.message || '验证码已发送，请查收邮箱')
        codeSent.value = true
        startCountdown(60)
      } else {
        message.warning(result.message || '验证码发送失败')
        if (result.remainingSeconds) {
          startCountdown(result.remainingSeconds)
        }
      }
    } else {
      message.error(res.data.message || '验证码发送失败')
    }
  } catch (error: any) {
    if (error.errorFields) {
      // 表单验证错误
      return
    }
    console.error('发送验证码失败:', error)
    const errorMessage =
      error.response?.data?.message || error.message || '验证码发送失败，请稍后重试'
    message.error(errorMessage)
  } finally {
    sendingCode.value = false
  }
}

// 重新发送验证码
const handleResendCode = async () => {
  await handleSendCode()
}

// 倒计时
const startCountdown = (seconds: number) => {
  countdown.value = seconds
  if (countdownTimer) {
    clearInterval(countdownTimer)
  }
  countdownTimer = window.setInterval(() => {
    countdown.value--
    if (countdown.value <= 0) {
      clearInterval(countdownTimer!)
      countdownTimer = null
    }
  }, 1000)
}

// 提交表单
const handleSubmit = async (values: ForgotPasswordForm) => {
  loading.value = true

  try {
    const res = await resetPasswordUsingPost({
      email: values.email,
      newPassword: values.newPassword,
      checkPassword: values.checkPassword,
      verificationCode: values.verificationCode,
    })

    if (res.data.code === 0) {
      message.success('密码重置成功！')
      // 清理倒计时
      if (countdownTimer) {
        clearInterval(countdownTimer)
      }
      // 跳转到登录页
      await router.push('/user/login')
    } else {
      message.error(res.data.message || '密码重置失败')
    }
  } catch (error: any) {
    console.error('密码重置失败:', error)
    const errorMessage =
      error.response?.data?.message || error.message || '密码重置失败，请稍后重试'
    message.error(errorMessage)
  } finally {
    loading.value = false
  }
}
</script>

<style lang="less" scoped>
.forgot-password-container {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #fff8f0 0%, #ffe4d6 100%);
  padding: 24px;
}

.forgot-password-content {
  background: #fff;
  border-radius: 24px;
  padding: 48px;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.1);
  width: 100%;
  max-width: 420px;
}

.forgot-password-header {
  text-align: center;
  margin-bottom: 32px;

  .page-title {
    font-size: 24px;
    font-weight: 600;
    color: #1a1a1a;
    margin: 24px 0 8px;
  }

  .page-description {
    font-size: 14px;
    color: #666;
    margin: 0;
  }
}

.forgot-password-form {
  :deep(.ant-form-item-label > label) {
    font-weight: 500;
    color: #1a1a1a;
  }

  .input-icon {
    color: #999;
  }

  .send-code-button,
  .reset-button {
    height: 48px;
    font-size: 16px;
    font-weight: 500;
    border-radius: 12px;
    background: #ff7a00;
    border-color: #ff7a00;

    &:hover:not(:disabled) {
      background: rgba(255, 122, 0, 0.9);
      border-color: rgba(255, 122, 0, 0.9);
    }
  }

  :deep(.ant-input-suffix .ant-btn-link) {
    color: #ff7a00;
    padding: 0;
    font-size: 12px;

    &:hover:not(:disabled) {
      color: rgba(255, 122, 0, 0.9);
    }

    &:disabled {
      color: #999;
    }
  }
}

.back-link {
  text-align: center;
  margin-top: 24px;

  .back-text {
    color: #ff7a00;
    font-weight: 500;
    text-decoration: none;
    display: inline-flex;
    align-items: center;
    gap: 4px;

    &:hover {
      text-decoration: underline;
    }
  }
}

// 响应式适配
@media (max-width: 480px) {
  .forgot-password-content {
    padding: 32px 24px;
    border-radius: 16px;
  }
}
</style>
