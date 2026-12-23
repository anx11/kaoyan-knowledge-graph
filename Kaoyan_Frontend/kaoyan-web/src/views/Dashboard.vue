<template>
  <div class="dashboard-container">
    <!-- 欢迎区域 -->
    <el-card class="welcome-card" shadow="hover">
      <div class="welcome-content">
        <div class="welcome-left">
          <h2>欢迎回来，{{ currentUser?.nickname || currentUser?.username || '考研人' }}！</h2>
          <p class="welcome-tip">这里汇总了全站热门数据，为您的择校提供宏观参考</p>
        </div>
        <div class="welcome-right">
          <el-button type="primary" size="large" @click="router.push('/recommend')">
            <el-icon><Search /></el-icon>
            开始智能推荐
          </el-button>
        </div>
      </div>
    </el-card>

    <!-- 数据可视化区 - 两列布局 -->
    <div class="charts-section">
      <!-- 左：省份分布玫瑰图 -->
      <el-card class="chart-card" shadow="hover" v-loading="statsLoading">
        <template #header>
          <div class="card-header">
            <span class="card-title">
              <el-icon><PieChart /></el-icon>
              全国院校地域分布
            </span>
            <el-tag type="success" size="small">南丁格尔玫瑰图</el-tag>
          </div>
        </template>
        <div ref="provinceChartRef" class="chart-container" v-show="!statsLoading && hasProvinceData"></div>
        <el-empty v-if="!statsLoading && !hasProvinceData" description="暂无省份分布数据" />
      </el-card>

      <!-- 右：热门专业柱状图 -->
      <el-card class="chart-card" shadow="hover" v-loading="statsLoading">
        <template #header>
          <div class="card-header">
            <span class="card-title">
              <el-icon><TrendCharts /></el-icon>
              热门专业 TOP 10
            </span>
            <el-tag type="danger" size="small">热度排行</el-tag>
          </div>
        </template>
        <div ref="majorChartRef" class="chart-container" v-show="!statsLoading && hasMajorData"></div>
        <el-empty v-if="!statsLoading && !hasMajorData" description="暂无专业热度数据" />
      </el-card>
    </div>

    <!-- 院校榜单区域 -->
    <div class="charts-section">
      <!-- 左：院校收藏榜单 -->
      <el-card class="chart-card rank-card" shadow="hover" v-loading="statsLoading">
        <template #header>
          <div class="card-header">
            <span class="card-title">
              <el-icon><Star /></el-icon>
              院校收藏榜单 TOP 10
            </span>
            <el-tag type="primary" size="small">热度排行</el-tag>
          </div>
        </template>
        <div class="rank-table-container" v-if="!statsLoading && statsData.topFavoriteSchools?.length > 0">
          <el-table :data="statsData.topFavoriteSchools" stripe style="width: 100%" size="small">
            <el-table-column label="排名" width="60" align="center">
              <template #default="{ $index }">
                <span class="rank-number">{{ $index + 1 }}</span>
              </template>
            </el-table-column>
            <el-table-column label="院校名称" prop="schoolName" min-width="120">
              <template #default="{ row }">
                <span class="school-link" @click="goToSchoolDetail(row.schoolName)">{{ row.schoolName }}</span>
              </template>
            </el-table-column>
            <el-table-column label="收藏数" prop="favoriteCount" width="80" align="center" />
          </el-table>
        </div>
        <el-empty v-else-if="!statsLoading" description="暂无收藏数据" />
      </el-card>

      <!-- 右：院校好评榜单 -->
      <el-card class="chart-card rank-card" shadow="hover" v-loading="statsLoading">
        <template #header>
          <div class="card-header">
            <span class="card-title">
              <el-icon><Star /></el-icon>
              院校好评榜单 TOP 10
            </span>
            <el-tag type="warning" size="small">评分排行</el-tag>
          </div>
        </template>
        <div class="rank-table-container" v-if="!statsLoading && statsData.topRatedSchools?.length > 0">
          <el-table :data="statsData.topRatedSchools" stripe style="width: 100%" size="small">
            <el-table-column label="排名" width="60" align="center">
              <template #default="{ $index }">
                <span class="rank-number">{{ $index + 1 }}</span>
              </template>
            </el-table-column>
            <el-table-column label="院校名称" prop="schoolName" min-width="120">
              <template #default="{ row }">
                <span class="school-link" @click="goToSchoolDetail(row.schoolName)">{{ row.schoolName }}</span>
              </template>
            </el-table-column>
            <el-table-column label="平均分" width="70" align="center">
              <template #default="{ row }">
                <span class="rating-score">{{ row.avgRating?.toFixed(1) }}</span>
              </template>
            </el-table-column>
            <el-table-column label="评分人数" prop="ratingCount" width="80" align="center" />
          </el-table>
        </div>
        <el-empty v-else-if="!statsLoading" description="暂无评分数据（至少3人评分才入榜）" />
      </el-card>
    </div>

    <!-- 数据概览 -->
    <el-card class="stats-card" shadow="hover" v-loading="statsLoading">
      <template #header>
        <div class="card-header">
          <span class="card-title">
            <el-icon><DataAnalysis /></el-icon>
            数据概览
          </span>
        </div>
      </template>
      <div class="stats-grid">
        <div class="stat-item" v-for="stat in statsItems" :key="stat.label">
          <div class="stat-icon" :style="{ backgroundColor: stat.color }">
            <el-icon :size="24"><component :is="stat.icon" /></el-icon>
          </div>
          <div class="stat-content">
            <span class="stat-value">{{ stat.value ?? '-' }}</span>
            <span class="stat-label">{{ stat.label }}</span>
          </div>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, markRaw } from 'vue'
