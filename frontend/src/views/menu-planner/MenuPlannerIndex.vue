<template>
  <div class="menu-planner-index">
    <!-- 页面标题 -->
    <a-page-header
      title="智能菜单规划"
      sub-title="根据场景和偏好，AI为您推荐最优菜单（需要至少10道菜谱才能使用）"
      @back="handleBack"
    >
      <template #extra>
        <a-button @click="handleViewHistory" v-if="false">
          <span><HistoryOutlined /></span>
          历史记录
        </a-button>
      </template>
    </a-page-header>

    <div class="content-wrapper">
      <a-card class="scenario-card" :bordered="false">
        <!-- 场景选择 -->
        <div class="section">
          <h3 class="section-title">
            <RadarChartOutlined class="title-icon" />
            选择场景
          </h3>
          <a-row :gutter="[16, 16]">
            <a-col
              v-for="scenario in scenarioOptions"
              :key="scenario.value"
              :xs="12"
              :sm="12"
              :md="8"
              :lg="6"
            >
              <a-card
                hoverable
                class="scenario-option-card"
                :class="{ selected: selectedScenario === scenario.value }"
                @click="selectedScenario = scenario.value"
              >
                <div class="scenario-content">
                  <component :is="scenario.icon" class="scenario-icon" />
                  <div class="scenario-name">{{ scenario.label }}</div>
                  <div class="scenario-desc">{{ scenario.description }}</div>
                </div>
              </a-card>
            </a-col>
          </a-row>

          <!-- 自定义场景 -->
          <a-collapse
            v-model:activeKey="customScenarioExpanded"
            :bordered="false"
            class="custom-scenario-collapse"
          >
            <a-collapse-panel key="custom" header="自定义场景">
              <a-input
                v-model:value="customScenario"
                placeholder="例如：周末家庭聚餐、朋友小酌、宝宝辅食..."
                :maxlength="50"
                show-count
                allow-clear
              />
            </a-collapse-panel>
          </a-collapse>
        </div>

        <a-divider />

        <!-- 基本信息 -->
        <div class="section">
          <h3 class="section-title">
            <TeamOutlined class="title-icon" />
            基本信息
          </h3>
          <a-row :gutter="[24, 16]">
            <a-col :xs="24" :sm="12" :md="8">
              <div class="form-item">
                <label class="form-label">
                  用餐人数
                  <span class="required">*</span>
                </label>
                <a-input-number
                  v-model:value="peopleCount"
                  :min="1"
                  :max="10"
                  :step="1"
                  class="full-width"
                  placeholder="请输入人数"
                />
              </div>
            </a-col>
            <a-col :xs="24" :sm="12" :md="8">
              <div class="form-item">
                <label class="form-label">菜品数量</label>
                <a-input-number
                  v-model:value="dishCount"
                  :min="2"
                  :step="1"
                  class="full-width"
                  placeholder="默认3-4道"
                />
              </div>
            </a-col>
            <a-col :xs="24" :sm="12" :md="8">
              <div class="form-item">
                <label class="form-label">目标时长（分钟）</label>
                <a-input-number
                  v-model:value="targetMinutes"
                  :min="15"
                  :max="180"
                  :step="5"
                  class="full-width"
                  placeholder="可选"
                />
              </div>
            </a-col>
          </a-row>
        </div>

        <a-divider />

        <!-- 饮食偏好 -->
        <div class="section">
          <h3 class="section-title">
            <StarOutlined class="title-icon" />
            饮食偏好
            <span class="optional-hint">（可选）</span>
          </h3>

          <!-- 忌口 -->
          <div class="preference-group">
            <label class="preference-label">忌口食材</label>
            <a-select
              v-model:value="avoidIngredients"
              mode="tags"
              placeholder="选择或输入忌口食材"
              :options="avoidOptions"
              class="preference-select"
              :maxTagCount="5"
            />
          </div>

          <!-- 口味 -->
          <div class="preference-group">
            <label class="preference-label">口味偏好</label>
            <a-checkbox-group
              v-model:value="tastePreferences"
              :options="tasteOptions"
              class="preference-checkbox-group"
            />
          </div>

          <!-- 烹饪方式 -->
          <div class="preference-group">
            <label class="preference-label">烹饪方式</label>
            <a-checkbox-group
              v-model:value="cookingMethods"
              :options="cookingMethodOptions"
              class="preference-checkbox-group"
            />
          </div>
        </div>

        <a-divider />

        <!-- 操作按钮 -->
        <div class="action-section">
          <a-space size="large">
            <a-button
              type="primary"
              size="large"
              :loading="isGenerating"
              :disabled="!isFormValid || !isRecipeSufficient"
              @click="handleGenerate"
            >
              <span><ThunderboltOutlined /></span>
              智能生成菜单
            </a-button>
            <a-button size="large" @click="handleReset">
              <span><RedoOutlined /></span>
              重置
            </a-button>
          </a-space>

          <!-- 提示信息 -->
          <div v-if="!isFormValid" class="validation-hint">
            <ExclamationCircleOutlined />
            请至少选择一个场景并填写用餐人数
          </div>
          <div v-else-if="!isRecipeSufficient" class="validation-hint" style="margin-top:8px;">
            <ExclamationCircleOutlined />
            您的菜谱库当前共有 {{ recipeCount }} 道菜，至少需要 10 道菜才能使用智能菜单规划功能。<a @click.prevent="() => { router.push('/recipes') }">去学习更多菜谱 →</a>
          </div>
        </div>
      </a-card>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { message } from 'ant-design-vue'
