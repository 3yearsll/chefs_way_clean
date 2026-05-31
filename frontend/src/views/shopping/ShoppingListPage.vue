<template>
  <div class="shopping-list-page">
    <!-- 页面标题和操作栏 -->
    <div class="page-header">
      <div class="header-content">
        <div class="title-section">
          <h1 class="page-title">
            <ShoppingCartOutlined class="title-icon" />
            购物清单
          </h1>
          <a-tag v-if="statistics" color="blue" class="stats-tag">
            {{ statistics.totalItems }} 项商品
          </a-tag>
        </div>
        
        <div class="action-buttons">
          <a-button 
            type="primary" 
            @click="showAddModal = true"
            class="add-btn"
          >
            <!-- <template #icon> -->
              <!-- <PlusOutlined /> -->
            <!-- </template> -->
            <!-- <PlusSquareOutlined /> -->
            添加商品
          </a-button>
          
          <a-dropdown v-if="selectedItems.length > 0">
            <a-button>
              批量操作 ({{ selectedItems.length }})
              <DownOutlined />
            </a-button>
            <template #overlay>
              <a-menu>
                <a-menu-item @click="batchMarkPurchased">
                  <CheckOutlined />
                  标记为已购买
                </a-menu-item>
                <a-menu-item @click="batchMarkUnpurchased">
                  <UndoOutlined />
                  标记为未购买
                </a-menu-item>
                <a-menu-divider />
                <a-menu-item @click="batchDelete" class="danger-item">
                  <DeleteOutlined />
                  删除选中项
                </a-menu-item>
              </a-menu>
            </template>
          </a-dropdown>
          
          <a-button 
            @click="clearPurchased" 
            :loading="clearingPurchased"
            class="clear-btn"
          >
            <!-- <template #icon>
              <ClearOutlined />
            </template> -->
            清除已购买
          </a-button>
        </div>
      </div>
      
      <!-- 统计信息卡片 -->
      <div v-if="statistics" class="statistics-cards">
        <a-row :gutter="[16, 16]">
          <a-col :xs="12" :sm="6">
            <a-card size="small" class="stat-card">
              <a-statistic
                title="总计"
                :value="statistics.totalItems"
                prefix-cls="total"
              />
            </a-card>
          </a-col>
          <a-col :xs="12" :sm="6">
            <a-card size="small" class="stat-card">
              <a-statistic
                title="待购买"
                :value="statistics.unpurchasedItems"
                :value-style="{ color: '#1890ff' }"
              />
            </a-card>
          </a-col>
          <a-col :xs="12" :sm="6">
            <a-card size="small" class="stat-card">
              <a-statistic
                title="已购买"
                :value="statistics.purchasedItems"
                :value-style="{ color: '#52c41a' }"
              />
            </a-card>
          </a-col>
          <a-col :xs="12" :sm="6">
            <a-card size="small" class="stat-card">
              <a-statistic
                title="完成率"
                :value="statistics.completionRate"
                suffix="%"
                :precision="1"
                :value-style="{ color: '#722ed1' }"
              />
            </a-card>
          </a-col>
        </a-row>
      </div>
    </div>

    <!-- 筛选和搜索 -->
    <div class="filter-section">
      <a-row :gutter="[16, 16]" align="middle">
        <a-col :xs="24" :sm="12" :md="8">
          <a-input-search
            v-model:value="searchKeyword"
            placeholder="搜索食材名称"
            @search="handleSearch"
            allow-clear
          />
        </a-col>
        
        <a-col :xs="12" :sm="6" :md="4">
          <a-select
            v-model:value="filterStatus"
            placeholder="购买状态"
            style="width: 100%"
            @change="handleFilter"
          >
            <a-select-option value="">全部</a-select-option>
            <a-select-option :value="0">待购买</a-select-option>
            <a-select-option :value="1">已购买</a-select-option>
          </a-select>
        </a-col>
        
        <a-col :xs="12" :sm="6" :md="4">
          <a-select
            v-model:value="filterCategory"
            placeholder="食材分类"
            style="width: 100%"
            @change="handleFilter"
          >
            <a-select-option value="">全部分类</a-select-option>
            <a-select-option value="main">主料</a-select-option>
            <a-select-option value="auxiliary">辅料</a-select-option>
            <a-select-option value="seasoning">调料</a-select-option>
          </a-select>
        </a-col>
        
        <a-col :xs="24" :sm="24" :md="8">
          <div class="view-toggle">
            <a-radio-group v-model:value="viewMode" button-style="solid" size="small">
              <a-radio-button value="list">
                <UnorderedListOutlined />
                列表
              </a-radio-button>
              <a-radio-button value="category">
                <AppstoreOutlined />
                分类
              </a-radio-button>
            </a-radio-group>
          </div>
        </a-col>
      </a-row>
    </div>

    <!-- 主要内容区域 -->
    <div class="content-area">
      <!-- 列表视图 -->
      <div v-if="viewMode === 'list'" class="list-view">
        <a-spin :spinning="loading">
          <a-list
            :data-source="shoppingList"
            :pagination="paginationConfig"
            item-layout="horizontal"
            size="large"
          >
            <template #renderItem="{ item }">
              <a-list-item
                :class="['shopping-item', { 'purchased': item.isPurchased === 1 }]"
                @click="handleTogglePurchaseStatus(item)"
              >
                <template #actions>
                  <a-tooltip title="编辑">
                    <a-button 
                      type="text" 
                      size="small"
                      @click.stop="editItem(item)"
                    >
                      <EditOutlined />
                    </a-button>
                  </a-tooltip>
                  <a-tooltip title="删除">
                    <a-button 
                      type="text" 
                      size="small" 
                      danger
                      @click.stop="deleteItem(item)"
                    >
                      <DeleteOutlined />
                    </a-button>
                  </a-tooltip>
                </template>
                
                <a-list-item-meta>
                  <template #avatar>
                    <a-checkbox
                      :checked="selectedItems.includes(item.id)"
                      @change="toggleSelection(item.id)"
                      @click.stop
                    />
                  </template>
                  
                  <template #title>
                    <div class="item-title">
                      <span :class="{ 'completed-text': item.isPurchased === 1 }">
                        {{ item.ingredientName }}
                      </span>
                      <a-tag 
                        :color="getCategoryColor(item.ingredientCategory)"
                        size="small"
                        class="category-tag"
                      >
                        {{ getCategoryText(item.ingredientCategory) }}
                      </a-tag>
                    </div>
                  </template>
                  
                  <template #description>
                    <div class="item-details">
                      <span class="quantity">
                        {{ item.quantity }} {{ item.unit }}
                      </span>
                      <span v-if="item.note" class="note">
                        {{ item.note }}
                      </span>
                    </div>
                  </template>
                </a-list-item-meta>
                
                <div class="item-status">
                  <a-tag
                    :color="item.isPurchased === 1 ? 'success' : 'default'"
                    class="status-tag"
                  >
                    <CheckCircleOutlined v-if="item.isPurchased === 1" />
                    <ClockCircleOutlined v-else />
                    {{ item.isPurchased === 1 ? '已购买' : '待购买' }}
                  </a-tag>
                </div>
              </a-list-item>
            </template>
          </a-list>
        </a-spin>
      </div>

      <!-- 分类视图 -->
      <div v-else class="category-view">
        <a-spin :spinning="loading">
          <a-row :gutter="[16, 16]">
            <a-col 
              v-for="(items, category) in categorizedList" 
              :key="category"
              :xs="24" 
              :sm="24" 
              :md="12" 
              :lg="8"
            >
              <a-card 
                :title="getCategoryText(category)"
                size="small"
                class="category-card"
              >
                <template #extra>
                  <a-tag :color="getCategoryColor(category)">
                    {{ items.length }} 项
                  </a-tag>
                </template>
                
                <div class="category-items">
                  <div
                    v-for="item in items"
                    :key="item.id"
                    :class="['category-item', { 'purchased': item.isPurchased === 1 }]"
                    @click="handleTogglePurchaseStatus(item)"
                  >
                    <div class="item-content">
                      <a-checkbox
                        :checked="selectedItems.includes(item.id)"
                        @change="toggleSelection(item.id)"
                        @click.stop
                        class="item-checkbox"
                      />
                      
                      <div class="item-info">
                        <div class="item-name" :class="{ 'completed-text': item.isPurchased === 1 }">
                          {{ item.ingredientName }}
                        </div>
                        <div class="item-quantity">
                          {{ item.quantity }} {{ item.unit }}
                        </div>
                        <div v-if="item.note" class="item-note">
                          {{ item.note }}
                        </div>
                      </div>
                      
                      <div class="item-actions">
                        <a-button 
                          type="text" 
                          size="small"
                          @click.stop="editItem(item)"
                        >
                          <EditOutlined />
                        </a-button>
                        <a-button 
                          type="text" 
                          size="small" 
                          danger
                          @click.stop="deleteItem(item)"
                        >
                          <DeleteOutlined />
                        </a-button>
                      </div>
                    </div>
                    
                    <div class="item-status-indicator">
                      <CheckCircleOutlined v-if="item.isPurchased === 1" class="purchased-icon" />
                      <ClockCircleOutlined v-else class="pending-icon" />
                    </div>
                  </div>
                </div>
              </a-card>
            </a-col>
          </a-row>
        </a-spin>
      </div>

      <!-- 空状态 -->
      <div v-if="!loading && shoppingList.length === 0" class="empty-state">
        <a-empty description="购物清单为空">
          <a-button type="primary" @click="showAddModal = true">
            添加第一个商品
          </a-button>
        </a-empty>
      </div>
    </div>

    <!-- 添加/编辑商品模态框 -->
    <ShoppingListModal
      v-model:visible="showAddModal"
      :item="editingItem"
      @success="handleModalSuccess"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { message } from 'ant-design-vue'
