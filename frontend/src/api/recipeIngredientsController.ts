// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** 此处后端没有提供注释 POST /recipe-ingredients/add */
export async function addIngredientToRecipe(
  body: API.RecipeIngredientAddRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseLong>('/recipe-ingredients/add', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /recipe-ingredients/batch-add */
export async function batchAddIngredientsToRecipe(
  body: API.RecipeIngredientBatchRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseInteger>('/recipe-ingredients/batch-add', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /recipe-ingredients/batch-add-sp */
export async function batchAddUsingStoredProcedure(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.batchAddUsingStoredProcedureParams,
  body: API.RecipeIngredientBatchRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseBoolean>('/recipe-ingredients/batch-add-sp', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    params: {
      ...params,
    },
    data: body,
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /recipe-ingredients/by-category */
export async function getRecipeIngredientsByCategory(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getRecipeIngredientsByCategoryParams,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseMapStringListRecipeIngredientDetailVO>(
    '/recipe-ingredients/by-category',
    {
      method: 'GET',
      params: {
        ...params,
      },
      ...(options || {}),
    }
  )
}

/** 此处后端没有提供注释 GET /recipe-ingredients/calculate-servings */
export async function calculateIngredientsForServings(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.calculateIngredientsForServingsParams,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseListRecipeIngredientDetailVO>(
    '/recipe-ingredients/calculate-servings',
    {
      method: 'GET',
      params: {
        ...params,
      },
      ...(options || {}),
    }
  )
}

/** 此处后端没有提供注释 POST /recipe-ingredients/copy */
export async function copyIngredientsToRecipe(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.copyIngredientsToRecipeParams,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseInteger>('/recipe-ingredients/copy', {
    method: 'POST',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /recipe-ingredients/count-usage */
export async function countRecipesByIngredient(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.countRecipesByIngredientParams,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseInteger>('/recipe-ingredients/count-usage', {
    method: 'GET',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /recipe-ingredients/delete */
export async function removeIngredientFromRecipe(
  body: API.DeleteRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseBoolean>('/recipe-ingredients/delete', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /recipe-ingredients/delete-all */
export async function removeAllIngredientsFromRecipe(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.removeAllIngredientsFromRecipeParams,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseInteger>('/recipe-ingredients/delete-all', {
    method: 'POST',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /recipe-ingredients/details */
export async function getRecipeIngredientDetails(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getRecipeIngredientDetailsParams,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseListRecipeIngredientDetailVO>('/recipe-ingredients/details', {
    method: 'GET',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /recipe-ingredients/list */
export async function getRecipeIngredients(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getRecipeIngredientsParams,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseListRecipeIngredientVO>('/recipe-ingredients/list', {
    method: 'GET',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /recipe-ingredients/update */
export async function updateRecipeIngredient(
  body: API.RecipeIngredientUpdateRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseBoolean>('/recipe-ingredients/update', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}
