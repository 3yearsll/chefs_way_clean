// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** 此处后端没有提供注释 POST /shopping-list/add */
export async function addShoppingListItem(
  body: API.ShoppingListAddRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseShoppingListVO>('/shopping-list/add', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /shopping-list/batch-add-from-recipe */
export async function batchAddFromRecipe(
  body: API.ShoppingListBatchAddRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseInteger>('/shopping-list/batch-add-from-recipe', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /shopping-list/batch-delete */
export async function batchDeleteShoppingListItems(
  body: API.ShoppingListBatchDeleteRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseBoolean>('/shopping-list/batch-delete', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /shopping-list/batch-update-status */
export async function batchUpdatePurchaseStatus(
  body: API.ShoppingListBatchStatusRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseBoolean>('/shopping-list/batch-update-status', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /shopping-list/clear-purchased */
export async function clearPurchasedItems(options?: { [key: string]: any }) {
  return request<API.BaseResponseInteger>('/shopping-list/clear-purchased', {
    method: 'POST',
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /shopping-list/convert-unit */
export async function convertUnit(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.convertUnitParams,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseString>('/shopping-list/convert-unit', {
    method: 'GET',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /shopping-list/delete */
export async function deleteShoppingListItem(
  body: API.DeleteRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseBoolean>('/shopping-list/delete', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /shopping-list/get */
export async function getShoppingListItemById(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getShoppingListItemByIdParams,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseShoppingListVO>('/shopping-list/get', {
    method: 'GET',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /shopping-list/list/by-category */
export async function getShoppingListByCategory(options?: { [key: string]: any }) {
  return request<API.BaseResponseMapStringListShoppingListVO>('/shopping-list/list/by-category', {
    method: 'GET',
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /shopping-list/list/by-status */
export async function getShoppingListByStatus(options?: { [key: string]: any }) {
  return request<API.BaseResponseMapStringListShoppingListVO>('/shopping-list/list/by-status', {
    method: 'GET',
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /shopping-list/list/page */
export async function listShoppingListByPage(
  body: API.ShoppingListQueryRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponsePageShoppingListVO>('/shopping-list/list/page', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /shopping-list/list/user/${param0} */
export async function listShoppingListByUserId(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.listShoppingListByUserIdParams,
  options?: { [key: string]: any }
) {
  const { userId: param0, ...queryParams } = params
  return request<API.BaseResponsePageShoppingListVO>(`/shopping-list/list/user/${param0}`, {
    method: 'GET',
    params: {
      // current has a default value: 1
      current: '1',
      // pageSize has a default value: 10
      pageSize: '10',
      ...queryParams,
    },
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /shopping-list/statistics */
export async function getShoppingListStatistics(options?: { [key: string]: any }) {
  return request<API.BaseResponseShoppingListStatisticsVO>('/shopping-list/statistics', {
    method: 'GET',
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /shopping-list/toggle-status/${param0} */
export async function togglePurchaseStatus(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.togglePurchaseStatusParams,
  options?: { [key: string]: any }
) {
  const { id: param0, ...queryParams } = params
  return request<API.BaseResponseBoolean>(`/shopping-list/toggle-status/${param0}`, {
    method: 'POST',
    params: { ...queryParams },
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /shopping-list/update */
export async function updateShoppingListItem(
  body: API.ShoppingListUpdateRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseBoolean>('/shopping-list/update', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}