import {
  ShoppingCartOutlined,
  PlusOutlined,
  EditOutlined,
  DeleteOutlined,
  CheckOutlined,
  UndoOutlined,
  ClearOutlined,
  DownOutlined,
  UnorderedListOutlined,
  AppstoreOutlined,
  CheckCircleOutlined,
  ClockCircleOutlined,
  PlusSquareOutlined 
} from '@ant-design/icons-vue'
import type { TablePaginationConfig } from 'ant-design-vue'
import { useLoginUserStore } from '@/stores/userLoginStore'
import {
  listShoppingListByPage,
  getShoppingListStatistics,
  togglePurchaseStatus as togglePurchaseStatusApi,
  deleteShoppingListItem,
  batchUpdatePurchaseStatus,
  batchDeleteShoppingListItems,
  clearPurchasedItems
} from '@/api/shoppingListController'
import ShoppingListModal from '@/components/shopping/ShoppingListModal.vue'

// 用户登录状态
const userStore = useLoginUserStore()

// 响应式数据
const loading = ref(false)
const clearingPurchased = ref(false)
const shoppingList = ref<API.ShoppingListVO[]>([])
const statistics = ref<API.ShoppingListStatisticsVO>()
const selectedItems = ref<number[]>([])
const showAddModal = ref(false)
const editingItem = ref<API.ShoppingListVO | undefined>()

