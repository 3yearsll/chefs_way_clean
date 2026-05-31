// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** 此处后端没有提供注释 POST /file/upload */
export async function uploadFile(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.uploadFileParams,
  body: {},
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseString>('/file/upload', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    params: {
      ...params,
      uploadFileRequest: undefined,
      ...params['uploadFileRequest'],
    },
    data: body,
    ...(options || {}),
  })
}

/** 上传用户头像 POST /file/upload */
export async function uploadUserAvatar(file: File, options?: { [key: string]: any }) {
  const formData = new FormData()
  formData.append('file', file)
  formData.append('biz', 'user_avatar')
  
  return request<API.BaseResponseString>('/file/upload', {
    method: 'POST',
    data: formData,
    // 不设置Content-Type，让浏览器自动设置multipart/form-data边界
    ...(options || {}),
  })
}
