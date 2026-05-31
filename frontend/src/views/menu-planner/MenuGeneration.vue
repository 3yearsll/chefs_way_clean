<template>
  <div class="menu-generation-page">
    <!-- 页面标题 -->
    <a-page-header
      title="智能菜单生成"
      :sub-title="scenarioDescription"
      @back="handleBack"
    >
      <template #extra>
        <a-space>
          <a-button @click="handleRegenerate" :loading="isGenerating">
            <span><ReloadOutlined />
            重新生成
            
            </span>
          </a-button>
          <a-button type="primary" @click="handleConfirm" :disabled="menuItems.length === 0">
            <span><CheckOutlined /> 确认菜单</span>
           
          </a-button>
        </a-space>
      </template>
    </a-page-header>

    <div class="content-wrapper">
      <!-- 加载状态 -->
      <div v-if="isGenerating" class="loading-container">
        <a-spin size="large" tip="AI正在为您生成最优菜单...">
          <div class="loading-placeholder"></div>
        </a-spin>
      </div>

      <!-- 错误提示 -->
      <a-alert
        v-else-if="menuError"
        type="error"
        :message="menuError"
        show-icon
        closable
        @close="menuPlannerStore.clearErrors()"
        style="margin-bottom: 16px"
      >
        <template #description>
          <a-button type="link" size="small" @click="handleRegenerate">
            点击重试
          </a-button>
        </template>
      </a-alert>

      <!-- 菜单列表 -->
      <div v-else-if="menuItems.length > 0" class="menu-list">
        <!-- 统计信息卡片 -->
        <a-card class="stats-card" :bordered="false">
          <a-row :gutter="16">
            <a-col :xs="12" :sm="6">
              <a-statistic title="菜品数量" :value="menuItems.length" suffix="道" />
            </a-col>
            <a-col :xs="12" :sm="6">
              <a-statistic title="预计总时长" :value="totalEstMinutes" suffix="分钟" />
            </a-col>
            <a-col :xs="12" :sm="6">
              <a-statistic title="用餐人数" :value="peopleCount" suffix="人" />
            </a-col>
            <a-col :xs="12" :sm="6">
              <a-statistic title="本地菜谱" :value="localRecipeCount" :suffix="`/ ${menuItems.length}`" />
            </a-col>
          </a-row>
        </a-card>

        <!-- 菜单项列表 -->
        <a-row :gutter="[16, 16]" style="margin-top: 16px">
          <a-col
            v-for="(item, index) in menuItems"
            :key="index"
            :xs="24"
            :sm="12"
            :lg="8"
          >
            <a-card
              hoverable
              class="menu-item-card"
              :class="{ 'local-recipe': item.matchedLocalRecipeId }"
            >
              <!-- 卡片标题 -->
              <template #title>
                <div class="card-title">
                  <span class="dish-name">{{ item.name }}</span>
                  <a-tag
                    v-if="item.matchedLocalRecipeId"
                    color="green"
                    class="local-tag"
                  >
                    <CheckCircleOutlined />
                    本地菜谱
                  </a-tag>
                </div>
              </template>

              <!-- 操作按钮 -->
              <template #extra>
                <a-dropdown>
                  <a-button type="text" size="small">
                    <MoreOutlined />
                  </a-button>
                  <template #overlay>
                    <a-menu>
                      <a-menu-item key="replace" @click="handleReplace(index)">
                        <SwapOutlined />
                        替换此菜
                      </a-menu-item>
                      <a-menu-item key="delete" danger @click="handleDelete(index)">
                        <DeleteOutlined />
                        移除
                      </a-menu-item>
                    </a-menu>
                  </template>
                </a-dropdown>
              </template>

              <!-- 卡片内容 -->
              <div class="menu-item-content">
                <!-- 描述 -->
                <p v-if="item.desc" class="description">
                  {{ item.desc }}
                </p>

                <!-- 信息标签 -->
                <div class="info-tags">
                  <!-- 预计时长 -->
                  <a-tag v-if="item.estimatedMinutes && item.estimatedMinutes > 0" color="blue">
                    <ClockCircleOutlined />
                    {{ item.estimatedMinutes }}分钟
                  </a-tag>
                  <a-tag v-else color="default">
                    <ClockCircleOutlined />
                    未填写
                  </a-tag>

                  <!-- 自定义标签 -->
                  <a-tag
                    v-for="tag in (item.tags || []).slice(0, 3)"
                    :key="tag"
                  >
                    {{ tag }}
                  </a-tag>

                  <!-- 更多标签提示 -->
                  <a-tag v-if="(item.tags || []).length > 3" color="default">
                    +{{ (item.tags || []).length - 3 }}
                  </a-tag>
                </div>

                <!-- 操作按钮组 -->
                <div class="action-buttons">
                  <a-space>
                    <a-button
                      v-if="item.matchedLocalRecipeId"
                      size="small"
                      @click="handleViewRecipe(item.matchedLocalRecipeId)"
                    >
                    <span>
                      <EyeOutlined />
                      查看详情

                    </span>
                    </a-button>
                    <a-button
                      size="small"
                      type="primary"
                      ghost
                      @click="handleReplace(index)"
                      :loading="replacingIndex === index"
                    >
                    <span>
                      <SwapOutlined />
                      替换

                    </span>
                      
                    </a-button>
                  </a-space>
                </div>
              </div>
            </a-card>
          </a-col>
        </a-row>

        <!-- 底部操作栏 -->
        <a-card class="action-card" :bordered="false">
          <div class="action-content">
            <div class="action-info">
              <InfoCircleOutlined class="info-icon" />
              <span>确认菜单后，可进行流程优化和生成购物清单</span>
            </div>
            <a-space size="large">
              <a-button size="large" @click="handleBack">
                <span>
                <LeftOutlined />
                返回修改

                </span>
              </a-button>
              <a-button
                type="primary"
                size="large"
                @click="handleConfirm"
                :disabled="menuItems.length === 0"
              >
              <span>
                <CheckOutlined />
                确认菜单，进入下一步
                  
                </span>
              </a-button>
            </a-space>
          </div>
        </a-card>
      </div>

      <!-- 空状态 -->
      <a-empty
        v-else
        description="暂无菜单数据，请返回重新生成"
        style="margin-top: 60px"
      >
        <a-button type="primary" @click="handleBack">
          <LeftOutlined />
          返回场景选择
        </a-button>
      </a-empty>
    </div>

    <!-- 菜谱选择 Modal -->
    <a-modal
      v-model:open="recipeSelectModalVisible"
      title="选择替换菜谱"
      :width="720"
      :footer="null"
      @cancel="handleCancelSelect"
    >
      <div class="recipe-select-modal">
        <!-- 搜索框 -->
        <a-input-search
          v-model:value="recipeSearchKeyword"
          placeholder="搜索菜谱名称或标签"
          style="margin-bottom: 16px"
          allow-clear
        />
        
        <!-- 菜谱列表 -->
        <div class="recipe-list-container">
          <a-spin :spinning="loadingRecipes">
            <a-list
              :data-source="filteredRecipes"
              :locale="{ emptyText: '暂无可用菜谱' }"
            >
              <template #renderItem="{ item }">
                <a-list-item 
                  class="recipe-list-item"
                  :class="{ 'is-in-menu': isRecipeInMenu(item.id) }"
                >
                  <a-list-item-meta :title="item.name">
                    <template #description>
                      <div class="recipe-meta">
                        <span v-if="item.totalTime" class="time-info">
                          <ClockCircleOutlined /> {{ item.totalTime }}分钟
                        </span>
                        <span v-if="item.tags && item.tags.length > 0" class="tags-info">
                          <a-tag v-for="tag in item.tags.slice(0, 3)" :key="tag" size="small">
                            {{ tag }}
                          </a-tag>
                        </span>
                      </div>
                    </template>
                  </a-list-item-meta>
                  <template #actions>
                    <a-button
                      type="primary"
                      size="small"
                      :disabled="isRecipeInMenu(item.id)"
                      @click="handleSelectRecipe(item)"
                    >
                      {{ isRecipeInMenu(item.id) ? '已在菜单中' : '选择' }}
                    </a-button>
                  </template>
                </a-list-item>
              </template>
            </a-list>
          </a-spin>
        </div>
      </div>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { message, Modal } from 'ant-design-vue'
