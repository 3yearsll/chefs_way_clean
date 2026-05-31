// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** 此处后端没有提供注释 POST /ingredients/add */
export async function addIngredient(
  body: API.IngredientAddRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseIngredientVO>('/ingredients/add', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /ingredients/all */
export async function getAllIngredients(options?: { [key: string]: any }) {
  return request<API.BaseResponseListIngredientVO>('/ingredients/all', {
    method: 'GET',
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /ingredients/can-delete */
export async function canDeleteIngredient(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.canDeleteIngredientParams,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseBoolean>('/ingredients/can-delete', {
    method: 'GET',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /ingredients/categories */
export async function getAllCategories(options?: { [key: string]: any }) {
  return request<API.BaseResponseListString>('/ingredients/categories', {
    method: 'GET',
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /ingredients/count */
export async function getIngredientsCount(options?: { [key: string]: any }) {
  return request<API.BaseResponseLong>('/ingredients/count', {
    method: 'GET',
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /ingredients/delete */
export async function deleteIngredient(body: API.DeleteRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponseBoolean>('/ingredients/delete', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /ingredients/get */
export async function getIngredientById(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getIngredientByIdParams,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseIngredientVO>('/ingredients/get', {
    method: 'GET',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /ingredients/list/category */
export async function getIngredientsByCategory(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getIngredientsByCategoryParams,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseListIngredientVO>('/ingredients/list/category', {
    method: 'GET',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /ingredients/list/page */
export async function listIngredientByPage(
  body: API.IngredientQueryRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponsePageIngredientVO>('/ingredients/list/page', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /ingredients/list/page/vo */
export async function listIngredientVoByPage(
  body: API.IngredientQueryRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponsePageIngredientVO>('/ingredients/list/page/vo', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /ingredients/search */
export async function searchIngredientsByName(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.searchIngredientsByNameParams,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseListIngredientVO>('/ingredients/search', {
    method: 'GET',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /ingredients/units */
export async function getAllUnits(options?: { [key: string]: any }) {
  return request<API.BaseResponseListString>('/ingredients/units', {
    method: 'GET',
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /ingredients/update */
export async function updateIngredient(
  body: API.IngredientUpdateRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseBoolean>('/ingredients/update', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}
