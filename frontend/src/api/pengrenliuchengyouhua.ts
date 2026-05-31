// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** 优化烹饪步骤 分析多道菜的步骤依赖关系，优化执行顺序以最小化总耗时 POST /cooking-workflow/optimize */
export async function optimizeRecipeSteps(
  body: API.RecipeStepOptimizeRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseRecipeStepOptimizeResponse>('/cooking-workflow/optimize', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}
