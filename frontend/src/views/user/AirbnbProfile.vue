<template>
  <div class="airbnb-profile-layout">
    <a-layout>
      <!-- Global Header -->
      <GlobalHeader :hide-sider-toggle="true" back-to="/recipegallery" />
        
        <!-- Content Area -->
        <a-layout-content class="profile-page-content">
          <a-spin :spinning="loading" tip="加载中...">
            <div class="page-container">
              <!-- Left Sidebar -->
              <div class="sidebar">
                <h1 class="sidebar-title">个人资料</h1>
                
                <nav class="sidebar-nav">
                  <div class="nav-item" :class="{ active: activeTab === 'about' }" @click="activeTab = 'about'">
                    <div class="nav-icon-wrapper">
                      <user-outlined />
                    </div>
                    <span class="nav-text">关于我</span>
                  </div>
                  
                  <div class="nav-item" :class="{ active: activeTab === 'usage' }" @click="activeTab = 'usage'">
                    <div class="nav-icon-wrapper">
                      <line-chart-outlined />
                    </div>
                    <span class="nav-text">Token用量统计</span>
                  </div>
                </nav>
              </div>

              <!-- Vertical Divider -->
              <div class="vertical-divider"></div>

              <!-- Right Content -->
              <div class="main-content">
                <div v-if="activeTab === 'about'" class="profile-content-wrapper">
                  <!-- Header -->
                  <div class="header-section">
                    <h2 class="section-title">关于我</h2>
                    <button class="edit-button" @click="handleEdit">编辑</button>
                  </div>

                  <!-- Profile Card -->
                  <div class="profile-card">
                    <div class="card-layout">
                      <!-- Left: Avatar & Info -->
                      <div class="avatar-section">
                        <div class="avatar-wrapper">
                          <img 
                            :src="userAvatar" 
                            alt="Profile" 
                            class="avatar-image"
                          />
                        </div>
                        <h2 class="user-name">{{ userName }}</h2>
                        <p class="user-location">{{ userProfile }}</p>
                      </div>

                      <!-- Right: Stats -->
                      <div class="stats-section">
                        <div class="stat-item">
                          <span class="stat-label">菜谱数</span>
                          <div class="stat-value">
                            <span class="stat-count">{{ recipeCount }}</span>
                            <span class="stat-unit">道</span>
                          </div>
                        </div>
                        <div class="divider"></div>
                        <div class="stat-item">
                          <span class="stat-label">Token余量</span>
                          <div class="stat-value">
                            <span class="stat-count">{{ availableTokens }}</span>
                            <span class="stat-unit">个</span>
                          </div>
                        </div>
                        <div class="divider"></div>
                        <div class="stat-item">
                          <span class="stat-label">加入知食煮意</span>
                          <div class="stat-value">
                            <span class="stat-count">{{ joinedDays }}</span>
                            <span class="stat-unit">天</span>
                          </div>
                        </div>
                      </div>
                    </div>
                  </div>

                  <!-- Details List -->
                  <div class="details-list">
                    <div class="detail-item">
                      <div class="icon-wrapper">
                        <bulb-outlined />
                      </div>
                      <span class="detail-text">{{ userLevel }}</span>
                    </div>
                    
                    <div class="detail-item">
                      <div class="icon-wrapper">
                        <heart-outlined />
                      </div>
                      <span class="detail-text">我热衷于：{{ userPassion }}</span>
                    </div>

                    <div class="detail-item">
                      <div class="icon-wrapper">
                        <crown-outlined />
                      </div>
                      <span class="detail-text">{{ membershipLevel }}</span>
                    </div>

                    <!-- 本周新增菜谱（模拟数据，暂时隐藏）
                    <div class="detail-item">
                      <div class="icon-wrapper">
                        <thunderbolt-outlined />
                      </div>
                      <span class="detail-text">本周新增 {{ weeklyRecipes }} 道菜谱</span>
                    </div>
                    -->
                  </div>
                </div>

                <div v-else class="token-usage-wrapper">
                  <div class="header-section">
                    <div class="header-left">
                      <h2 class="section-title">Token用量统计</h2>
                      <span class="usage-range">近 {{ usageDays }} 天</span>
                    </div>
                  </div>

                  <div class="usage-summary">
                    <div class="summary-card">
                      <p class="summary-label">可用余额</p>
                      <p class="summary-value">{{ availableTokens }}</p>
                      <p class="summary-subtext">当前可用 Token</p>
                    </div>
                    <div class="summary-card">
                      <p class="summary-label">今日用量</p>
                      <p class="summary-value">{{ todayUsed }}</p>
                      <p class="summary-subtext">每日限额 {{ dailyLimit || '无限制' }}</p>
                    </div>
                    <div class="summary-card">
                      <p class="summary-label">本月用量</p>
                      <p class="summary-value">{{ monthUsed }}</p>
                      <p class="summary-subtext">已用 / 可用 {{ totalTokens || '--' }}</p>
                    </div>
                  </div>

                  <div class="usage-chart-card">
                    <div class="chart-header">
                      <div>
                        <p class="chart-title">用量趋势</p>
                        <p class="chart-desc">数据来源于真实调用记录</p>
                      </div>
                      <div class="chart-legend">
                        <span class="legend-dot"></span>
                        <span class="legend-text">日用量（Token）</span>
                      </div>
                    </div>

                    <div v-if="usageTrendChartData.length" class="chart-body">
                      <svg :width="chartWidth" :height="chartHeight" viewBox="0 0 700 260" role="img" aria-label="Token用量趋势">
                        <defs>
                          <linearGradient id="usageGradient" x1="0%" y1="0%" x2="0%" y2="100%">
                            <stop offset="0%" stop-color="#1890ff" stop-opacity="0.3" />
                            <stop offset="100%" stop-color="#1890ff" stop-opacity="0" />
                          </linearGradient>
                        </defs>

                        <g class="chart-grid">
                          <line v-for="(tick, idx) in gridLines" :key="idx" :x1="0" :x2="chartWidth" :y1="tick" :y2="tick" />
                        </g>

                        <g class="chart-y-labels">
                          <text
                            v-for="(tick, idx) in yTicks"
                            :key="`y-${idx}`"
                            :x="8"
                            :y="tick.y"
                            class="chart-y-label"
                          >
                            {{ tick.label }}
                          </text>
                        </g>

                        <polygon v-if="areaPoints" :points="areaPoints" fill="url(#usageGradient)" />
                        <polyline v-if="polylinePoints" :points="polylinePoints" fill="none" stroke="#1890ff" stroke-width="3" stroke-linecap="round" stroke-linejoin="round" />

                        <g v-for="(point, idx) in chartPoints" :key="idx">
                          <circle :cx="point.x" :cy="point.y" r="4" fill="#1890ff" />
                          <text :x="point.x" :y="point.y - 8" class="chart-value-label">{{ point.value }}</text>
                          <text :x="point.x" :y="chartHeight - 10" class="chart-label">{{ point.label }}</text>
                        </g>
                      </svg>
                    </div>
                    <div v-else class="chart-empty">暂无用量数据</div>
                  </div>
                </div>
              </div>
      </div>
    </a-spin>
        </a-layout-content>
    </a-layout>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue';
