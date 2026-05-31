// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** 此处后端没有提供注释 DELETE /recipe/gallery/cache */
export async function evictGalleryCache(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.evictGalleryCacheParams,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseString>('/recipe/gallery/cache', {
    method: 'DELETE',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /recipe/gallery/cache/stats */
export async function getGalleryCacheStats(options?: { [key: string]: any }) {
  return request<API.BaseResponseString>('/recipe/gallery/cache/stats', {
    method: 'GET',
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /recipe/gallery/cache/warmup */
export async function warmUpGalleryCache(options?: { [key: string]: any }) {
  return request<API.BaseResponseString>('/recipe/gallery/cache/warmup', {
    method: 'POST',
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /recipe/gallery/category/${param0} */
export async function getRecipesByCategory(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getRecipesByCategoryParams,
  options?: { [key: string]: any }
) {
  const { category: param0, ...queryParams } = params
  return request<API.BaseResponseListRecipeVO>(`/recipe/gallery/category/${param0}`, {
    method: 'GET',
    params: {
      // limit has a default value: 10
      limit: '10',
      ...queryParams,
    },
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /recipe/gallery/latest */
export async function getLatestRecipes(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getLatestRecipesParams,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseListRecipeVO>('/recipe/gallery/latest', {
    method: 'GET',
    params: {
      // limit has a default value: 10
      limit: '10',
      ...params,
    },
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /recipe/gallery/list */
export async function getRecipeGallery(
  body: API.RecipeQueryRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponsePageRecipeVO>('/recipe/gallery/list', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /recipe/gallery/my */
export async function getMyRecipeGallery(
  body: API.RecipeQueryRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponsePageRecipeVO>('/recipe/gallery/my', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /recipe/gallery/popular */
export async function getPopularRecipes(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getPopularRecipesParams,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseListRecipeVO>('/recipe/gallery/popular', {
    method: 'GET',
    params: {
      // limit has a default value: 10
      limit: '10',
      ...params,
    },
    ...(options || {}),
  })
}
