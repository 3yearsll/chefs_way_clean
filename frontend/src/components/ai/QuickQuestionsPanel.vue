<template>
  <div class="quick-questions-panel">
    <a-card size="small" class="questions-card">
      <template #title>
        <div class="card-title">
          <BulbOutlined class="title-icon" />
          <span>快速提问</span>
          <a-button 
            type="text" 
            size="small" 
            @click="toggleExpand"
            class="expand-btn"
          >
          <div>
            {{ isExpanded ? '收起' : '展开' }}
            <UpOutlined v-if="isExpanded" />
            <DownOutlined v-else />
            </div>
          </a-button>
        </div>
      </template>

      <div v-show="isExpanded" class="questions-content">
        <div class="questions-grid">
          <a-button
            v-for="(item, index) in quickQuestions"
            :key="index"
            size="small"
            @click="handleQuestionClick(item.question)"
            :disabled="!canAskMore"
            class="question-btn"
          >
            <component :is="item.icon" class="btn-icon" />
            <span class="btn-label">{{ item.label }}</span>
          </a-button>
        </div>
        
        <div class="panel-tip">
          <InfoCircleOutlined />
          <span>点击快速发送问题，节省输入时间</span>
        </div>
      </div>
    </a-card>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, h } from 'vue'
import { 
  UpOutlined, 
  DownOutlined, 
  InfoCircleOutlined,
  FireOutlined,
  ExperimentOutlined,
  ThunderboltOutlined,
  ClockCircleOutlined,
  ScissorOutlined,
  RocketOutlined,
  ShopOutlined,
  CoffeeOutlined
} from '@ant-design/icons-vue'
import { useAiAssistantStore } from '@/stores/aiAssistantStore'

// Store
const aiStore = useAiAssistantStore()

// 状态
const isExpanded = ref(true)

// 计算属性
const canAskMore = computed(() => aiStore.canAskMore)

// 快速问题列表
const quickQuestions = [
  { icon: FireOutlined, label: '炒菜火候', question: '炒青菜用什么火候？需要注意什么？' },
  { icon: ExperimentOutlined, label: '腌制方法', question: '鸡胸肉怎么腌制？需要腌制多久？' },
  { icon: ThunderboltOutlined, label: '判断油温', question: '如何判断油温是否合适？有什么技巧？' },
  { icon: ClockCircleOutlined, label: '蒸制时间', question: '蒸鱼需要多长时间？如何判断熟了？' },
  { icon: ScissorOutlined, label: '刀工技巧', question: '如何切出均匀的肉丝？有什么窍门？' },
  { icon: RocketOutlined, label: '调味比例', question: '炒菜时盐和糖的比例是多少？' },
  { icon: ShopOutlined, label: '食材处理', question: '青菜怎么洗干净？需要焯水吗？' },
  { icon: CoffeeOutlined, label: '煎炸技巧', question: '煎鸡蛋怎么煎得好看又好吃？' },
]

// 方法
const toggleExpand = () => {
  isExpanded.value = !isExpanded.value
}

const handleQuestionClick = async (question: string) => {
  if (!canAskMore.value) return
  
  // 调用store发送消息
  await aiStore.sendMessage(question)
  
  // 发送后收起面板（可选）
  // isExpanded.value = false
}
</script>

<style lang="less" scoped>
.quick-questions-panel {
  .questions-card {
    border-radius: 8px;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);

    :deep(.ant-card-head) {
      padding: 8px 12px;
      min-height: auto;
      border-bottom: 1px solid #f0f0f0;
    }

    :deep(.ant-card-body) {
      padding: 12px;
    }
  }

    .header-title {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 15px;
    font-weight: 500;
    color: #262626;

    .anticon {
      color: #f97316;
      font-size: 18px;
    }
  }

  .questions-content {
    animation: expandAnimation 0.3s ease-out;
  }

  .questions-grid {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(160px, 1fr));
    gap: 8px;
    margin-bottom: 12px;

    @media (max-width: 768px) {
      grid-template-columns: repeat(2, 1fr);
    }

    @media (max-width: 480px) {
      grid-template-columns: 1fr;
    }
  }

  .question-btn {
    display: flex;
    align-items: center;
    gap: 6px;
    padding: 8px 12px;
    height: auto;
    border: 1px solid #d9d9d9;
    border-radius: 6px;
    transition: all 0.2s;

    &:not(:disabled):hover {
      border-color: #f97316;
      color: #f97316;
      transform: translateY(-2px);
      box-shadow: 0 2px 8px rgba(249, 115, 22, 0.2);
    }

    &:disabled {
      opacity: 0.5;
      cursor: not-allowed;
    }

    .btn-icon {
      font-size: 16px;
    }

    .btn-label {
      font-size: 13px;
    }
  }

  .panel-tip {
    display: flex;
    align-items: center;
    gap: 6px;
    padding: 8px 12px;
    background: #f6f8fa;
    border-radius: 4px;
    font-size: 12px;
    color: #666;

    :deep(.anticon) {
      color: #1890ff;
    }
  }
}

@keyframes expandAnimation {
  from {
    opacity: 0;
    max-height: 0;
  }
  to {
    opacity: 1;
    max-height: 500px;
  }
}
</style>