import dayjs from 'dayjs';
import { useRouter } from 'vue-router';
import { 
  BulbOutlined,
  HeartOutlined,
  CrownOutlined,
  ThunderboltOutlined,
  UserOutlined,
  LineChartOutlined
} from '@ant-design/icons-vue';
import { useLoginUserStore } from '@/stores/userLoginStore';
import { getTokenAccount, getTokenUsageTrend } from '@/api/pengrenzhushou';
import { getMyRecipesSimple } from '@/api/recipeController';
import { message } from 'ant-design-vue';
import GlobalHeader from '@/components/common/GlobalHeader.vue';

// Stores
const loginUserStore = useLoginUserStore();
const router = useRouter();

// State
const loading = ref(false);
const tokenAccount = ref<API.UserTokenAccountVO | null>(null);
const recipeCount = ref(0);
const usageTrend = ref<API.TokenUsageStatVO[]>([]);
const activeTab = ref<'about' | 'usage'>('about');
const usageDays = 7;

// Computed
const userName = computed(() => loginUserStore.loginUser?.userName || '美食达人');
const userAvatar = computed(() => 
  loginUserStore.loginUser?.userAvatar || 
  'https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?ixlib=rb-4.0.3&auto=format&fit=crop&w=200&q=80'
);
const userProfile = computed(() => loginUserStore.loginUser?.userProfile || '热爱美食，享受生活');