import {
  RadarChartOutlined,
  TeamOutlined,
  StarOutlined,
  ThunderboltOutlined,
  RedoOutlined,
  ExclamationCircleOutlined,
  HistoryOutlined,
  HomeOutlined,
  UserOutlined,
  HeartOutlined,
  CoffeeOutlined,
  GiftOutlined,
  FireOutlined,
} from '@ant-design/icons-vue'
import { useMenuPlannerStore } from '@/stores/menuPlannerStore'

const router = useRouter()
const route = useRoute()
const menuPlannerStore = useMenuPlannerStore()

// ==================== 场景选项 ====================

const scenarioOptions = [
  {
    value: 'daily',
    label: '家常日常',
    description: '简单快手，营养均衡',
    icon: HomeOutlined,
  },
  {
    value: 'solo',
    label: '一人食',
    description: '一人份量，方便省时',
    icon: UserOutlined,
  },
  {
    value: 'healthy',
    label: '健康减脂',
    description: '低油低盐，健康优先',
    icon: HeartOutlined,
  },
  {
    value: 'gathering',
    label: '朋友聚会',
    description: '丰盛硬菜，气氛热闹',
    icon: CoffeeOutlined,
  },
  {
    value: 'festival',
    label: '节庆宴请',
    description: '传统大菜，隆重庆典',
    icon: GiftOutlined,
  },
  {
    value: 'spicy',
    label: '川湘重味',
    description: '麻辣鲜香，口味浓郁',
    icon: FireOutlined,
  },
]

// ==================== 表单数据 ====================

const selectedScenario = ref<string>('')
const customScenarioExpanded = ref<string[]>([])
const customScenario = ref<string>('')
const peopleCount = ref<number>(3)
const dishCount = ref<number>(4)
const targetMinutes = ref<number | undefined>(undefined)
const avoidIngredients = ref<string[]>([])
const tastePreferences = ref<string[]>([])
const cookingMethods = ref<string[]>([])

// ==================== 选项数据 ====================

const avoidOptions = [
  { label: '香菜', value: '香菜' },
  { label: '花生', value: '花生' },
  { label: '海鲜', value: '海鲜' },
  { label: '牛奶', value: '牛奶' },
  { label: '鸡蛋', value: '鸡蛋' },
  { label: '豆制品', value: '豆制品' },
  { label: '辣椒', value: '辣椒' },
  { label: '葱姜蒜', value: '葱姜蒜' },
]

