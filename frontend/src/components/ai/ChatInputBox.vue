<template>
  <div class="chat-input-box">
    <a-card size="small" class="input-card" :bordered="false">
      <!-- 输入区域 -->
      <div class="input-wrapper">
        <a-textarea
          v-model:value="inputMessage"
          :placeholder="placeholder"
          :disabled="!canInput"
          :maxlength="500"
          :auto-size="{ minRows: 2, maxRows: 4 }"
          @pressEnter="handlePressEnter"
          class="message-input"
        />
        
        <!-- 字符计数 -->
        <div class="char-count" :class="{ 'count-warning': charCount > 450 }">
          {{ charCount }}/500
        </div>
      </div>

      <!-- 操作区域 -->
      <div class="input-actions">
        <!-- 发送按钮 -->
        <a-button
          type="primary"
          size="large"
          :loading="isLoading"
          :disabled="!canSend"
          @click="handleSend"
          class="send-btn"
        >
          <span><SendOutlined />
          {{ isLoading ? '发送中' : '发送' }}
          </span>
        </a-button>
      </div>

      <!-- 提示信息 -->
      <div class="input-tips">
        <div class="tip-item">
          <span class="tip-icon">💡</span>
          <span>按 Enter 换行，Ctrl+Enter 发送</span>
        </div>
        <div v-if="!canAskMore" class="tip-item warning">
          <span class="tip-icon">⚠️</span>
          <span>已达本轮对话上限（5次），请开启新会话</span>
        </div>
        <div v-else-if="!hasEnoughTokens" class="tip-item warning">
          <span class="tip-icon">⚠️</span>
          <span>Token余额不足，请联系管理员充值</span>
        </div>
      </div>
    </a-card>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { SendOutlined } from '@ant-design/icons-vue'
import { useAiAssistantStore } from '@/stores/aiAssistantStore'

// Store
const aiStore = useAiAssistantStore()

// 状态
const inputMessage = ref('')

// 计算属性
const isLoading = computed(() => aiStore.isLoading)
const canAskMore = computed(() => aiStore.canAskMore)
const hasEnoughTokens = computed(() => aiStore.hasEnoughTokens)

const charCount = computed(() => inputMessage.value.length)

const canInput = computed(() => {
  return !isLoading.value && canAskMore.value && hasEnoughTokens.value
})

const canSend = computed(() => {
  return canInput.value && inputMessage.value.trim().length > 0
})

const placeholder = computed(() => {
  if (!canAskMore.value) {
    return '已达对话上限，请开启新会话...'
  }
  if (!hasEnoughTokens.value) {
    return 'Token余额不足，无法继续对话...'
  }
  return '输入你的烹饪问题... (Ctrl+Enter 发送)'
})

// 方法
const handleSend = async () => {
  if (!canSend.value) return

  const messageText = inputMessage.value.trim()

  // 清空输入框
  inputMessage.value = ''

  // 发送消息
  const success = await aiStore.sendMessage(messageText)

  // 如果发送失败，恢复输入内容
  if (!success) {
    inputMessage.value = messageText
  }
}

const handlePressEnter = (e: KeyboardEvent) => {
  // Ctrl+Enter 或 Command+Enter 发送
  if (e.ctrlKey || e.metaKey) {
    e.preventDefault()
    handleSend()
  }
  // 普通 Enter 换行（默认行为）
}
</script>

<style lang="less" scoped>
.chat-input-box {
  width: 95%;
  margin: 0 auto;
  
  .input-card {
    border-radius: 8px;
    box-shadow: none;

    :deep(.ant-card-body) {
      padding: 12px;
    }
  }

  .input-wrapper {
    position: relative;
    margin-bottom: 12px;
  }

  .message-input {
    font-size: 14px;
    border-radius: 6px;
    
    &:focus {
      border-color: #f97316;
      box-shadow: 0 0 0 2px rgba(249, 115, 22, 0.1);
    }

    &:disabled {
      background: #f5f5f5;
      cursor: not-allowed;
    }
  }

  .char-count {
    position: absolute;
    right: 8px;
    bottom: 8px;
    font-size: 12px;
    color: #999;
    background: rgba(255, 255, 255, 0.9);
    padding: 2px 6px;
    border-radius: 3px;

    &.count-warning {
      color: #ff4d4f;
      font-weight: 500;
    }
  }

  .input-actions {
    display: flex;
    justify-content: flex-end;
    align-items: center;
    margin-bottom: 8px;
  }

  .send-btn {
    min-width: 120px;
    height: 40px;
    border-radius: 6px;
    font-weight: 500;
    background: linear-gradient(135deg, #f97316 0%, #ea580c 100%);
    border: none;

    &:hover:not(:disabled) {
      background: linear-gradient(135deg, #ea580c 0%, #c2410c 100%);
      transform: translateY(-1px);
      box-shadow: 0 4px 12px rgba(249, 115, 22, 0.3);
    }

    &:disabled {
      background: #d9d9d9;
      color: #fff;
      cursor: not-allowed;
    }

    @media (max-width: 768px) {
      width: 100%;
    }
  }

  .input-tips {
    display: flex;
    flex-wrap: wrap;
    gap: 12px;
    padding-top: 8px;
    border-top: 1px solid #f0f0f0;
  }

  .tip-item {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 12px;
    color: #666;

    .tip-icon {
      font-size: 14px;
    }

    &.warning {
      color: #ff4d4f;
      font-weight: 500;
    }
  }
}
</style>