const availableTokens = computed(() => tokenAccount.value?.availableTokens || 0);
const todayUsed = computed(() => tokenAccount.value?.todayUsed || 0);
const monthUsed = computed(() => tokenAccount.value?.monthUsed || 0);
const totalTokens = computed(() => tokenAccount.value?.totalTokens || 0);
const dailyLimit = computed(() => tokenAccount.value?.dailyLimit || 0);

const joinedDays = computed(() => {
  if (!loginUserStore.loginUser?.createTime) return 0;
  const createTime = new Date(loginUserStore.loginUser.createTime);
  const now = new Date();
  const diffTime = Math.abs(now.getTime() - createTime.getTime());
  const diffDays = Math.ceil(diffTime / (1000 * 60 * 60 * 24));
  return diffDays;
});

// Dynamic user interests based on data
const userLevel = computed(() => {
  const count = recipeCount.value;
  if (count >= 50) return '资深美食家';
  if (count >= 20) return '美食达人';
  if (count >= 10) return '美食爱好者';
  return '美食新手';
});

const userPassion = computed(() => {
  const count = recipeCount.value;
  const passions = [
    '探索美食',
    '烹饪艺术', 
    '家庭料理',
    '健康饮食',
    '美味佳肴'
  ];
  // 根据用户ID或菜谱数选择，保持稳定性
  const index = (loginUserStore.loginUser?.id || 0) % passions.length;
  return passions[index];
});

const membershipLevel = computed(() => {
  const packageType = tokenAccount.value?.packageType || 'free';
  const levelMap: Record<string, string> = {
    'free': '免费会员',
    'basic': '基础会员',
    'premium': '高级会员',
    'vip': 'VIP会员'
  };
  return levelMap[packageType] || '普通会员';
});

const weeklyRecipes = computed(() => {
  // 简单模拟：根据总菜谱数和用户ID生成一个0-5的数字
  const total = recipeCount.value;
  const userId = loginUserStore.loginUser?.id || 0;
  if (total === 0) return 0;
  // 根据用户ID和当前周生成一个稳定的数字
  const weekNumber = Math.floor(Date.now() / (7 * 24 * 60 * 60 * 1000));
  const seed = (userId + weekNumber) % 6;
  return Math.min(seed, total);
});

const usageTrendChartData = computed(() => {
  if (!usageTrend.value) return [] as { label: string; value: number }[];
  return usageTrend.value.map((stat) => ({
    label: stat.statDate ? dayjs(stat.statDate).format('MM/DD') : '--',
    value: stat.totalTokens || 0,
  }));
});

const maxUsageValue = computed(() => {
  const values = usageTrendChartData.value.map((item) => item.value);
  const max = values.length ? Math.max(...values) : 0;
  return max > 0 ? max : 10;
});

const chartWidth = 700;
const chartHeight = 260;

const chartPoints = computed(() => {
  const data = usageTrendChartData.value;
  if (!data.length) return [] as { x: number; y: number; label: string; value: number }[];
  const len = data.length;
  const leftPad = 30;
  const rightPad = 30;
  const topPad = 20;
  const usableWidth = chartWidth - leftPad - rightPad;
  const usableHeight = chartHeight - 60;

  return data.map((item, idx) => {
    const x = len === 1 ? chartWidth / 2 : leftPad + (idx / (len - 1)) * usableWidth;
    const ratio = item.value / maxUsageValue.value;
    const y = topPad + (1 - ratio) * usableHeight;
    return { x, y, label: item.label, value: item.value };
  });
});

const polylinePoints = computed(() => chartPoints.value.map((p) => `${p.x},${p.y}`).join(' '));

const areaPoints = computed(() => {
  if (!chartPoints.value.length) return '';
  const first = chartPoints.value[0];
  const last = chartPoints.value[chartPoints.value.length - 1];
  return `${polylinePoints.value} ${last.x},${chartHeight} ${first.x},${chartHeight}`;
});

const gridLines = computed(() => {
  const lines = 4;
  const step = chartHeight / (lines + 1);
  return Array.from({ length: lines }, (_, idx) => step * (idx + 1));
});