// 筛选和搜索
const searchKeyword = ref('')
const filterStatus = ref<number | ''>('')
const filterCategory = ref('')
const viewMode = ref<'list' | 'category'>('list')

// 分页配置
const paginationConfig: TablePaginationConfig = reactive({
  current: 1,
  pageSize: 10,
  total: 0,
  showSizeChanger: true,
  showQuickJumper: true,
  showTotal: (total: number) => `共 ${total} 项`,
  onChange: (page: number, size: number) => {
    paginationConfig.current = page
    paginationConfig.pageSize = size
    loadShoppingList()
  }
})

// 计算属性
const categorizedList = computed(() => {
  const grouped: Record<string, API.ShoppingListVO[]> = {}
  shoppingList.value.forEach(item => {
    const category = item.ingredientCategory || 'other'
    if (!grouped[category]) {
      grouped[category] = []
    }
    grouped[category].push(item)
  })
  return grouped
})

// 工具方法
const getCategoryColor = (category: string) => {
  const colors: Record<string, string> = {
    main: 'red',
    auxiliary: 'orange',
    seasoning: 'green',
    other: 'default'
  }
  return colors[category] || 'default'
}

const getCategoryText = (category: string) => {
  const texts: Record<string, string> = {
    main: '主料',
    auxiliary: '辅料', 
    seasoning: '调料',
    other: '其他'
  }
  return texts[category] || '其他'
}