import { useRouter } from 'vue-router'
import axios from 'axios'
import * as echarts from 'echarts'
import {
  TrendCharts, Search, Connection, Star, Menu, DataAnalysis,
  PieChart, School, Reading, User, Collection
} from '@element-plus/icons-vue'

const router = useRouter()

// 当前用户
const currentUser = ref({})

// 加载状态
const statsLoading = ref(false)

// 统计数据
const statsData = ref({})

// 图表 refs
const provinceChartRef = ref(null)
const majorChartRef = ref(null)
let provinceChart = null
let majorChart = null

// 数据存在性检测
const hasProvinceData = computed(() => {
  return statsData.value.provinceStats && statsData.value.provinceStats.length > 0
})

const hasMajorData = computed(() => {
  return statsData.value.hotMajors && statsData.value.hotMajors.length > 0
})

// 统计项配置
const statsItems = computed(() => [
  { label: '收录院校', value: statsData.value.schoolCount, icon: markRaw(School), color: '#409EFF' },
  { label: '收录专业', value: statsData.value.majorCount, icon: markRaw(Reading), color: '#67C23A' },
  { label: '招生方向', value: statsData.value.planCount, icon: markRaw(Collection), color: '#E6A23C' },
  { label: '注册用户', value: statsData.value.userCount, icon: markRaw(User), color: '#F56C6C' }
])

// 加载用户信息
const loadUserInfo = () => {
  const userStr = localStorage.getItem('user')
  try {
    currentUser.value = userStr ? JSON.parse(userStr) : {}
  } catch {
    currentUser.value = {}
  }
}

// 加载统计数据
const loadStats = async () => {
  statsLoading.value = true
  try {
    const res = await axios.get('http://localhost:8080/api/stats')
    if (res.data.code === 200) {
      statsData.value = res.data.data || {}
      // 等待 DOM 更新后渲染图表
      setTimeout(() => {
        renderProvinceChart()
        renderMajorChart()
      }, 100)
    }
  } catch (error) {
    console.error('加载统计数据失败:', error)
    statsData.value = {}
  } finally {
    statsLoading.value = false
  }
}

// ========== 省份分布玫瑰图 ==========
const renderProvinceChart = () => {
  if (!provinceChartRef.value) return
  if (provinceChart) { provinceChart.dispose(); provinceChart = null }

  const provinceStats = statsData.value.provinceStats || []
  if (provinceStats.length === 0) return

  provinceChart = echarts.init(provinceChartRef.value)

  const data = provinceStats.map(item => ({
    name: item.province || '未知',
    value: item.schoolCount
  }))

  // 计算总数用于计算百分比
  const total = data.reduce((sum, item) => sum + item.value, 0)

  const option = {
    tooltip: {
      trigger: 'item',
      formatter: (params) => {
        const percent = ((params.value / total) * 100).toFixed(1)
        return `<strong>${params.name}</strong><br/>
                院校数量: ${params.value} 所<br/>
                占比: ${percent}%`
      }
    },
    legend: {
      type: 'scroll',
      orient: 'horizontal',
      bottom: 0,
      textStyle: { fontSize: 11 },
      pageTextStyle: {
        color: '#606266'
      }
    },
    series: [{
      name: '院校分布',
      type: 'pie',
      radius: ['20%', '65%'],
      center: ['50%', '45%'],
      roseType: 'radius',
      itemStyle: {
        borderRadius: 5,
        borderColor: '#fff',
        borderWidth: 2
      },
      label: {
        show: true,
        formatter: '{b}: {c}',
        fontSize: 10
      },
      labelLine: {
        length: 10,
        length2: 15
      },
      data,
      emphasis: {
        itemStyle: {
          shadowBlur: 10,
          shadowOffsetX: 0,
          shadowColor: 'rgba(0, 0, 0, 0.3)'
        }
      }
    }],
    color: [
      '#5470C6', '#91CC75', '#FAC858', '#EE6666', '#73C0DE',
      '#3BA272', '#FC8452', '#9A60B4', '#EA7CCC', '#5470C6',
      '#73C0DE', '#FAC858', '#EE6666', '#91CC75', '#5470C6',
      '#FC8452', '#9A60B4', '#EA7CCC', '#3BA272', '#5470C6'
    ]
  }

  provinceChart.setOption(option)
}

