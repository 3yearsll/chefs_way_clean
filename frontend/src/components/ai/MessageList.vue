<template>
  <div class="message-list" ref="messageListRef">
    <!-- 空状态 -->
          <!-- 空状态 -->
      <a-empty
        v-if="messages.length === 0 && !isLoading"
        description="还没有对话记录"
        class="empty-state"
      >
        <template #image>
          <div class="empty-icon">
            <MessageOutlined />
          </div>
        </template>
      </a-empty>

    <!-- 消息列表 -->
    <div v-else class="message-list-container">
      <ChatMessageItem 
        v-for="message in messages" 
        :key="message.id" 
        :message="message" 
      />
      
      <!-- 加载中提示 -->
      <div v-if="isLoading" class="loading-message">
        <div class="loading-wrapper">
          <div class="avatar">
            <RobotOutlined class="avatar-icon loading" />
          </div>
          <div class="loading-bubble">
            <div class="typing-indicator">
              <span></span>
              <span></span>
              <span></span>
            </div>
            <span class="loading-text">AI正在思考中...</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch, nextTick } from 'vue'
import { MessageOutlined, RobotOutlined } from '@ant-design/icons-vue'
import ChatMessageItem from './ChatMessageItem.vue'
import { useAiAssistantStore } from '@/stores/aiAssistantStore'

// Store
const aiStore = useAiAssistantStore()

// Refs
const messageListRef = ref<HTMLElement>()

// 计算属性
const messages = computed(() => aiStore.messages)
const isLoading = computed(() => aiStore.isLoading)

// 方法
const scrollToBottom = () => {
  nextTick(() => {
    if (messageListRef.value) {
      const container = messageListRef.value.querySelector('.message-list-container')
      if (container) {
        container.scrollTo({
          top: container.scrollHeight,
          behavior: 'smooth'
        })
      }
    }
  })
}

// 监听消息变化，自动滚动到底部
watch(messages, () => {
  scrollToBottom()
}, { deep: true })

watch(isLoading, (newVal) => {
  if (newVal) {
    scrollToBottom()
  }
})
</script>

<style lang="less" scoped>
.message-list {
  flex: 1;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.empty-state {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  padding: 40px 20px;
  
  .empty-icon {
    display: flex;
    align-items: center;
    justify-content: center;
    margin-bottom: 16px;
    
    .anticon {
      font-size: 64px;
      color: #d9d9d9;
    }
  }

  :deep(.ant-empty-description) {
    color: #999;
    font-size: 16px;
  }
}

.message-list-container {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
  
  // 美化滚动条
  &::-webkit-scrollbar {
    width: 6px;
  }
  
  &::-webkit-scrollbar-track {
    background: #f1f1f1;
    border-radius: 3px;
  }
  
  &::-webkit-scrollbar-thumb {
    background: #ccc;
    border-radius: 3px;
    
    &:hover {
      background: #999;
    }
  }

  @media (max-width: 768px) {
    padding: 12px;
  }
}

.loading-message {
  margin-bottom: 16px;
  animation: messageSlideIn 0.3s ease-out;
}

.loading-wrapper {
  display: flex;
  gap: 12px;
  max-width: 80%;
  
  .avatar {
    flex-shrink: 0;
    width: 40px;
    height: 40px;
    display: flex;
    align-items: center;
    justify-content: center;
    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
    border-radius: 50%;
    
    .avatar-icon {
      font-size: 20px;
      color: white;
      
      &.loading {
        animation: avatarPulse 1.5s ease-in-out infinite;
      }
    }
  }
  
  .loading-bubble {
    padding: 12px 16px;
    background: #f5f5f5;
    border-radius: 12px;
    border-bottom-left-radius: 4px;
    display: flex;
    align-items: center;
    gap: 12px;
  }
}

.typing-indicator {
  display: flex;
  gap: 4px;
  
  span {
    width: 8px;
    height: 8px;
    background: #999;
    border-radius: 50%;
    animation: typingBounce 1.4s infinite;
    
    &:nth-child(2) {
      animation-delay: 0.2s;
    }
    
    &:nth-child(3) {
      animation-delay: 0.4s;
    }
  }
}

.loading-text {
  color: #666;
  font-size: 14px;
}

@keyframes messageSlideIn {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes avatarPulse {
  0%, 100% {
    transform: scale(1);
    opacity: 1;
  }
  50% {
    transform: scale(1.1);
    opacity: 0.8;
  }
}

@keyframes typingBounce {
  0%, 60%, 100% {
    transform: translateY(0);
  }
  30% {
    transform: translateY(-10px);
  }
}
</style>
