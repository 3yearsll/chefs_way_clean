<template>
  <div class="ai-kitchen-assistant-page">
    <!-- 页面头部 -->
    <!-- 页面头部 -->
    <div class="page-header">
      <div class="header-title">
        <RobotOutlined />
        <h2>AI 烹饪助手</h2>
      </div>
      <p class="header-desc">
        专业的烹饪问题解答助手，为您提供实时的烹饪建议和技巧指导
      </p>
    </div>    <!-- 主体内容 -->
    <div class="page-content">
      <!-- Token余额栏 -->
      <TokenBalanceBar />

      <!-- 快速问题面板 -->
      <QuickQuestionsPanel />

      <!-- 聊天区域 -->
      <div class="chat-container">
        <a-card :bordered="false" class="chat-card">
          <!-- 消息列表 -->
          <MessageList />

          <!-- 输入框 -->
          <ChatInputBox />
        </a-card>
      </div>
    </div>

    <!-- 欢迎引导（首次使用） -->
    <a-modal
      v-model:open="showWelcomeModal"
      title="欢迎使用AI烹饪助手"
      :footer="null"
      width="600px"
      centered
    >
      <div class="welcome-content">
        <div class="welcome-icon">🎉</div>
        
        <div class="welcome-text">
          <h3>您好！我是AI烹饪助手</h3>
          <p>我可以帮您解答烹饪过程中的各种问题：</p>
          
          <div class="feature-list">
            <div class="feature-item">
              <span class="feature-icon">🔥</span>
              <span>火候控制：大火、中火、小火的使用时机</span>
            </div>
            <div class="feature-item">
              <span class="feature-icon">🥬</span>
              <span>食材处理：清洗、切配、腌制等操作方法</span>
            </div>
            <div class="feature-item">
              <span class="feature-icon">🔪</span>
              <span>刀工技巧：切丝、切片、切丁等刀法指导</span>
            </div>
            <div class="feature-item">
              <span class="feature-icon">🧂</span>
              <span>调味建议：调料用量比例和加入时机</span>
            </div>
          </div>

          <a-alert
            message="使用限制"
            description="每个会话最多可以提问5次，超出后会自动清空。您可以随时开启新会话继续提问。"
            type="info"
            show-icon
            style="margin-top: 16px"
          />
        </div>

        <div class="welcome-actions">
          <a-button 
            type="primary" 
            size="large"
            block
            @click="handleStartChat"
          >
            开始提问
          </a-button>
        </div>
      </div>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import { RobotOutlined } from '@ant-design/icons-vue'
import TokenBalanceBar from '@/components/ai/TokenBalanceBar.vue'
import QuickQuestionsPanel from '@/components/ai/QuickQuestionsPanel.vue'
import MessageList from '@/components/ai/MessageList.vue'
import ChatInputBox from '@/components/ai/ChatInputBox.vue'
import { useAiAssistantStore } from '@/stores/aiAssistantStore'

// Store
const aiStore = useAiAssistantStore()

// 状态
const showWelcomeModal = ref(false)

// 生命周期
onMounted(async () => {
  console.log('🚀 AI烹饪助手页面加载')
  
  // 获取Token余额
  await aiStore.fetchTokenBalance()
  
  // 检查是否首次使用（可以通过localStorage判断）
  const hasVisited = localStorage.getItem('ai_assistant_visited')
  if (!hasVisited) {
    showWelcomeModal.value = true
  }
})

onUnmounted(() => {
  console.log('👋 AI烹饪助手页面卸载')
  // 页面卸载时重置状态（清空消息记录）
  aiStore.reset()
})

// 方法
const handleStartChat = () => {
  showWelcomeModal.value = false
  localStorage.setItem('ai_assistant_visited', 'true')
}
</script>

<style lang="less" scoped>
.ai-kitchen-assistant-page {
  min-height: 100vh;
  background: linear-gradient(135deg, #f5f7fa 0%, #c3cfe2 100%);
  padding: 20px;

  @media (max-width: 768px) {
    padding: 12px;
  }
}

.page-header {
  max-width: 1200px;
  margin: 0 auto 20px;
  
  .header-content {
    background: white;
    padding: 24px;
    border-radius: 12px;
    box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);

    @media (max-width: 768px) {
      padding: 16px;
    }
  }

  .title-section {
    .page-title {
      margin: 0;
      display: flex;
      align-items: center;
      gap: 8px;
      font-size: 24px;
      font-weight: 600;
      color: #333;

      .title-icon {
        color: #f97316;
      }

      @media (max-width: 768px) {
        font-size: 20px;
      }
    }

    .page-subtitle {
      margin: 8px 0 0 0;
      font-size: 14px;
      color: #666;

      @media (max-width: 768px) {
        margin-top: 4px;
      }
    }
  }
}

.page-content {
  max-width: 1200px;
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.chat-container {
  flex: 1;

  .chat-card {
    height: calc(100vh - 400px);
    min-height: 500px;
    display: flex;
    flex-direction: column;
    border-radius: 12px;
    box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
    overflow: hidden;

    :deep(.ant-card-body) {
      flex: 1;
      display: flex;
      flex-direction: column;
      padding: 0;
      overflow: hidden;
    }

    @media (max-width: 768px) {
      height: calc(100vh - 350px);
      min-height: 400px;
    }
  }
}

// 欢迎Modal样式
.welcome-content {
  text-align: center;

  .welcome-icon {
    font-size: 64px;
    margin-bottom: 16px;
  }

  .welcome-text {
    h3 {
      font-size: 20px;
      font-weight: 600;
      margin-bottom: 12px;
      color: #333;
    }

    p {
      font-size: 14px;
      color: #666;
      margin-bottom: 16px;
    }
  }

  .feature-list {
    text-align: left;
    background: #f6f8fa;
    padding: 16px;
    border-radius: 8px;
    margin-bottom: 16px;
  }

  .feature-item {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 8px 0;
    font-size: 14px;
    color: #333;

    .feature-icon {
      font-size: 20px;
      flex-shrink: 0;
    }

    &:not(:last-child) {
      border-bottom: 1px solid #e8e8e8;
    }
  }

  .welcome-actions {
    margin-top: 24px;

    button {
      height: 44px;
      font-size: 16px;
      font-weight: 500;
      background: linear-gradient(135deg, #f97316 0%, #ea580c 100%);
      border: none;

      &:hover {
        background: linear-gradient(135deg, #ea580c 0%, #c2410c 100%);
      }
    }
  }
}
</style>