const tasteOptions = [
  { label: '清淡', value: 'light' },
  { label: '微辣', value: 'mild-spicy' },
  { label: '中辣', value: 'medium-spicy' },
  { label: '重辣', value: 'very-spicy' },
  { label: '麻辣', value: 'numbing-spicy' },
  { label: '咸鲜', value: 'salty' },
  { label: '酸甜', value: 'sweet-sour' },
]

const cookingMethodOptions = [
  { label: '蒸', value: 'steam' },
  { label: '煮', value: 'boil' },
  { label: '炒', value: 'stir-fry' },
  { label: '煎', value: 'pan-fry' },
  { label: '炸', value: 'deep-fry' },
  { label: '烤', value: 'roast' },
  { label: '炖', value: 'stew' },
  { label: '焖', value: 'braise' },
]

// ==================== 加载状态 ====================

const isGenerating = computed(() => menuPlannerStore.isGeneratingMenu)

// 用户菜谱数量（从 store 缓存中读取）
const recipeCount = computed(() => menuPlannerStore.userRecipes?.length || 0)
const isRecipeSufficient = computed(() => {
  // 必须加载完成且数量达标
  if (!menuPlannerStore.recipesLoaded) return false
  return recipeCount.value >= 10
})

// 监听用户ID变化，确保切换账号后刷新数据
watch(() => menuPlannerStore.currentUserId, (newVal) => {
  // 只要ID变化（包括变为null），都尝试重新加载（loadUserRecipes内部会处理null的情况）
  menuPlannerStore.loadUserRecipes().catch(e => console.debug('Reload recipes failed', e))
})

onMounted(async () => {
  // 检查是否有 skipRedirect 查询参数，如果有则不自动跳转
  const skipRedirect = route.query.edit === 'true'
  
  if (!skipRedirect) {
    // 检查是否有已保存的优化流程，如果有则跳转到流程页面
    if (menuPlannerStore.hasOptimizedFlow) {
      router.replace('/menu-planner/flow')
      return
    }
    
    // 检查是否有已保存的菜单，如果有则跳转到菜单页面
    if (menuPlannerStore.hasMenuPlan) {
      router.replace('/menu-planner/menu')
      return
    }
  }

  // 尝试加载用户菜谱到缓存（store 内部会做防抖/缓存）
  try {
    await menuPlannerStore.loadUserRecipes()
  } catch (e) {
    console.debug('loadUserRecipes failed (ignored)', e)
  }
})

// ==================== 表单验证 ====================

const isFormValid = computed(() => {
  const hasScenario = selectedScenario.value !== '' || customScenario.value.trim() !== ''
  const hasPeople = peopleCount.value >= 1 && peopleCount.value <= 10
  return hasScenario && hasPeople
})

// ==================== 事件处理 ====================

const handleBack = () => {
  router.back()
}

const handleViewHistory = () => {
  message.info('历史记录功能开发中')
}

const handleReset = () => {
  selectedScenario.value = ''
  customScenario.value = ''
  customScenarioExpanded.value = []
  peopleCount.value = 3
  dishCount.value = 4
  targetMinutes.value = undefined
  avoidIngredients.value = []
  tastePreferences.value = []
  cookingMethods.value = []
  menuPlannerStore.clearAll()
}

const handleGenerate = async () => {
  if (!isFormValid.value) {
    message.warning('请完善必填信息')
    return
  }

  // 确定场景文本
  let sceneText = ''
  if (customScenario.value.trim()) {
    sceneText = customScenario.value.trim()
  } else {
    const scenario = scenarioOptions.find(s => s.value === selectedScenario.value)
    sceneText = scenario?.label || '家常日常'
  }

  // 构建配置
  const config = {
    scene: sceneText,
    people: peopleCount.value,
    count: dishCount.value,
    targetMinutes: targetMinutes.value,
    preferences: {
      avoid: avoidIngredients.value.length > 0 ? avoidIngredients.value : undefined,
      taste: tastePreferences.value.length > 0 ? tastePreferences.value : undefined,
      methods: cookingMethods.value.length > 0 ? cookingMethods.value : undefined,
    },
  }

  // 调用store生成菜单
  const success = await menuPlannerStore.generateMenu(config)

  if (success) {
    message.success('菜单生成成功！')
    // 跳转到菜单展示页
    router.push('/menu-planner/menu')
  } else {
    message.error(menuPlannerStore.menuError || '菜单生成失败，请稍后重试')
  }
}
</script>

