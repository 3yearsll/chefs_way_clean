// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** 此处后端没有提供注释 DELETE /image/cache/${param0} */
export async function clearImageCache(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.clearImageCacheParams,
  options?: { [key: string]: any }
) {
  const { coverKey: param0, ...queryParams } = params
  return request<string>(`/image/cache/${param0}`, {
    method: 'DELETE',
    params: { ...queryParams },
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /image/cache/stats */
export async function getImageCacheStats(options?: { [key: string]: any }) {
  return request<string>('/image/cache/stats', {
    method: 'GET',
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /image/proxy/${param0} */
export async function getImageProxy(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getImageProxyParams,
  options?: { [key: string]: any }
) {
  const { coverKey: param0, ...queryParams } = params
  return request<string>(`/image/proxy/${param0}`, {
    method: 'GET',
    params: { ...queryParams },
    ...(options || {}),
  })
}