// ========== 热门专业横向柱状图 ==========
const renderMajorChart = () => {
  if (!majorChartRef.value) return
  if (majorChart) { majorChart.dispose(); majorChart = null }

  const hotMajors = statsData.value.hotMajors || []
  if (hotMajors.length === 0) return

  majorChart = echarts.init(majorChartRef.value)

  // 数据需要反转，因为横向柱状图的 Y 轴是从下往上
  const reversedData = [...hotMajors].reverse()

  const option = {
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
      formatter: (params) => {
        const data = params[0]
        return `<strong>${data.name}</strong><br/>
                开设院校: ${data.value} 所<br/>
                招生方向: ${data.extra?.planCount || 0} 个`
      }
    },
    grid: {
      left: '3%',
      right: '15%',
      bottom: '3%',
      top: '3%',
      containLabel: true
    },
    xAxis: {
      type: 'value',
      axisLabel: {
        formatter: '{value} 所'
      },
      splitLine: {
        lineStyle: { type: 'dashed', color: '#E4E7ED' }
      }
    },
    yAxis: {
      type: 'category',
      data: reversedData.map(item => item.majorName),
      axisLabel: {
        fontSize: 11,
        interval: 0,
        width: 100,
        overflow: 'truncate'
      },
      axisLine: { show: false },
      axisTick: { show: false }
    },
    series: [{
      name: '开设院校数',
      type: 'bar',
      data: reversedData.map((item, index) => ({
        value: item.schoolCount,
        itemStyle: {
          borderRadius: [0, 6, 6, 0],
          color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
            { offset: 0, color: '#5470C6' },
            { offset: 1, color: '#91CC75' }
          ])
        },
        extra: { planCount: item.planCount }
      })),
      barWidth: 20,
      emphasis: {
        itemStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
            { offset: 0, color: '#EE6666' },
            { offset: 1, color: '#FAC858' }
          ])
        }
      },
      label: {
        show: true,
        position: 'right',
        formatter: '{c} 所',
        fontSize: 11,
        color: '#606266'
      }
    }],
    animationDuration: 1000,
    animationEasing: 'cubicOut'
  }

  majorChart.setOption(option)
}

// ========== 响应式处理 ==========
const handleResize = () => {
  if (provinceChart) provinceChart.resize()
  if (majorChart) majorChart.resize()
}

// 点击热搜专业
const handleHotMajorClick = (majorName) => {
  router.push({ path: '/recommend', query: { major: majorName } })
}

// 跳转到学校详情页
const goToSchoolDetail = (schoolName) => {
  router.push({ path: '/school-detail', query: { name: schoolName } })
}

onMounted(() => {
  loadUserInfo()
  loadStats()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  if (provinceChart) { provinceChart.dispose(); provinceChart = null }
  if (majorChart) { majorChart.dispose(); majorChart = null }
})
</script>

<style scoped>
.dashboard-container {
  max-width: 1400px;
  margin: 0 auto;
}

/* 欢迎卡片 */
.welcome-card {
  margin-bottom: 20px;
  border-radius: 12px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border: none;
}

.welcome-card :deep(.el-card__body) {
  color: #fff;
}

.welcome-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.welcome-left h2 {
  margin: 0 0 8px 0;
  font-size: 24px;
  font-weight: 600;
}

.welcome-tip {
  margin: 0;
  font-size: 14px;
  opacity: 0.9;
}

.welcome-right .el-button {
  background: rgba(255, 255, 255, 0.2);
  border: 1px solid rgba(255, 255, 255, 0.3);
  color: #fff;
}

.welcome-right .el-button:hover {
  background: rgba(255, 255, 255, 0.3);
}

/* 图表区域 */
.charts-section {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px;
  margin-bottom: 20px;
}

.chart-card {
  border-radius: 12px;
}

.chart-container {
  width: 100%;
  height: 320px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.card-title {
  font-weight: 600;
  font-size: 15px;
  color: #303133;
  display: flex;
  align-items: center;
  gap: 8px;
}

/* 统计卡片 */
.stats-card {
  margin-bottom: 20px;
  border-radius: 12px;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 20px;
}

.stat-item {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px;
  background: #f5f7fa;
  border-radius: 12px;
  transition: all 0.3s;
}

.stat-item:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
}

.stat-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 56px;
  height: 56px;
  border-radius: 12px;
  color: #fff;
  flex-shrink: 0;
}

.stat-content {
  display: flex;
  flex-direction: column;
}

.stat-value {
  font-size: 28px;
  font-weight: bold;
  color: #303133;
  line-height: 1.2;
}

.stat-label {
  font-size: 14px;
  color: #909399;
  margin-top: 4px;
}

/* 榜单表格样式 */
.rank-table-container {
  max-height: 320px;
  overflow-y: auto;
}

.rank-number {
  font-weight: bold;
  color: #409EFF;
}

.school-link {
  color: #409EFF;
  cursor: pointer;
  transition: color 0.2s;
}

.school-link:hover {
  color: #66b1ff;
  text-decoration: underline;
}

.rating-score {
  font-weight: bold;
  color: #E6A23C;
}

/* 响应式 */
@media (max-width: 1024px) {
  .charts-section {
    grid-template-columns: 1fr;
  }

  .stats-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 768px) {
  .welcome-content {
    flex-direction: column;
    text-align: center;
    gap: 16px;
  }

  .stats-grid {
    grid-template-columns: 1fr;
  }
}
</style>
