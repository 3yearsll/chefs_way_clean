// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** 替换菜品 在已有菜单基础上替换某道菜，自动避免重复类型 POST /menu-planner/replace-item */
export async function replaceMenuItem(
  body: API.MenuReplaceRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseMenuItem>('/menu-planner/replace-item', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 生成菜单推荐 根据场景、人数、偏好推荐菜品。支持完整生成和单项替换两种模式。 POST /menu-planner/suggest */
export async function suggestMenu(body: API.MenuSuggestRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponseMenuSuggestResponse>('/menu-planner/suggest', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}