// 数据加载方法
const loadShoppingList = async () => {
  loading.value = true
  try {
    const params: API.ShoppingListQueryRequest = {
      current: paginationConfig.current || 1,
      pageSize: paginationConfig.pageSize || 10
    }
    
    if (searchKeyword.value) {
      params.ingredientName = searchKeyword.value
    }
    
    if (filterStatus.value !== '') {
      params.isPurchased = filterStatus.value as number
    }
    
    if (filterCategory.value) {
      params.ingredientCategory = filterCategory.value
    }

    const response = await listShoppingListByPage(params)
    
    if (response.data.code === 0 && response.data.data) {
      shoppingList.value = response.data.data.records || []
      paginationConfig.total = response.data.data.total || 0
      console.log('🔍 购物清单API响应:', shoppingList.value)
    }
  } catch (error) {
    message.error('加载购物清单失败')
    console.error('Load shopping list error:', error)
  } finally {
    loading.value = false
  }
}

// 加载统计数据
const loadStatistics = async () => {
  try {
    const response = await getShoppingListStatistics()
    if (response.data.code === 0 && response.data.data) {
      statistics.value = response.data.data
    }
  } catch (error) {
    console.error('Load statistics error:', error)
  }
}

// 事件处理方法
const handleSearch = () => {
  paginationConfig.current = 1
  loadShoppingList()
}

const handleFilter = () => {
  paginationConfig.current = 1
  loadShoppingList()
}

const toggleSelection = (itemId: number) => {
  const index = selectedItems.value.indexOf(itemId)
  if (index > -1) {
    selectedItems.value.splice(index, 1)
  } else {
    selectedItems.value.push(itemId)
  }
}

const handleTogglePurchaseStatus = async (item: API.ShoppingListVO) => {
  try {
    await togglePurchaseStatusApi({
      id: item.id!
    })
    
    // 更新本地状态
    item.isPurchased = item.isPurchased === 1 ? 0 : 1
    
    message.success(`已标记为${item.isPurchased === 1 ? '已购买' : '待购买'}`)
    
    // 重新加载统计信息
    loadStatistics()
  } catch (error) {
    message.error('更新状态失败')
    console.error('Toggle purchase status error:', error)
  }
}

const editItem = (item: API.ShoppingListVO) => {
  editingItem.value = item
  showAddModal.value = true
}

const deleteItem = async (item: API.ShoppingListVO) => {
  try {
    await deleteShoppingListItem({
      id: item.id!
    })
    
    message.success('删除成功')
    loadShoppingList()
    loadStatistics()
  } catch (error) {
    message.error('删除失败')
    console.error('Delete item error:', error)
  }
}

const batchMarkPurchased = async () => {
  if (selectedItems.value.length === 0) return
  
  try {
    await batchUpdatePurchaseStatus({
      ids: selectedItems.value,
      isPurchased: 1
    })
    
    message.success(`已标记 ${selectedItems.value.length} 项为已购买`)
    selectedItems.value = []
    loadShoppingList()
    loadStatistics()
  } catch (error) {
    message.error('批量更新失败')
    console.error('Batch mark purchased error:', error)
  }
}

