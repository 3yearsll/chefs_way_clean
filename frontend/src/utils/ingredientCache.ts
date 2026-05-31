/**
 * 食材缓存管理工具
 * 实现本地存储 + 增量同步策略
 */

export interface CachedIngredient {
  id: number
  name: string
  category: 'main' | 'auxiliary' | 'seasoning' | 'other'
  defaultUnit: string
  description?: string
  // 添加搜索索引字段
  searchIndex?: string
}

export interface IngredientCacheData {
  data: CachedIngredient[]
  count: number
  lastSync: string
  version: string
}

class IngredientCacheManager {
  private readonly CACHE_KEY = 'ingredientsCache'
  private readonly CACHE_VERSION = '1.0'
  private cache: IngredientCacheData | null = null

  /**
   * 获取缓存的食材数据
   */
  getCachedIngredients(): CachedIngredient[] {
    if (!this.cache) {
      this.loadFromStorage()
    }
    return this.cache?.data || []
  }

  /**
   * 获取缓存的食材数量
   */
  getCachedCount(): number {
    if (!this.cache) {
      this.loadFromStorage()
    }
    return this.cache?.count || 0
  }

  /**
   * 从本地存储加载缓存
   */
  private loadFromStorage(): void {
    try {
      const stored = localStorage.getItem(this.CACHE_KEY)
      if (stored) {
        const parsed = JSON.parse(stored) as IngredientCacheData
        // 检查版本兼容性
        if (parsed.version === this.CACHE_VERSION) {
          this.cache = parsed
          console.log('✅ 食材缓存加载成功:', {
            count: parsed.count,
            lastSync: parsed.lastSync
          })
        } else {
          console.log('⚠️ 缓存版本不匹配，清除旧缓存')
          this.clearCache()
        }
      }
    } catch (error) {
      console.error('❌ 加载食材缓存失败:', error)
      this.clearCache()
    }
  }

  /**
   * 保存缓存到本地存储
   */
  private saveToStorage(): void {
    try {
      if (this.cache) {
        localStorage.setItem(this.CACHE_KEY, JSON.stringify(this.cache))
        console.log('✅ 食材缓存保存成功')
      }
    } catch (error) {
      console.error('❌ 保存食材缓存失败:', error)
      // 如果存储空间不足，尝试清理缓存
      if (error instanceof DOMException && error.code === 22) {
        console.log('🧹 存储空间不足，清理缓存')
        this.clearCache()
      }
    }
  }

  /**
   * 更新缓存数据
   */
  updateCache(ingredients: CachedIngredient[]): void {
    // 为每个食材添加搜索索引
    const processedIngredients = ingredients.map(ingredient => ({
      ...ingredient,
      searchIndex: this.createSearchIndex(ingredient)
    }))

    this.cache = {
      data: processedIngredients,
      count: processedIngredients.length,
      lastSync: new Date().toISOString(),
      version: this.CACHE_VERSION
    }

    this.saveToStorage()
    console.log('🔄 食材缓存已更新:', {
      count: this.cache.count,
      lastSync: this.cache.lastSync
    })
  }

  /**
   * 创建搜索索引（包含名称、拼音等）
   */
  private createSearchIndex(ingredient: CachedIngredient): string {
    // 这里可以扩展为包含拼音、别名等
    return `${ingredient.name}|${ingredient.category}|${ingredient.description || ''}`.toLowerCase()
  }

  /**
   * 本地搜索食材
   */
  searchIngredients(keyword: string, limit: number = 10): CachedIngredient[] {
    if (!keyword || keyword.trim().length < 1) {
      return []
    }

    const ingredients = this.getCachedIngredients()
    const searchTerm = keyword.toLowerCase().trim()

    // 简单的模糊搜索实现
    const results = ingredients.filter(ingredient => {
      const searchIndex = ingredient.searchIndex || this.createSearchIndex(ingredient)
      return searchIndex.includes(searchTerm) || 
             ingredient.name.toLowerCase().includes(searchTerm)
    })

    // 按相关性排序（名称完全匹配优先）
    results.sort((a, b) => {
      const aNameMatch = a.name.toLowerCase().indexOf(searchTerm)
      const bNameMatch = b.name.toLowerCase().indexOf(searchTerm)
      
      // 名称开头匹配优先级最高
      if (aNameMatch === 0 && bNameMatch !== 0) return -1
      if (bNameMatch === 0 && aNameMatch !== 0) return 1
      
      // 名称包含匹配次之
      if (aNameMatch !== -1 && bNameMatch === -1) return -1
      if (bNameMatch !== -1 && aNameMatch === -1) return 1
      
      // 按名称长度排序（短的优先）
      return a.name.length - b.name.length
    })

    return results.slice(0, limit)
  }

  /**
   * 检查是否需要同步
   */
  needsSync(serverCount: number): boolean {
    const cachedCount = this.getCachedCount()
    const needSync = cachedCount !== serverCount
    
    if (needSync) {
      console.log('🔄 检测到数据变化，需要同步:', {
        cached: cachedCount,
        server: serverCount
      })
    } else {
      console.log('✅ 数据已是最新，无需同步')
    }
    
    return needSync
  }

  /**
   * 获取最后同步时间
   */
  getLastSyncTime(): string | null {
    if (!this.cache) {
      this.loadFromStorage()
    }
    return this.cache?.lastSync || null
  }

  /**
   * 清除缓存
   */
  clearCache(): void {
    this.cache = null
    localStorage.removeItem(this.CACHE_KEY)
    console.log('🧹 食材缓存已清除')
  }

  /**
   * 获取缓存统计信息
   */
  getCacheStats(): {
    count: number
    lastSync: string | null
    cacheSize: number
  } {
    const stored = localStorage.getItem(this.CACHE_KEY)
    return {
      count: this.getCachedCount(),
      lastSync: this.getLastSyncTime(),
      cacheSize: stored ? new Blob([stored]).size : 0
    }
  }
}

// 导出单例实例
export const ingredientCache = new IngredientCacheManager()