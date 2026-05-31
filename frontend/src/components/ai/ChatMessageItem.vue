<template>
  <div 
    class="chat-message-item" 
    :class="[`message-${message.role}`, message.status === 'error' ? 'message-error' : '']"
  >
    <!-- AI消息 -->
    <div v-if="message.role === 'assistant'" class="message-wrapper assistant-message">
      <div class="avatar">
        <RobotOutlined class="avatar-icon" />
      </div>
      
      <div class="message-content-wrapper">
        <div class="message-header">
          <span class="role-name">AI烹饪助手</span>
        </div>
        
        <div class="message-bubble assistant-bubble">
          <div class="message-text markdown-content" v-html="renderedContent"></div>
          
          <!-- Token和耗时信息 -->
          <div v-if="message.tokenUsage" class="message-meta">
            <a-tooltip title="Token使用详情">
              <span class="meta-item">
                <DollarOutlined />
                <span class="meta-value">-{{ message.tokenUsage.total }}</span>
              </span>
            </a-tooltip>
            
            <a-divider type="vertical" />
            
            <a-tooltip title="响应耗时">
              <span class="meta-item">
                <ClockCircleOutlined />
                <span class="meta-value">{{ formatMs(message.elapsedMs) }}</span>
              </span>
            </a-tooltip>
            
            <!-- Token详情（可展开） -->
            <a-popover placement="top">
              <template #content>
                <div class="token-details">
                  <div class="detail-row">
                    <span>输入Token:</span>
                    <span>{{ message.tokenUsage.prompt }}</span>
                  </div>
                  <div class="detail-row">
                    <span>输出Token:</span>
                    <span>{{ message.tokenUsage.completion }}</span>
                  </div>
                  <div class="detail-row total">
                    <span>总计:</span>
                    <span>{{ message.tokenUsage.total }}</span>
                  </div>
                </div>
              </template>
              <InfoCircleOutlined class="info-icon" />
            </a-popover>
          </div>
          
          <!-- 错误提示 -->
          <div v-if="message.status === 'error'" class="error-message">
            <WarningOutlined />
            {{ message.error || '回复失败' }}
          </div>
        </div>
        
        <!-- 操作按钮 -->
        <div class="message-actions">
          <a-button 
            type="text" 
            size="small" 
            @click="handleCopy"
          >
            <span><CopyOutlined /></span>
            复制
          </a-button>
        </div>
      </div>
    </div>

    <!-- 用户消息 -->
    <div v-else class="message-wrapper user-message">
      <div class="message-content-wrapper">
        <div class="message-header">
          <span class="role-name">我</span>
        </div>
        
        <div class="message-bubble user-bubble">
          <div class="message-text">{{ message.content }}</div>
        </div>
      </div>
      
      <div class="avatar">
        <UserOutlined class="avatar-icon" />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { message as antMessage } from 'ant-design-vue'
import { 
  InfoCircleOutlined, 
  CopyOutlined, 
  WarningOutlined,
  RobotOutlined,
  UserOutlined,
  DollarOutlined,
  ClockCircleOutlined
} from '@ant-design/icons-vue'
import type { LocalChatMessage } from '@/stores/aiAssistantStore'
import MarkdownIt from 'markdown-it'

// 初始化 Markdown 解析器
const md = new MarkdownIt({
  html: false, // 不允许HTML标签（安全考虑）
  breaks: true, // 将换行符转换为<br>
  linkify: true, // 自动识别链接
  typographer: true, // 智能标点替换
})

// Props
interface Props {
  message: LocalChatMessage
}

const props = defineProps<Props>()

// 计算属性：渲染后的内容
const renderedContent = computed(() => {
  // 只对 AI 消息进行 Markdown 渲染
  if (props.message.role === 'assistant') {
    let content = props.message.content
    // 流式输出时添加光标
    if (props.message.isStreaming) {
      content += ' ▍'
    }
    return md.render(content)
  }
  return props.message.content
})