const batchMarkUnpurchased = async () => {
  if (selectedItems.value.length === 0) return
  
  try {
    await batchUpdatePurchaseStatus({
      ids: selectedItems.value,
      isPurchased: 0
    })
    
    message.success(`已标记 ${selectedItems.value.length} 项为待购买`)
    selectedItems.value = []
    loadShoppingList()
    loadStatistics()
  } catch (error) {
    message.error('批量更新失败')
    console.error('Batch mark unpurchased error:', error)
  }
}

const batchDelete = async () => {
  if (selectedItems.value.length === 0) return
  
  try {
    await batchDeleteShoppingListItems({
      ids: selectedItems.value
    })
    
    message.success(`已删除 ${selectedItems.value.length} 项`)
    selectedItems.value = []
    loadShoppingList()
    loadStatistics()
  } catch (error) {
    message.error('批量删除失败')
    console.error('Batch delete error:', error)
  }
}

const clearPurchased = async () => {
  clearingPurchased.value = true
  try {
    const response = await clearPurchasedItems()
    const clearedCount = response.data.code === 0 ? (response.data.data || 0) : 0
    
    if (clearedCount > 0) {
      message.success(`已清除 ${clearedCount} 项已购买商品`)
      loadShoppingList()
      loadStatistics()
    } else {
      message.info('没有已购买的商品需要清除')
    }
  } catch (error) {
    message.error('清除已购买商品失败')
    console.error('Clear purchased error:', error)
  } finally {
    clearingPurchased.value = false
  }
}

const handleModalSuccess = () => {
  showAddModal.value = false
  editingItem.value = undefined
  loadShoppingList()
  loadStatistics()
}

// 生命周期
onMounted(async () => {
  // 确保用户已登录
  if (!userStore.loginUser) {
    try {
      await userStore.fetchLoginUser()
    } catch (error) {
      message.error('请先登录')
      return
    }
  }
  
  if (userStore.loginUser) {
    loadShoppingList()
    loadStatistics()
  } else {
    message.warning('请先登录')
  }
})

// 监听筛选条件变化
watch([searchKeyword, filterStatus, filterCategory], () => {
  handleFilter()
}, { deep: true })
</script>

<style scoped lang="less">
.shopping-list-page {
  padding: 16px;
  min-height: calc(100vh - 100px);
  
  @media (max-width: 768px) {
    padding: 12px;
  }
}

.page-header {
  margin-bottom: 24px;
  
  .header-content {
    display: flex;
    justify-content: space-between;
    align-items: flex-start;
    margin-bottom: 16px;
    flex-wrap: wrap;
    gap: 16px;
    
    @media (max-width: 768px) {
      flex-direction: column;
      align-items: stretch;
    }
  }
  
  .title-section {
    display: flex;
    align-items: center;
    gap: 12px;
    flex-wrap: wrap;
    
    .page-title {
      margin: 0;
      display: flex;
      align-items: center;
      gap: 8px;
      font-size: 24px;
      
      @media (max-width: 768px) {
        font-size: 20px;
      }
      
      .title-icon {
        color: #1890ff;
      }
    }
  }
  
  .action-buttons {
    display: flex;
    gap: 8px;
    flex-wrap: wrap;
    
    @media (max-width: 768px) {
      width: 100%;
      justify-content: space-between;
    }
    
    // 修复按钮图标与文字对齐问题
    // .add-btn, .clear-btn {
    //   // 确保图标与文字垂直居中对齐
    //   :deep(.ant-btn-icon) {
    //     vertical-align: middle;
    //     display: inline-flex;
    //     align-items: center;
    //     justify-content: center;
    //   }
      
    //   // 统一图标样式
    //   :deep(.anticon) {
    //     vertical-align: middle;
    //     line-height: 1;
    //     font-size: 14px; // 确保图标大小一致
    //   }
      
    //   // 移动端适配
    //   @media (max-width: 576px) {
    //     :deep(.anticon) {
    //       font-size: 13px;
    //     }
    //   }
    // }
  }
}

.statistics-cards {
  .stat-card {
    text-align: center;
    
    :deep(.ant-statistic-content) {
      color: #262626;
    }
  }
}