const yTicks = computed(() => {
  const lines = 4;
  const stepY = chartHeight / (lines + 1);

  // 取一个“好看”的步长（500 的倍数），保证覆盖最大值
  const rawMax = maxUsageValue.value;
  const stepValue = Math.max(500, Math.ceil(rawMax / lines / 500) * 500);
  const maxTick = Math.max(stepValue * lines, Math.ceil(rawMax / 500) * 500);

  const values = [] as { y: number; label: string }[];
  for (let i = 0; i < lines; i++) {
    const value = maxTick - stepValue * i;
    values.push({ y: stepY * (i + 1) - 6, label: value.toString() });
  }
  values.push({ y: chartHeight - 8, label: '0' });
  return values;
});

// Methods
const handleEdit = () => {
  router.push('/user/airbnb-profile/edit');
};

async function loadUserData() {
  loading.value = true;
  try {
    // 基础数据并行获取
    const [tokenRes, recipeRes] = await Promise.all([
      getTokenAccount(),
      getMyRecipesSimple()
    ]);

    if (tokenRes.data.code === 0 && tokenRes.data.data) {
      tokenAccount.value = tokenRes.data.data;
    }

    if (recipeRes.data.code === 0 && recipeRes.data.data) {
      recipeCount.value = recipeRes.data.data.length;
    }

    // 用量趋势单独请求，避免接口缺失导致整体失败
    try {
      const usageRes = await getTokenUsageTrend({ days: usageDays });
      if (usageRes.data.code === 0 && usageRes.data.data) {
        usageTrend.value = usageRes.data.data;
      } else {
        usageTrend.value = [];
      }
    } catch (err) {
      console.warn('用量趋势接口不可用，已忽略', err);
      usageTrend.value = [];
    }
  } catch (error) {
    console.error('加载用户数据失败:', error);
    message.error('加载用户数据失败');
  } finally {
    loading.value = false;
  }
}

// Lifecycle
onMounted(() => {
  loadUserData();
});
</script>

<style scoped lang="less">
.airbnb-profile-layout {
  min-height: 100vh;
  background-color: #f5f5f5;
}

.profile-page-content {
  background-color: #fff;
  min-height: calc(100vh - 64px);
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif;
  color: #222;
}

.page-container {
  width: 100%;
  max-width: 1400px;
  margin: 0 auto;
  padding: 48px 40px;
  display: flex;
  gap: 32px;
}

/* Sidebar - 40% */
.sidebar {
  flex: 0 0 40%;
  max-width: 480px;
}

.sidebar-title {
  font-size: 32px;
  font-weight: 800;
  margin-bottom: 32px;
  color: #222;
}

