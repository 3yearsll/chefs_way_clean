/**
 * 食材同步服务
 * 负责管理食材数据的本地缓存和服务器同步
 */

import { message } from 'ant-design-vue'
import { ingredientCache, type CachedIngredient } from '@/utils/ingredientCache'
import { 
  getIngredientsCount, 
  getAllIngredients 
} from '@/api/ingredientsController'

class IngredientSyncService {
  private syncing = false
  private lastSyncPromise: Promise<boolean> | null = null

  /**
   * 检查并同步食材数据
   * @param force 是否强制同步
   * @returns 同步是否成功
   */
  async checkAndSync(force: boolean = false): Promise<boolean> {
    // 如果正在同步，返回当前同步的Promise
    if (this.syncing && this.lastSyncPromise) {
      console.log('⏳ 同步正在进行中，等待完成...')
      return await this.lastSyncPromise
    }

    this.syncing = true
    this.lastSyncPromise = this.performSync(force)
    
    try {
      const result = await this.lastSyncPromise
      return result
    } finally {
      this.syncing = false
      this.lastSyncPromise = null
    }
  }

  /**
   * 执行同步操作
   */
  private async performSync(force: boolean): Promise<boolean> {
    try {
      console.log('🔄 开始检查食材数据同步...')
      
      // 获取服务器端食材数量
      const countResponse = await getIngredientsCount()
      
      if (countResponse.data?.code !== 0) {
        console.error('❌ 获取食材数量失败:', countResponse.data?.message)
        message.error('获取食材数量失败')
        return false
      }

      const serverCount = countResponse.data.data || 0
      console.log('📊 服务器食材数量:', serverCount)

      // 检查是否需要同步
      if (!force && !ingredientCache.needsSync(serverCount)) {
        console.log('✅ 食材数据已是最新，无需同步')
        return true
      }

      // 显示同步提示
      const hideLoading = message.loading('正在同步食材数据...', 0)

      try {
        // 获取所有食材数据
        console.log('📥 开始下载食材数据...')
        const allIngredientsResponse = await getAllIngredients()

        if (allIngredientsResponse.data?.code !== 0) {
          console.error('❌ 获取食材列表失败:', allIngredientsResponse.data?.message)
          message.error('获取食材列表失败')
          return false
        }

        const ingredients = allIngredientsResponse.data.data || []
        console.log('📥 成功获取食材数据:', ingredients.length, '条')

        // 转换数据格式
        const cachedIngredients: CachedIngredient[] = ingredients.map(ingredient => ({
          id: ingredient.id!,
          name: ingredient.name!,
          category: ingredient.category as any,
          defaultUnit: ingredient.defaultUnit!,
          description: ingredient.description
        }))

        // 更新缓存
        ingredientCache.updateCache(cachedIngredients)

        hideLoading()
        message.success(`食材数据同步成功！共 ${cachedIngredients.length} 条数据`)
        
        console.log('✅ 食材数据同步完成:', {
          count: cachedIngredients.length,
          cacheStats: ingredientCache.getCacheStats()
        })

        return true

      } catch (syncError) {
        hideLoading()
        throw syncError
      }

    } catch (error) {
      console.error('❌ 食材数据同步失败:', error)
      message.error('食材数据同步失败，请检查网络连接')
      return false
    }
  }

  /**
   * 强制刷新食材数据
   */
  async forceRefresh(): Promise<boolean> {
    console.log('🔄 强制刷新食材数据...')
    return await this.checkAndSync(true)
  }

  /**
   * 清除缓存并重新同步
   */
  async clearAndSync(): Promise<boolean> {
    console.log('🧹 清除缓存并重新同步...')
    ingredientCache.clearCache()
    return await this.checkAndSync(true)
  }

  /**
   * 获取缓存统计信息
   */
  getCacheStats() {
    return ingredientCache.getCacheStats()
  }

  /**
   * 检查是否正在同步
   */
  isSyncing(): boolean {
    return this.syncing
  }

  /**
   * 本地搜索食材
   */
  searchIngredients(keyword: string, limit?: number): CachedIngredient[] {
    return ingredientCache.searchIngredients(keyword, limit)
  }

  /**
   * 获取所有缓存的食材
   */
  getCachedIngredients(): CachedIngredient[] {
    return ingredientCache.getCachedIngredients()
  }
}

// 导出单例实例
export const ingredientSyncService = new IngredientSyncService()

// 导出类型
export type { CachedIngredient }