// 方法
const formatTime = (date: Date): string => {
  const now = new Date()
  const diff = now.getTime() - date.getTime()
  
  // 1分钟内
  if (diff < 60000) {
    return '刚刚'
  }
  
  // 1小时内
  if (diff < 3600000) {
    const minutes = Math.floor(diff / 60000)
    return `${minutes}分钟前`
  }
  
  // 今天
  if (date.toDateString() === now.toDateString()) {
    return date.toLocaleTimeString('zh-CN', { 
      hour: '2-digit', 
      minute: '2-digit' 
    })
  }
  
  // 其他
  return date.toLocaleString('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

const formatMs = (ms: number | undefined): string => {
  if (!ms) return '-'
  if (ms < 1000) return `${ms}ms`
  return `${(ms / 1000).toFixed(1)}s`
}

const handleCopy = async () => {
  try {
    await navigator.clipboard.writeText(props.message.content)
    antMessage.success('已复制到剪贴板')
  } catch (error) {
    console.error('复制失败:', error)
    antMessage.error('复制失败')
  }
}
</script>

<style lang="less" scoped>
.chat-message-item {
  margin-bottom: 16px;
  animation: messageSlideIn 0.3s ease-out;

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
}

.message-wrapper {
  display: flex;
  gap: 12px;
  max-width: 80%;

  @media (max-width: 768px) {
    max-width: 90%;
  }
}

.assistant-message {
  justify-content: flex-start;
}

.user-message {
  margin-left: auto;
  justify-content: flex-end;
}

.avatar {
  flex-shrink: 0;
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 50%;
  
  @media (max-width: 768px) {
    width: 36px;
    height: 36px;
  }
  
  .avatar-icon {
    font-size: 20px;
    color: white;
    
    @media (max-width: 768px) {
      font-size: 18px;
    }
  }
}

.user-message .avatar {
  background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
}

.message-content-wrapper {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.message-header {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: #999;
  
  .role-name {
    font-weight: 500;
    color: #666;
  }
}

.assistant-message .message-header {
  flex-direction: row;
}

.user-message .message-header {
  flex-direction: row-reverse;
}

.message-bubble {
  padding: 12px 16px;
  border-radius: 12px;
  word-break: break-word;
  line-height: 1.6;
}

.assistant-bubble {
  background: #f5f5f5;
  border-bottom-left-radius: 4px;
  
  .message-text {
    color: #333;
  }
}

// Markdown 内容样式
.markdown-content {
  line-height: 1.8;
  
  // 段落
  :deep(p) {
    margin: 0 0 12px 0;
    
    &:last-child {
      margin-bottom: 0;
    }
  }
  
  // 标题
  :deep(h1), :deep(h2), :deep(h3), :deep(h4), :deep(h5), :deep(h6) {
    margin: 16px 0 12px 0;
    font-weight: 600;
    line-height: 1.4;
    
    &:first-child {
      margin-top: 0;
    }
  }
  
  :deep(h1) { font-size: 1.5em; }
  :deep(h2) { font-size: 1.3em; }
  :deep(h3) { font-size: 1.1em; }
  
  // 列表
  :deep(ul), :deep(ol) {
    margin: 8px 0 12px 0;
    padding-left: 24px;
  }
  
  :deep(li) {
    margin: 4px 0;
    line-height: 1.6;
  }
  
  :deep(ol) {
    list-style-type: decimal;
  }
  
  :deep(ul) {
    list-style-type: disc;
  }
  
  // 加粗和斜体
  :deep(strong) {
    font-weight: 600;
    color: #f97316;
  }
  
  :deep(em) {
    font-style: italic;
    color: #666;
  }
  
  // 代码
  :deep(code) {
    padding: 2px 6px;
    background: #fff;
    border: 1px solid #e8e8e8;
    border-radius: 3px;
    font-family: 'Monaco', 'Menlo', 'Consolas', monospace;
    font-size: 0.9em;
    color: #d63384;
  }
  
  :deep(pre) {
    margin: 12px 0;
    padding: 12px;
    background: #fff;
    border: 1px solid #e8e8e8;
    border-radius: 6px;
    overflow-x: auto;
    
    code {
      padding: 0;
      background: transparent;
      border: none;
      color: #333;
    }
  }
  
  // 引用
  :deep(blockquote) {
    margin: 12px 0;
    padding: 8px 16px;
    border-left: 4px solid #f97316;
    background: #fff;
    color: #666;
    
    p {
      margin: 0;
    }
  }
  
  // 链接
  :deep(a) {
    color: #1890ff;
    text-decoration: none;
    
    &:hover {
      text-decoration: underline;
    }
  }
  
  // 水平线
  :deep(hr) {
    margin: 16px 0;
    border: none;
    border-top: 1px solid #e8e8e8;
  }
  
  // 表格
  :deep(table) {
    margin: 12px 0;
    border-collapse: collapse;
    width: 100%;
    
    th, td {
      padding: 8px 12px;
      border: 1px solid #e8e8e8;
      text-align: left;
    }
    
    th {
      background: #fff;
      font-weight: 600;
    }
    
    tr:hover {
      background: #fafafa;
    }
  }
}

.user-bubble {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border-bottom-right-radius: 4px;
  margin-left: auto;
}

.message-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 8px;
  padding-top: 8px;
  border-top: 1px solid #e8e8e8;
  font-size: 12px;
  color: #999;

  .meta-item {
    display: flex;
    align-items: center;
    gap: 4px;
    
    .anticon {
      font-size: 14px;
      color: #999;
    }

    .meta-value {
      color: #999;
    }
  }
  
  .info-icon {
    cursor: pointer;
    transition: color 0.2s;
    
    &:hover {
      color: #1890ff;
    }
  }
}

.token-details {
  .detail-row {
    display: flex;
    justify-content: space-between;
    gap: 16px;
    padding: 4px 0;
    
    &.total {
      font-weight: 600;
      border-top: 1px solid #e8e8e8;
      margin-top: 4px;
      padding-top: 8px;
    }
  }
}

.error-message {
  margin-top: 8px;
  padding: 8px;
  background: #fff2e8;
  border: 1px solid #ffbb96;
  border-radius: 4px;
  color: #d4380d;
  font-size: 12px;
  display: flex;
  align-items: center;
  gap: 6px;
}

.message-error {
  .assistant-bubble {
    background: #fff1f0;
    border: 1px solid #ffccc7;
  }
}

.message-actions {
  display: flex;
  gap: 4px;
  opacity: 0;
  transition: opacity 0.2s;
}

.message-wrapper:hover .message-actions {
  opacity: 1;
}

.assistant-message .message-actions {
  justify-content: flex-start;
}

.user-message .message-actions {
  justify-content: flex-end;
}
</style>