<style scoped lang="less">
.menu-planner-index {
  min-height: 100vh;
  background: #f0f2f5;
  padding-bottom: 24px;

  .content-wrapper {
    max-width: 1200px;
    margin: 0 auto;
    padding: 0 16px;
  }

  .scenario-card {
    margin-top: 16px;
    border-radius: 8px;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  }

  // 章节标题
  .section {
    margin-bottom: 24px;

    &:last-child {
      margin-bottom: 0;
    }
  }

  .section-title {
    font-size: 18px;
    font-weight: 600;
    margin-bottom: 16px;
    display: flex;
    align-items: center;
    color: rgba(0, 0, 0, 0.88);

    .title-icon {
      margin-right: 8px;
      font-size: 20px;
      color: #1890ff;
    }

    .optional-hint {
      font-size: 14px;
      font-weight: normal;
      color: rgba(0, 0, 0, 0.45);
      margin-left: 8px;
    }
  }

  // 场景选项卡片
  .scenario-option-card {
    height: 140px;
    border-radius: 8px;
    border: 2px solid transparent;
    transition: all 0.3s;
    cursor: pointer;

    &:hover {
      border-color: #1890ff;
      box-shadow: 0 4px 12px rgba(24, 144, 255, 0.15);
    }

    &.selected {
      border-color: #1890ff;
      background: #e6f7ff;
      box-shadow: 0 4px 12px rgba(24, 144, 255, 0.2);
    }

    :deep(.ant-card-body) {
      height: 100%;
      padding: 16px;
    }
  }

  .scenario-content {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    height: 100%;
    text-align: center;
  }

  .scenario-icon {
    font-size: 32px;
    color: #1890ff;
    margin-bottom: 8px;
  }

  .scenario-name {
    font-size: 16px;
    font-weight: 600;
    margin-bottom: 4px;
    color: rgba(0, 0, 0, 0.88);
  }

  .scenario-desc {
    font-size: 12px;
    color: rgba(0, 0, 0, 0.45);
  }

  // 自定义场景
  .custom-scenario-collapse {
    margin-top: 16px;
    background: #fafafa;

    :deep(.ant-collapse-header) {
      font-weight: 500;
    }
  }

  // 表单项
  .form-item {
    .form-label {
      display: block;
      margin-bottom: 8px;
      font-weight: 500;
      color: rgba(0, 0, 0, 0.88);

      .required {
        color: #ff4d4f;
        margin-left: 4px;
      }
    }

    .full-width {
      width: 100%;
    }
  }

  // 偏好设置
  .preference-group {
    margin-bottom: 20px;

    &:last-child {
      margin-bottom: 0;
    }
  }

  .preference-label {
    display: block;
    margin-bottom: 8px;
    font-weight: 500;
    color: rgba(0, 0, 0, 0.88);
  }

  .preference-select {
    width: 100%;
  }

  .preference-checkbox-group {
    display: flex;
    flex-wrap: wrap;
    gap: 8px 16px;

    :deep(.ant-checkbox-wrapper) {
      margin: 0;
    }
  }

  // 操作区域
  .action-section {
    text-align: center;
    padding-top: 8px;

    .validation-hint {
      margin-top: 16px;
      color: #faad14;
      font-size: 14px;

      .anticon {
        margin-right: 4px;
      }
    }
  }

  // 响应式调整
  @media (max-width: 768px) {
    .scenario-option-card {
      height: 120px;
    }

    .scenario-icon {
      font-size: 28px;
    }

    .scenario-name {
      font-size: 14px;
    }

    .section-title {
      font-size: 16px;
    }
  }
}
</style>