import {
  ReloadOutlined,
  CheckOutlined,
  ExclamationCircleOutlined,
  CheckCircleOutlined,
  MoreOutlined,
  SwapOutlined,
  DeleteOutlined,
  ClockCircleOutlined,
  EyeOutlined,
  InfoCircleOutlined,
  LeftOutlined,
} from '@ant-design/icons-vue'
import { useMenuPlannerStore, type UserRecipeSimple } from '@/stores/menuPlannerStore'

const router = useRouter()
const menuPlannerStore = useMenuPlannerStore()

// ==================== 状态 ====================

const replacingIndex = ref<number | null>(null)

// 菜谱选择 Modal 相关状态
const recipeSelectModalVisible = ref(false)
const recipeSearchKeyword = ref('')
const loadingRecipes = ref(false)
const selectedReplaceIndex = ref<number | null>(null)

// ==================== 计算属性 ====================

const isGenerating = computed(() => menuPlannerStore.isGeneratingMenu)
const menuError = computed(() => menuPlannerStore.menuError)
const menuItems = computed(() => menuPlannerStore.menuPlan?.items || [])
const peopleCount = computed(() => menuPlannerStore.scenarioConfig?.people || 0)

const scenarioDescription = computed(() => {
  const config = menuPlannerStore.scenarioConfig
  if (!config) return ''
  
  const parts = [
    `场景：${config.scene}`,
    `${config.people}人份`,
  ]
  
  if (config.targetMinutes) {
    parts.push(`${config.targetMinutes}分钟`)
  }
  
  return parts.join(' · ')
})

