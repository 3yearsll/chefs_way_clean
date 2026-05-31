/**
 * 应用初始化服务
 * 负责应用启动时的数据初始化和同步
 */

import { ingredientSyncService } from './ingredientSyncService'

class AppInitService {
  private initialized = false
  private initPromise: Promise<void> | null = null

  /**
   * 初始化应用数据
   * @param force 是否强制重新初始化
   */
  async initialize(force: boolean = false): Promise<void> {
    // 如果已经初始化且不强制，直接返回
    if (this.initialized && !force) {
      console.log('✅ 应用已初始化，跳过')
      return
    }

    // 如果正在初始化，等待完成
    if (this.initPromise && !force) {
      console.log('⏳ 应用正在初始化，等待完成...')
      return await this.initPromise
    }

    this.initPromise = this.performInitialization(force)
    
    try {
      await this.initPromise
      this.initialized = true
      console.log('✅ 应用初始化完成')
    } catch (error) {
      console.error('❌ 应用初始化失败:', error)
      throw error
    } finally {
      this.initPromise = null
    }
  }

  /**
   * 执行初始化操作
   */
  private async performInitialization(force: boolean): Promise<void> {
    console.log('🚀 开始应用初始化...')

    try {
      // 1. 同步食材数据
      console.log('📥 开始同步食材数据...')
      const syncSuccess = await ingredientSyncService.checkAndSync(force)
      
      if (!syncSuccess) {
        console.warn('⚠️ 食材数据同步失败，但应用可以继续运行')
        // 不抛出错误，允许应用继续运行
      } else {
        console.log('✅ 食材数据同步成功')
      }

      // 2. 可以在这里添加其他初始化任务
      // 例如：用户偏好设置、主题配置等

      console.log('🎉 应用初始化流程完成')

    } catch (error) {
      console.error('❌ 应用初始化过程中发生错误:', error)
      throw error
    }
  }

  /**
   * 用户登录后的初始化
   * 在用户成功登录后调用
   */
  async onUserLogin(): Promise<void> {
    console.log('👤 用户登录，开始初始化用户相关数据...')
    
    try {
      // 检查并同步食材数据
      await ingredientSyncService.checkAndSync()
      console.log('✅ 用户登录后数据同步完成')
    } catch (error) {
      console.error('❌ 用户登录后数据同步失败:', error)
      // 不阻塞用户登录流程
    }
  }

  /**
   * 用户登出时的清理
   */
  async onUserLogout(): Promise<void> {
    console.log('👋 用户登出，清理数据...')
    
    try {
      // 可以选择保留缓存或清除缓存
      // ingredientSyncService.clearCache()
      
      this.initialized = false
      console.log('✅ 用户登出清理完成')
    } catch (error) {
      console.error('❌ 用户登出清理失败:', error)
    }
  }

  /**
   * 检查是否已初始化
   */
  isInitialized(): boolean {
    return this.initialized
  }

  /**
   * 重置初始化状态
   */
  reset(): void {
    this.initialized = false
    this.initPromise = null
    console.log('🔄 应用初始化状态已重置')
  }

  /**
   * 获取初始化统计信息
   */
  getInitStats() {
    return {
      initialized: this.initialized,
      ingredientCacheStats: ingredientSyncService.getCacheStats()
    }
  }
}

// 导出单例实例
export const appInitService = new AppInitService()