.sidebar-nav {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.nav-item {
  display: flex;
  align-items: center;
  padding: 12px 16px;
  border-radius: 8px;
  cursor: pointer;
  transition: background-color 0.2s;
  color: #717171;
  
  &:hover {
    background-color: #f7f7f7;
  }
  
  &.active {
    background-color: #f7f7f7;
    color: #222;
    font-weight: 600;
  }
}

.nav-icon-wrapper {
  margin-right: 16px;
  font-size: 20px;
  display: flex;
  align-items: center;
}

.nav-text {
  font-size: 16px;
}

/* Vertical Divider */
.vertical-divider {
  width: 1px;
  background-color: #dddddd;
  height: auto;
  min-height: 500px;
  flex-shrink: 0;
}

/* Main Content - 60% */
.main-content {
  flex: 0 0 60%;
  min-width: 0;
  padding-left: 16px;
}

.profile-content-wrapper {
  max-width: 100%; /* Use full width of the 70% area */
}

.token-usage-wrapper {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

/* Header */
.header-section {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 32px;

  .header-left {
    display: flex;
    align-items: center;
    gap: 12px;
  }

  .section-title {
    font-size: 32px;
    font-weight: 800;
    margin: 0;
    line-height: 1.125;
    color: #222;
  }

  .usage-range {
    font-size: 14px;
    color: #595959;
    padding: 4px 10px;
    border-radius: 999px;
    background: #f5f5f5;
    border: 1px solid #e5e5e5;
  }

  .edit-button {
    background-color: #f1f1f1;
    border: none;
    border-radius: 8px;
    padding: 8px 16px;
    font-size: 14px;
    font-weight: 600;
    color: #222;
    cursor: pointer;
    transition: background-color 0.2s;

    &:hover {
      background-color: #e5e5e5;
    }
  }
}

/* Profile Card */
.profile-card {
  background: #fff;
  border-radius: 24px;
  box-shadow: 0 6px 16px rgba(0, 0, 0, 0.08);
  overflow: hidden;
  margin-bottom: 32px;
  border: 1px solid #dddddd;
  max-width: 500px;
}

.card-layout {
  display: flex;
  padding: 20px;
  justify-content: space-between;
  align-items: center;
}

.avatar-section {
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  flex: 1;
  padding-right: 16px;

  .avatar-wrapper {
    position: relative;
    width: 80px;
    height: 80px;
    margin-bottom: 12px;
  }

  .avatar-image {
    width: 100%;
    height: 100%;
    border-radius: 50%;
    object-fit: cover;
  }

  .user-name {
    font-size: 30px;
    font-weight: 800;
    margin: 0 0 4px 0;
    line-height: 1.125;
    color: #222;
  }

  .user-location {
    font-size: 14px;
    color: #222;
    font-weight: 600;
    margin: 0;
  }
}

.stats-section {
  flex: 0 0 auto;
  display: flex;
  flex-direction: column;
  justify-content: center;
  min-width: 100px;
}

.stat-item {
  padding: 8px 0;
  display: flex;
  flex-direction: column;
  align-items: flex-start;

  .stat-label {
    font-size: 12px;
    font-weight: 800;
    color: #222;
    margin-bottom: 4px;
  }

  .stat-value {
    display: flex;
    align-items: baseline;
    gap: 4px;
  }

  .stat-count {
    font-size: 22px;
    font-weight: 800;
    color: #222;
    line-height: 1.2;
  }
  
  .stat-unit {
    font-size: 12px;
    font-weight: 800;
    color: #222;
  }
}

.divider {
  height: 1px;
  background-color: #dddddd;
  width: 100%;
  margin: 4px 0;
}

/* Details List */
.details-list {
  margin-top: 32px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.usage-summary {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 16px;
}

.summary-card {
  background: #fff;
  border: 1px solid #ededed;
  border-radius: 16px;
  padding: 16px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.04);
}

.summary-label {
  margin: 0;
  font-size: 14px;
  color: #555;
}

.summary-value {
  margin: 8px 0 4px;
  font-size: 28px;
  font-weight: 800;
  color: #222;
}

.summary-subtext {
  margin: 0;
  font-size: 12px;
  color: #8c8c8c;
}

.usage-chart-card {
  background: #fff;
  border: 1px solid #ededed;
  border-radius: 20px;
  padding: 20px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.06);
}

.chart-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.chart-title {
  margin: 0;
  font-size: 18px;
  font-weight: 700;
  color: #222;
}

.chart-desc {
  margin: 4px 0 0;
  font-size: 12px;
  color: #8c8c8c;
}

.chart-legend {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: #595959;
}

.legend-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: #1890ff;
}

.chart-body {
  width: 100%;
  overflow-x: auto;
}

.chart-grid line {
  stroke: #f0f0f0;
  stroke-width: 1;
}

.chart-y-labels {
  fill: #8c8c8c;
  font-size: 10px;
}

.chart-y-label {
  text-anchor: start;
}

.chart-value-label {
  fill: #222;
  font-size: 10px;
  text-anchor: middle;
  dominant-baseline: central;
}

.chart-label {
  font-size: 10px;
  fill: #8c8c8c;
  text-anchor: middle;
}

.chart-empty {
  padding: 24px;
  color: #8c8c8c;
  text-align: center;
  font-size: 14px;
}

.detail-item {
  display: flex;
  align-items: center;
  gap: 16px;
  font-size: 16px;
  color: #222;
}

.icon-wrapper {
  width: 24px;
  display: flex;
  justify-content: flex-start;
  font-size: 24px;
  color: #222;
}

.detail-text {
  font-weight: 400;
  font-size: 16px;
  line-height: 20px;
}

.link-text {
  text-decoration: underline;
  font-weight: 600;
  cursor: pointer;
}

/* Bio */
.bio-section {
  margin-top: 32px;
  font-size: 16px;
  line-height: 1.5;
  color: #222;
}

/* Responsive */
@media (max-width: 768px) {
  .page-container {
    flex-direction: column;
    gap: 24px;
  }
  
  .sidebar {
    width: 100%;
  }
  
  .vertical-divider {
    display: none;
  }
  
  .main-content {
    padding-left: 0;
  }
}
</style>
