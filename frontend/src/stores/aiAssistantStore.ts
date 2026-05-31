import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { message } from 'ant-design-vue'
import { chat, getTokenAccount, clearConversation as clearConversationApi } from '@/api/pengrenzhushou'

/**
 * 本地聊天消息接口
 */
export interface LocalChatMessage {
  id: string // 本地生成的唯一ID
  role: 'user' | 'assistant' // 角色
  content: string // 消息内容
  timestamp: Date // 发送时间
  tokenUsage?: {
    // Token使用（仅AI消息）
    prompt: number
    completion: number
    total: number
  }
  elapsedMs?: number // 响应时间（仅AI消息）
  status?: 'sending' | 'success' | 'error' // 发送状态
  error?: string // 错误信息
  isStreaming?: boolean // 是否正在流式输出
}

/**
 * AI烹饪助手状态管理
 */
export const useAiAssistantStore = defineStore('aiAssistant', () => {
  // ==================== 状态 ====================

  // 当前会话ID
  const conversationId = ref<string | null>(null)

  // 消息列表
  const messages = ref<LocalChatMessage[]>([])

  // 剩余可提问次数（每个会话最多5次）
  const remainingMessages = ref(5)

  // 是否正在加载（发送消息中）
  const isLoading = ref(false)

  // 是否正在流式输出
  const isResponseStreaming = ref(false)

  // Token账户信息
  const tokenBalance = ref<API.UserTokenAccountVO | null>(null)

  // Token余额加载状态
  const tokenLoading = ref(false)

  // ==================== 计算属性 ====================

  // 是否是新会话（还没有发送任何消息）
  const isNewConversation = computed(() => !conversationId.value || messages.value.length === 0)

  // 是否可以继续提问（剩余次数大于0）
  const canAskMore = computed(() => remainingMessages.value > 0)

  // 剩余次数的警告等级（用于UI颜色）
  const remainingLevel = computed(() => {
    if (remainingMessages.value >= 4) return 'success' // 绿色
    if (remainingMessages.value >= 2) return 'warning' // 橙色
    return 'error' // 红色
  })

  // Token余额是否充足（预估最少需要50 Token）
  const hasEnoughTokens = computed(() => {
    return tokenBalance.value && tokenBalance.value.availableTokens! >= 50
  })

  // ==================== 私有方法 ====================

  /**
   * 生成本地消息对象
   */
  function createLocalMessage(
    role: 'user' | 'assistant',
    content: string,
    extra?: Partial<LocalChatMessage>,
  ): LocalChatMessage {
    return {
      id: `${Date.now()}-${Math.random().toString(36).substr(2, 9)}`,
      role,
      content,
      timestamp: new Date(),
      status: role === 'user' ? 'success' : 'success',
      ...extra,
    }
  }

  /**
   * 滚动到消息列表底部
   */
  function scrollToBottom() {
    // 延迟执行，确保DOM已更新
    setTimeout(() => {
      const container = document.querySelector('.message-list-container')
      if (container) {
        container.scrollTop = container.scrollHeight
      }
    }, 100)
  }

  /**
    * 模拟流式输出
    */
   async function simulateStreaming(msg: LocalChatMessage, fullText: string) {
     isResponseStreaming.value = true
     msg.isStreaming = true
     const baseTimeout = 20 // 基础延迟ms
     
     for (let i = 0; i < fullText.length; i++) {
       msg.content += fullText[i]
       
       // 智能滚动：每几个字符滚动一次，减少性能开销
       if (i % 3 === 0 || i === fullText.length - 1) {
         scrollToBottom()
       }
       
       // 简单的随机延迟，模拟打字感
       const randomDelay = Math.random() * 10 + baseTimeout
       await new Promise(resolve => setTimeout(resolve, randomDelay))
     }
     
     msg.isStreaming = false
     isResponseStreaming.value = false
     scrollToBottom()
   }

  // ==================== 公共方法 ====================

  /**
   * 发送消息
   */
  async function sendMessage(content: string, context?: string): Promise<boolean> {
    // 1. 参数校验
    if (!content || !content.trim()) {
      message.warning('请输入消息内容')
      return false
    }

    if (content.length > 500) {
      message.warning('消息内容不能超过500字')
      return false
    }

    // 2. 检查剩余次数
    if (remainingMessages.value <= 0) {
      message.warning('本轮对话已达5次上限，请开启新会话')
      return false
    }

    // 3. 检查Token余额
    if (!hasEnoughTokens.value) {
      message.error('Token余额不足，请联系管理员')
      return false
    }

    // 4. 添加用户消息到本地
    const userMsg = createLocalMessage('user', content.trim())
    messages.value.push(userMsg)
    scrollToBottom()

    // 5. 调用API
    isLoading.value = true

    try {
      const response = await chat({
        conversationId: conversationId.value || undefined,
        message: content.trim(),
        context: context || undefined,
      })

      // 检查响应
      if (response.data.code !== 0) {
        throw new Error(response.data.message || 'AI回复失败')
      }

      const data = response.data.data!

      // 6. 更新conversationId（首次对话）
      if (!conversationId.value && data.conversationId) {
        conversationId.value = data.conversationId
        console.log('🆕 创建新会话:', conversationId.value)
      }

      // 7. 添加AI回复到本地
      const aiMsg = createLocalMessage('assistant', '', {
        tokenUsage: {
          prompt: data.promptTokens || 0,
          completion: data.completionTokens || 0,
          total: data.totalTokens || 0,
        },
        elapsedMs: data.elapsedMs || 0,
      })
      messages.value.push(aiMsg)
      
      // 获取响应式对象引用
      const reactiveAiMsg = messages.value[messages.value.length - 1]
      
      // 8. 立即更新剩余次数和Token余额（不需要等待流式输出结束）
      remainingMessages.value = data.remainingMessages ?? 5
      // 使用 background: true 避免页面loading闪烁
      fetchTokenBalance(true)

      // 停止加载状态，开始流式输出
      isLoading.value = false
      await simulateStreaming(reactiveAiMsg, data.reply!)

      console.log('✅ 消息发送成功，剩余次数:', remainingMessages.value)
      return true
    } catch (error: any) {
      console.error('❌ 发送消息失败:', error)

      // 添加错误消息
      const errorMsg = createLocalMessage('assistant', error.message || '抱歉，我暂时无法回答', {
        status: 'error',
        error: error.message,
      })
      messages.value.push(errorMsg)
      scrollToBottom()

      // 根据错误类型显示不同提示
      if (error.message?.includes('超出对话上限')) {
        message.error('对话已达5次上限，会话已自动清空，请重新提问')
        // 自动开启新会话
        startNewConversation()
      } else if (error.message?.includes('Token余额不足')) {
        message.error('Token余额不足，请联系管理员充值')
      } else if (error.message?.includes('今日Token使用已达上限')) {
        message.error('今日使用量已达上限，请明天再来')
      } else {
        message.error(error.message || 'AI助手暂时无法回答，请稍后重试')
      }

      return false
    } finally {
      isLoading.value = false
    }
  }

  /**
   * 获取Token余额
   * @param background 是否后台获取（不显示loading）
   */
  async function fetchTokenBalance(background = false): Promise<void> {
    if (!background) {
      tokenLoading.value = true
    }
    try {
      const response = await getTokenAccount()
      if (response.data.code === 0 && response.data.data) {
        tokenBalance.value = response.data.data
        console.log('💰 Token余额:', tokenBalance.value.availableTokens)
      }
    } catch (error: any) {
      console.error('❌ 获取Token余额失败:', error)
      if (!background) {
        message.error('获取Token余额失败')
      }
    } finally {
      if (!background) {
        tokenLoading.value = false
      }
    }
  }

  /**
   * 清空当前会话
   */
  async function clearConversation(): Promise<void> {
    if (!conversationId.value) {
      message.warning('当前没有进行中的会话')
      return
    }

    try {
      const response = await clearConversationApi({ conversationId: conversationId.value })

      if (response.data.code === 0) {
        // 重置本地状态
        messages.value = []
        remainingMessages.value = 5

        message.success('会话已清空')
        console.log('🗑️ 会话已清空')
      } else {
        throw new Error(response.data.message || '清空失败')
      }
    } catch (error: any) {
      console.error('❌ 清空会话失败:', error)
      message.error('清空会话失败')
    }
  }

  /**
   * 开启新会话
   */
  function startNewConversation(): void {
    conversationId.value = null
    messages.value = []
    remainingMessages.value = 5

    message.success('已开启新会话，可以重新提问了')
    console.log('🆕 已开启新会话')
  }

  /**
   * 重置所有状态（页面卸载时调用）
   */
  function reset(): void {
    conversationId.value = null
    messages.value = []
    remainingMessages.value = 5
    isLoading.value = false
    isResponseStreaming.value = false
    tokenBalance.value = null
    tokenLoading.value = false
  }

  // ==================== 返回 ====================

  return {
    // 状态
    conversationId,
    messages,
    remainingMessages,
    isLoading,
    isResponseStreaming,
    tokenBalance,
    tokenLoading,

    // 计算属性
    isNewConversation,
    canAskMore,
    remainingLevel,
    hasEnoughTokens,

    // 方法
    sendMessage,
    fetchTokenBalance,
    clearConversation,
    startNewConversation,
    reset,
  }
})
