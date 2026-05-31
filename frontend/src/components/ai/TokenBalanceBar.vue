<template>
  <div class="token-balance-bar">
    <a-card :loading="tokenLoading" size="small" class="balance-card">
      <div class="balance-content">
        <!-- 左侧：Token余额信息 -->
        <div class="balance-info">
          <div class="balance-item">
            <div class="item-label">
              <DollarOutlined />
              <span>Token余额:</span>
            </div>
            <span class="value" :class="getTokenClass()">
              {{ formatNumber(tokenBalance?.availableTokens) }}
            </span>
          </div>
          
          <a-divider type="vertical" />
          
          <div class="balance-item">
            <div class="item-label">
              <BarChartOutlined />
              <span>今日已用:</span>
            </div>
            <span class="value">{{ formatNumber(tokenBalance?.todayUsed) }}</span>
          </div>
          
          <a-divider type="vertical" />
          
          <div class="balance-item">
            <div class="item-label">
              <MessageOutlined />
              <span>剩余提问:</span>
            </div>
            <a-tag :color="getRemainingColor()">
              {{ remainingMessages }}/5
            </a-tag>
          </div>
        </div>

        <!-- 右侧：操作按钮 -->
        <div class="balance-actions">
          <a-button 
            size="small" 
            @click="handleRefresh"
            :loading="tokenLoading"
          >
            <span><ReloadOutlined />
            刷新
            </span>
          </a-button>
          
          <a-button 
            size="small" 
            danger
            @click="handleClearConversation"
            :disabled="isNewConversation"
          >
            <span><DeleteOutlined />
            清空会话
            </span>
          </a-button>
          
          <a-button 
            size="small" 
            type="primary"
            @click="handleNewConversation"
          >
            <span><PlusOutlined />
            新会话
            </span>
          </a-button>
        </div>
      </div>

      <!-- Token不足警告 -->
      <a-alert
        v-if="tokenBalance && (tokenBalance.availableTokens || 0) < 100"
        message="Token余额不足"
        description="您的Token余额较低，可能无法继续对话，请联系管理员充值"
        type="warning"
        show-icon
        closable
        class="token-warning-alert"
      />
    </a-card>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { Modal, message } from 'ant-design-vue'
import { 
  ReloadOutlined, 
  DeleteOutlined, 
  PlusOutlined,
  DollarOutlined,
  BarChartOutlined,
  MessageOutlined
} from '@ant-design/icons-vue'
import { useAiAssistantStore } from '@/stores/aiAssistantStore'

// Store
const aiStore = useAiAssistantStore()

// 计算属性
const tokenBalance = computed(() => aiStore.tokenBalance)
const tokenLoading = computed(() => aiStore.tokenLoading)
const remainingMessages = computed(() => aiStore.remainingMessages)
const isNewConversation = computed(() => aiStore.isNewConversation)

// 方法
const formatNumber = (num: number | undefined): string => {
  if (num === undefined || num === null) return '-'
  return num.toLocaleString()
}

const getTokenClass = (): string => {
  const tokens = tokenBalance.value?.availableTokens || 0
  if (tokens >= 1000) return 'token-sufficient'
  if (tokens >= 100) return 'token-warning'
  return 'token-danger'
}

const getRemainingColor = (): string => {
  if (remainingMessages.value >= 4) return 'success'
  if (remainingMessages.value >= 2) return 'warning'
  return 'error'
}

// 事件处理
const handleRefresh = async () => {
  await aiStore.fetchTokenBalance()
  message.success('已刷新Token余额')
}

const handleClearConversation = () => {
  Modal.confirm({
    title: '确认清空会话？',
    content: '清空后将删除当前所有对话记录，但剩余提问次数会重置为5次',
    okText: '确认清空',
    okType: 'danger',
    cancelText: '取消',
    onOk: async () => {
      await aiStore.clearConversation()
    },
  })
}

const handleNewConversation = () => {
  if (!isNewConversation.value) {
    Modal.confirm({
      title: '确认开启新会话？',
      content: '开启新会话后，当前对话记录将被清除（但不会调用后端清空接口）',
      okText: '确认开启',
      okType: 'primary',
      cancelText: '取消',
      onOk: () => {
        aiStore.startNewConversation()
      },
    })
  } else {
    message.info('已经是新会话了')
  }
}
</script>

<style lang="less" scoped>
.token-balance-bar {
  margin-bottom: 16px;

  .balance-card {
    border-radius: 8px;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);

    :deep(.ant-card-body) {
      padding: 12px 16px;
    }
  }

  .balance-content {
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: 16px;

    @media (max-width: 768px) {
      flex-direction: column;
      align-items: stretch;
      gap: 12px;
    }
  }

  .balance-info {
    display: flex;
    align-items: center;
    gap: 12px;
    flex-wrap: wrap;

    @media (max-width: 768px) {
      justify-content: space-between;
    }
  }

  .balance-item {
    display: flex;
    align-items: center;
    gap: 8px;

    .item-label {
      display: flex;
      align-items: center;
      gap: 6px;
      font-size: 14px;
      color: #666;

      .anticon {
        font-size: 16px;
        color: #f97316;
      }
    }

    .value {
      font-size: 16px;
      font-weight: 600;
      
      &.token-sufficient {
        color: #52c41a;
      }
      
      &.token-warning {
        color: #f5222d;
        font-weight: 700;
      }
      
      &.token-danger {
        color: #f5222d;
      }
    }
  }

  .balance-actions {
    display: flex;
    gap: 8px;

    @media (max-width: 768px) {
      width: 100%;
      
      button {
        flex: 1;
      }
    }
  }

  .token-warning-alert {
    margin-top: 12px;
  }
}
</style>