const totalEstMinutes = computed(() => {
  return menuItems.value.reduce((sum, item) => {
    return sum + (item.estimatedMinutes || 0)
  }, 0)
})

const localRecipeCount = computed(() => {
  return menuItems.value.filter(item => item.matchedLocalRecipeId).length
})

// 过滤后的菜谱列表（根据搜索关键词）
const filteredRecipes = computed(() => {
  const recipes = menuPlannerStore.userRecipes || []
  const keyword = recipeSearchKeyword.value.trim().toLowerCase()
  
  if (!keyword) {
    return recipes
  }
  
  return recipes.filter(recipe => {
    const nameMatch = recipe.name.toLowerCase().includes(keyword)
    const tagMatch = recipe.tags?.some(tag => tag.toLowerCase().includes(keyword))
    return nameMatch || tagMatch
  })
})

// 检查菜谱是否已在当前菜单中
const isRecipeInMenu = (recipeId: number) => {
  return menuItems.value.some(item => 
    item.matchedLocalRecipeId === String(recipeId)
  )
}

// ==================== 事件处理 ====================

const handleBack = () => {
  // 固定返回到场景选择页，避免从购物清单等入口进入时退回上一路径
  router.push('/menu-planner')
}

const handleRegenerate = async () => {
  Modal.confirm({
    title: '确认重新生成？',
    content: '当前菜单将被替换为新的菜单方案',
    okText: '确认',
    cancelText: '取消',
    onOk: async () => {
      const success = await menuPlannerStore.generateMenu()
      if (success) {
        message.success('菜单重新生成成功！')
      } else {
        message.error(menuPlannerStore.menuError || '生成失败')
      }
    },
  })
}

const handleReplace = async (index: number) => {
  // 保存要替换的索引
  selectedReplaceIndex.value = index
  recipeSearchKeyword.value = ''
  
  // 加载用户菜谱（如果还没加载）
  loadingRecipes.value = true
  try {
    await menuPlannerStore.loadUserRecipes()
  } finally {
    loadingRecipes.value = false
  }
  
  // 显示选择 Modal
  recipeSelectModalVisible.value = true
}

// 取消选择
const handleCancelSelect = () => {
  recipeSelectModalVisible.value = false
  selectedReplaceIndex.value = null
  recipeSearchKeyword.value = ''
}

// 选择菜谱进行替换
const handleSelectRecipe = (recipe: UserRecipeSimple) => {
  if (selectedReplaceIndex.value === null) return
  
  const oldItem = menuItems.value[selectedReplaceIndex.value]
  const success = menuPlannerStore.manualReplaceMenuItem(selectedReplaceIndex.value, recipe)
  
  if (success) {
    message.success(`已将「${oldItem.name}」替换为「${recipe.name}」`)
    handleCancelSelect()
  } else {
    message.error('替换失败')
  }
}

const handleDelete = (index: number) => {
  const item = menuItems.value[index]
  
  Modal.confirm({
    title: `移除「${item.name}」？`,
    content: '确认从菜单中移除此菜品',
    okText: '确认移除',
    cancelText: '取消',
    okType: 'danger',
    onOk: () => {
      const success = menuPlannerStore.removeMenuItem(index)
      if (success) {
        message.success('已移除')
      } else {
        message.error('移除失败')
      }
    },
  })
}

const handleViewRecipe = (recipeId: string) => {
  // 跳转到菜谱详情页
  router.push(`/recipe/${recipeId}`)
}

const handleConfirm = () => {
  if (menuItems.value.length === 0) {
    message.warning('菜单为空，无法继续')
    return
  }
  
  // 检查是否有本地菜谱ID（流程优化需要）
  const localRecipes = menuItems.value.filter(item => item.matchedLocalRecipeId)
  if (localRecipes.length === 0) {
    message.warning('当前菜单都是外部推荐菜品，无法进行流程优化。请保存菜谱后再试。')
    return
  }
  
  // 跳转到流程优化页
  router.push('/menu-planner/flow')
}
</script>

