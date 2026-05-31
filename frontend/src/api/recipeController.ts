// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** 此处后端没有提供注释 GET /recipe/${param0}/steps */
export async function getRecipeSteps(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getRecipeStepsParams,
  options?: { [key: string]: any }
) {
  const { recipeId: param0, ...queryParams } = params
  return request<API.BaseResponseListRecipeStepVO>(`/recipe/${param0}/steps`, {
    method: 'GET',
    params: { ...queryParams },
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /recipe/${param0}/steps/save */
export async function saveRecipeSteps(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.saveRecipeStepsParams,
  body: API.RecipeStepBulkSaveRequest,
  options?: { [key: string]: any }
) {
  const { recipeId: param0, ...queryParams } = params
  return request<API.BaseResponseListRecipeStepVO>(`/recipe/${param0}/steps/save`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    params: { ...queryParams },
    data: body,
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /recipe/add */
export async function addRecipe(body: API.RecipeAddRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponseRecipeVO>('/recipe/add', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /recipe/delete */
export async function deleteRecipe(body: API.DeleteRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponseBoolean>('/recipe/delete', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /recipe/delete/admin */
export async function deleteRecipeByAdmin(
  body: API.DeleteRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseBoolean>('/recipe/delete/admin', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /recipe/get/${param0} */
export async function getRecipe(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getRecipeParams,
  options?: { [key: string]: any }
) {
  const { id: param0, ...queryParams } = params
  return request<API.BaseResponseRecipeDetailVO>(`/recipe/get/${param0}`, {
    method: 'GET',
    params: { ...queryParams },
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /recipe/get/with-ingredients/${param0} */
export async function getRecipeWithIngredients(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getRecipeWithIngredientsParams,
  options?: { [key: string]: any }
) {
  const { id: param0, ...queryParams } = params
  return request<API.BaseResponseRecipeVO>(`/recipe/get/with-ingredients/${param0}`, {
    method: 'GET',
    params: { ...queryParams },
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /recipe/list/page */
export async function listRecipes(body: API.RecipeQueryRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponsePageRecipeVO>('/recipe/list/page', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /recipe/list/page/admin */
export async function listRecipesByAdmin(
  body: API.RecipeQueryRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponsePageRecipeVO>('/recipe/list/page/admin', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 GET /recipe/my-recipes/simple */
export async function getMyRecipesSimple(options?: { [key: string]: any }) {
  return request<API.BaseResponseListRecipeVO>('/recipe/my-recipes/simple', {
    method: 'GET',
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /recipe/update */
export async function updateRecipe(
  body: API.RecipeUpdateRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseBoolean>('/recipe/update', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 此处后端没有提供注释 POST /recipe/upload/cover */
export async function uploadRecipeCover(
  recipeId: number | string,
  isCreating: boolean,
  file: File,
  options?: { [key: string]: any }
) {
  const formData = new FormData()
  formData.append('file', file)
  formData.append('recipeId', String(recipeId))
  formData.append('isCreating', String(isCreating))
  
  return request<API.BaseResponseString>('/recipe/upload/cover', {
    method: 'POST',
    data: formData,
    // 不设置Content-Type，让浏览器自动设置multipart/form-data边界
    ...(options || {}),
  })
}
