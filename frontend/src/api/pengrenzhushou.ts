// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** AI烹饪助手对话 用于解答烹饪过程中的疑问：火候、食材处理、刀工技巧等，支持多轮对话 POST /cook-assistant/chat */
export async function chat(body: API.CookAssistantRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponseCookAssistantVO>('/cook-assistant/chat', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 清空会话历史 清空指定会话的对话历史记录 DELETE /cook-assistant/conversation/${param0} */
export async function clearConversation(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.clearConversationParams,
  options?: { [key: string]: any }
) {
  const { conversationId: param0, ...queryParams } = params
  return request<API.BaseResponseBoolean>(`/cook-assistant/conversation/${param0}`, {
    method: 'DELETE',
    params: { ...queryParams },
    ...(options || {}),
  })
}

/** 获取会话历史 获取指定会话的历史消息记录 GET /cook-assistant/conversation/${param0}/messages */
export async function getConversationMessages(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getConversationMessagesParams,
  options?: { [key: string]: any }
) {
  const { conversationId: param0, ...queryParams } = params
  return request<API.BaseResponseListMessage>(
    `/cook-assistant/conversation/${param0}/messages`,
    {
      method: 'GET',
      params: { ...queryParams },
      ...(options || {}),
    }
  )
}

/** 获取Token账户信息 查询当前用户的Token余额和使用情况 GET /cook-assistant/token/account */
export async function getTokenAccount(options?: { [key: string]: any }) {
  return request<API.BaseResponseUserTokenAccountVO>('/cook-assistant/token/account', {
    method: 'GET',
    ...(options || {}),
  })
}

/** 获取Token用量趋势 按天统计最近N天的用量 GET /cook-assistant/token/usage-trend */
export async function getTokenUsageTrend(params?: { days?: number }, options?: { [key: string]: any }) {
  return request<API.BaseResponseListTokenUsageStatVO>('/cook-assistant/token/usage-trend', {
    method: 'GET',
    params: { ...(params || {}) },
    ...(options || {}),
  })
}