<style scoped lang="less">
.menu-generation-page {
  min-height: 100vh;
  background: #f0f2f5;
  padding-bottom: 24px;

  .content-wrapper {
    max-width: 1400px;
    margin: 0 auto;
    padding: 0 16px;
  }

  // 加载状态
  .loading-container {
    display: flex;
    justify-content: center;
    align-items: center;
    min-height: 400px;

    .loading-placeholder {
      height: 100px;
    }
  }

  // 统计卡片
  .stats-card {
    margin-top: 16px;
    border-radius: 8px;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);

    :deep(.ant-statistic-title) {
      font-size: 14px;
      color: rgba(0, 0, 0, 0.65);
    }

    :deep(.ant-statistic-content) {
      font-size: 24px;
      font-weight: 600;
      color: #1890ff;
    }
  }

  // 菜单项卡片
  .menu-item-card {
    height: 100%;
    border-radius: 8px;
    border: 2px solid transparent;
    transition: all 0.3s;

    &:hover {
      border-color: #1890ff;
      box-shadow: 0 4px 12px rgba(24, 144, 255, 0.15);
    }

    &.local-recipe {
      border-color: #52c41a;
      background: #f6ffed;
    }

    :deep(.ant-card-head) {
      border-bottom: 1px solid #f0f0f0;
      min-height: 48px;
    }

    :deep(.ant-card-body) {
      padding: 16px;
    }

    .card-title {
      display: flex;
      align-items: center;
      gap: 8px;

      .dish-name {
        font-size: 16px;
        font-weight: 600;
        color: rgba(0, 0, 0, 0.88);
      }

      .local-tag {
        margin: 0;
        font-size: 12px;
      }
    }
  }

  .menu-item-content {
    .description {
      margin-bottom: 12px;
      color: rgba(0, 0, 0, 0.65);
      font-size: 14px;
      line-height: 1.6;
    }

    .info-tags {
      display: flex;
      flex-wrap: wrap;
      gap: 8px;
      margin-bottom: 12px;
    }

    .action-buttons {
      margin-top: 12px;
      padding-top: 12px;
      border-top: 1px solid #f0f0f0;
    }
  }

  // 操作卡片
  .action-card {
    margin-top: 24px;
    border-radius: 8px;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);

    .action-content {
      display: flex;
      justify-content: space-between;
      align-items: center;
      flex-wrap: wrap;
      gap: 16px;

      .action-info {
        display: flex;
        align-items: center;
        gap: 8px;
        color: rgba(0, 0, 0, 0.65);
        font-size: 14px;

        .info-icon {
          color: #1890ff;
          font-size: 16px;
        }
      }
    }
  }

  // 响应式调整
  @media (max-width: 768px) {
    .stats-card {
      :deep(.ant-statistic-content) {
        font-size: 20px;
      }
    }

    .menu-item-card {
      .card-title {
        .dish-name {
          font-size: 14px;
        }
      }
    }

    .action-card {
      .action-content {
        flex-direction: column;
        align-items: stretch;

        .action-info {
          justify-content: center;
          text-align: center;
        }

        .ant-space {
          width: 100%;
          justify-content: center;

          :deep(.ant-space-item) {
            flex: 1;

            .ant-btn {
              width: 100%;
            }
          }
        }
      }
    }
  }
}

// 菜谱选择 Modal 样式
.recipe-select-modal {
  .recipe-list-container {
    max-height: 400px;
    overflow-y: auto;
    border: 1px solid #f0f0f0;
    border-radius: 8px;
    padding: 8px;
  }

  .recipe-list-item {
    padding: 12px;
    border-radius: 6px;
    transition: background-color 0.2s;

    &:hover {
      background-color: #fafafa;
    }

    &.is-in-menu {
      background-color: #f5f5f5;
      opacity: 0.7;
    }

    .recipe-meta {
      display: flex;
      align-items: center;
      gap: 12px;
      flex-wrap: wrap;

      .time-info {
        color: rgba(0, 0, 0, 0.45);
        font-size: 13px;
        display: flex;
        align-items: center;
        gap: 4px;
      }

      .tags-info {
        display: flex;
        gap: 4px;
        flex-wrap: wrap;

        :deep(.ant-tag) {
          margin: 0;
          font-size: 12px;
        }
      }
    }
  }
}
</style>