.filter-section {
  background: #fafafa;
  padding: 16px;
  border-radius: 8px;
  margin-bottom: 24px;
  
  .view-toggle {
    display: flex;
    justify-content: flex-end;
    
    @media (max-width: 768px) {
      justify-content: center;
    }
  }
}

.content-area {
  .list-view {
    .shopping-item {
      cursor: pointer;
      transition: all 0.3s;
      border: 1px solid transparent;
      border-radius: 8px;
      padding: 8px;
      margin-bottom: 8px;
      
      &:hover {
        background-color: #f5f5f5;
        border-color: #d9d9d9;
      }
      
      &.purchased {
        opacity: 0.6;
        background-color: #f6ffed;
        
        .completed-text {
          text-decoration: line-through;
          color: #8c8c8c;
        }
      }
      
      .item-title {
        display: flex;
        align-items: center;
        gap: 8px;
        flex-wrap: wrap;
      }
      
      .item-details {
        display: flex;
        gap: 16px;
        flex-wrap: wrap;
        
        .quantity {
          font-weight: 500;
          color: #1890ff;
        }
        
        .note {
          color: #8c8c8c;
          font-style: italic;
        }
      }
      
      .category-tag {
        font-size: 12px;
      }
      
      .status-tag {
        display: flex;
        align-items: center;
        gap: 4px;
      }
    }
  }
  
  .category-view {
    .category-card {
      height: 100%;
      
      .category-items {
        max-height: 400px;
        overflow-y: auto;
      }
      
      .category-item {
        display: flex;
        align-items: center;
        justify-content: space-between;
        padding: 8px;
        border: 1px solid #f0f0f0;
        border-radius: 6px;
        margin-bottom: 8px;
        cursor: pointer;
        transition: all 0.3s;
        
        &:hover {
          background-color: #f5f5f5;
          border-color: #d9d9d9;
        }
        
        &.purchased {
          opacity: 0.6;
          background-color: #f6ffed;
          
          .completed-text {
            text-decoration: line-through;
            color: #8c8c8c;
          }
        }
        
        .item-content {
          display: flex;
          align-items: center;
          gap: 8px;
          flex: 1;
          min-width: 0;
          
          .item-checkbox {
            flex-shrink: 0;
          }
          
          .item-info {
            flex: 1;
            min-width: 0;
            
            .item-name {
              font-weight: 500;
              font-size: 14px;
              line-height: 1.4;
              word-break: break-word;
            }
            
            .item-quantity {
              color: #1890ff;
              font-size: 12px;
              margin-top: 2px;
            }
            
            .item-note {
              color: #8c8c8c;
              font-size: 12px;
              font-style: italic;
              margin-top: 2px;
              word-break: break-word;
            }
          }
          
          .item-actions {
            display: flex;
            gap: 2px;
            flex-shrink: 0;
            opacity: 0;
            transition: opacity 0.3s;
          }
        }
        
        &:hover .item-actions {
          opacity: 1;
        }
        
        .item-status-indicator {
          flex-shrink: 0;
          margin-left: 8px;
          
          .purchased-icon {
            color: #52c41a;
          }
          
          .pending-icon {
            color: #faad14;
          }
        }
      }
    }
  }
}

.empty-state {
  padding: 40px;
  text-align: center;
}

.danger-item {
  color: #ff4d4f !important;
}

// 响应式调整
@media (max-width: 576px) {
  .shopping-list-page {
    padding: 8px;
  }
  
  .page-header .header-content {
    gap: 12px;
  }
  
  .filter-section {
    padding: 12px;
  }
  
  .statistics-cards {
    .ant-col {
      margin-bottom: 8px;
    }
  }
  
  .category-view .category-item {
    .item-content {
      flex-direction: column;
      align-items: flex-start;
      gap: 4px;
      
      .item-info {
        width: 100%;
      }
      
      .item-actions {
        opacity: 1;
        align-self: flex-end;
      }
    }
  }
}
</style>
