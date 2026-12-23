<template>
  <div class="detail-container">

    <!-- ============================================================
         顶部：院校名片区（Banner）
         ============================================================ -->
    <div class="top-section">
      <el-button type="primary" @click="handleBack" class="back-btn">
        <el-icon style="margin-right: 5px;"><ArrowLeft /></el-icon>
        返回列表
      </el-button>

      <!-- 学校信息 Banner -->
      <el-card class="school-banner" shadow="never" v-loading="loading">
        <div class="banner-content">
          <div class="banner-left">
            <div class="school-name-row">
              <span class="school-name">{{ schoolData.schoolName || schoolName }}</span>
              <el-tag v-if="schoolData.province" type="info" effect="plain" size="large" style="margin-left: 12px;">
                <el-icon><LocationFilled /></el-icon>
                {{ schoolData.province }}
              </el-tag>
            </div>
            <!-- 标签区：985 / 211 / 双一流 / 学科类型 -->
            <div class="school-tags" v-if="schoolTags.length > 0">
              <el-tag
                v-for="tag in schoolTags"
                :key="tag"
                size="small"
                style="margin-right: 6px;"
                type="info"
                effect="plain"
              >{{ tag }}</el-tag>
            </div>
          </div>
          <div class="banner-right">
            <div class="action-buttons">
              <el-button
                :type="isInCompare ? 'success' : 'default'"
                @click="handleToggleCompare"
              >
                <el-icon><ScaleToOriginal /></el-icon>
                {{ isInCompare ? '已加入对比' : '加入对比' }}
              </el-button>
              <div class="admission-summary">
                <div class="summary-item">
                  <div class="summary-value">{{ totalAdmissionCount }}</div>
                  <div class="summary-label">拟招生总数</div>
                </div>
                <div class="summary-item">
                  <div class="summary-value">{{ majorCount }}</div>
                  <div class="summary-label">招生专业数</div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </el-card>
    </div>

    <!-- ============================================================
         中段：数据可视化大屏（硬核技术区）
         ============================================================ -->
    <div class="middle-section">
      <!-- 左：双Y轴混合图表（分数线 + 招生人数） -->
      <el-card class="chart-card" shadow="never" v-loading="lineChartLoading">
        <template #header>
          <div class="card-header">
            <span class="card-title">近三年分数线与招生人数走势</span>
            <el-tag type="warning" size="small">双Y轴对比</el-tag>
            <el-button 
              type="primary" 
              size="small" 
              link 
              @click="refreshScoreChart"
              :loading="lineChartLoading"
            >
              <el-icon><Refresh /></el-icon>
              刷新数据
            </el-button>
          </div>
        </template>
        <!-- 数据来源说明 -->
        <div v-if="scoreDataSource === 'empty'" class="data-source-tip">
          <el-icon><InfoFilled /></el-icon>
          <span>暂无历年分数线数据，生成演示数据后可查看走势</span>
        </div>
        <div ref="lineChartRef" class="line-chart-container"></div>
      </el-card>

      <!-- 右：学校详细介绍（折叠式） -->
      <el-card class="desc-card" shadow="never" v-loading="loading">
        <template #header>
          <div class="card-header">
            <span class="card-title">学校简介</span>
          </div>
        </template>
        <el-collapse v-model="descCollapseActive" style="border: none;">
          <el-collapse-item title="点击展开 / 收起" name="desc">
            <div class="school-description">
              {{ schoolData.description || '暂无学校简介数据' }}
            </div>
          </el-collapse-item>
        </el-collapse>
      </el-card>
    </div>

    <!-- ============================================================
         中下段：专业招生计划表格
         ============================================================ -->
    <el-card class="majors-card" shadow="never" v-loading="loading">
      <template #header>
        <div class="card-header">
          <span class="card-title">招生专业目录</span>
          <el-tag type="primary" size="small">共 {{ majorCount }} 个专业方向</el-tag>
        </div>
      </template>
      <el-table
        :data="schoolData.majors"
        border
        stripe
        max-height="400"
        empty-text="暂无招生数据"
        style="width: 100%"
      >
        <el-table-column type="index" label="#" width="50" align="center" />
        <el-table-column prop="majorName" label="专业名称" min-width="150" show-overflow-tooltip />
        <el-table-column prop="majorCode" label="专业代码" width="110" align="center" />
        <el-table-column prop="degreeType" label="学位类型" width="100" align="center">
          <template #default="scope">
            <el-tag size="small" :type="scope.row.degreeType === '学术学位' ? 'success' : 'warning'" effect="plain">
              {{ scope.row.degreeType || '未知' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="direction" label="研究方向" min-width="200" show-overflow-tooltip />
        <el-table-column prop="admissionCount" label="招生人数" width="90" align="center">
          <template #default="scope">
            <span v-if="scope.row.admissionCount && scope.row.admissionCount > 0">
              {{ scope.row.admissionCount }} 人
            </span>
            <span v-else style="color: #909399;">—</span>
          </template>
        </el-table-column>
        <el-table-column prop="studyMode" label="学习方式" width="90" align="center" />
        <el-table-column prop="scoreLine" label="分数线" width="80" align="center">
          <template #default="scope">
            <span v-if="scope.row.scoreLine" style="font-weight: 600; color: #E6A23C;">
              {{ scope.row.scoreLine }}
            </span>
            <span v-else style="color: #909399;">—</span>
          </template>
        </el-table-column>
        <el-table-column prop="examSubjects" label="初试科目" min-width="280" show-overflow-tooltip />
        <el-table-column prop="specialPlan" label="专项计划" width="180" show-overflow-tooltip />
        <el-table-column prop="tutor" label="指导教师" min-width="150" show-overflow-tooltip />
      </el-table>
    </el-card>

    <!-- ============================================================
         底部：知识图谱探索区
         ============================================================ -->
    <el-card class="graph-card" shadow="never" v-loading="graphLoading">
      <template #header>
        <div class="card-header">
          <span class="card-title">知识图谱探索</span>
          <span style="font-size: 12px; color: #909399;">拖拽节点可交互探索</span>
        </div>
      </template>
      <div ref="graphChartRef" class="graph-chart-container"></div>
    </el-card>

  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, watch, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import http from '@/api/http'
import { ElMessage } from 'element-plus'
import { ArrowLeft, LocationFilled, Refresh, InfoFilled, ScaleToOriginal } from '@element-plus/icons-vue'
import { useCompareStore } from '@/stores/compareStore'
import * as echarts from 'echarts'

const route = useRoute()
const router = useRouter()
const compareStore = useCompareStore()

const schoolName = ref(decodeURIComponent(route.params.name || ''))

// ---------- 数据 ----------
const loading = ref(false)
const graphLoading = ref(false)
const lineChartLoading = ref(false)
const scoreDataSource = ref('empty')  // 'empty' | 'real'
const schoolData = ref({
  schoolName: '',
  province: '',
  description: '',
  majors: []
})
const descCollapseActive = ref(['desc'])

// ---------- 招生汇总 ----------
const majorCount = computed(() => schoolData.value.majors?.length || 0)
const totalAdmissionCount = computed(() => {
  const list = schoolData.value.majors || []
  return list.reduce((sum, m) => sum + (m.admissionCount || 0), 0)
})

// ---------- 对比功能 ----------
const isInCompare = computed(() => {
  return compareStore.isSelected(schoolName.value || schoolData.value.schoolName)
})

const handleToggleCompare = () => {
  // 登录检查
  const user = JSON.parse(localStorage.getItem('user') || '{}')
  if (!user || !user.username) {
    ElMessage.warning('请先登录后再使用对比功能')
    router.push('/login')
    return
  }

  const currentSchool = schoolName.value || schoolData.value.schoolName
  if (compareStore.isSelected(currentSchool)) {
    compareStore.removeSchool(currentSchool)
    ElMessage.success(`已从对比列表移除「${currentSchool}」`)
  } else {
    if (compareStore.isFull()) {
      ElMessage.warning(`对比列表已满，最多只能添加 ${compareStore.MAX_SCHOOLS} 所院校`)
      return
    }
    const added = compareStore.addSchool(currentSchool)
    if (added) {
      ElMessage.success(`已添加「${currentSchool}」到对比列表`)
    }
  }
}

// 根据学校名称自动识别标签
const schoolTags = computed(() => {
  const name = schoolData.value.schoolName || schoolName.value
  const tags = []
  const tagsMap = [
    { keywords: ['北京大学', '清华大学', '复旦大学', '上海交通大学', '浙江大学', '南京大学', '中国人民大学', '北京师范大学', '北京航空航天大学', '北京理工大学', '同济大学', '哈尔滨工业大学', '中国科学技术大学', '西安交通大学', '西北工业大学', '南京航空航天大学', '大连理工大学', '东南大学', '华中科技大学', '武汉大学', '中山大学', '厦门大学', '四川大学', '吉林大学', '中南大学', '山东大学', '中国农业大学', '国防科技大学', '中央民族大学', '华东师范大学'], label: '985' },
    { keywords: ['北京邮电大学', '北京化工大学', '北京师范大学', '华东师范大学', '东北师范大学', '云南大学', '东华大学', '上海外国语大学', '上海财经大学', '华东理工大学', '上海大学', '苏州大学', '南京师范大学', '华中师范大学', '陕西师范大学', '合肥工业大学', '武汉理工大学', '北京交通大学', '北京工业大学', '北京科技大学', '北京林业大学', '北京中医药大学', '北京外国语大学', '中国传媒大学', '对外经济贸易大学', '北京体育大学', '中央音乐学院', '中国政法大学', '华北电力大学', '河北工业大学', '太原理工大学', '内蒙古大学', '辽宁大学', '大连海事大学', '吉林大学', '东北师范大学', '哈尔滨工程大学', '东北林业大学', '华东理工大学', '华东理工大学', '东华大学', '上海外国语大学', '上海财经大学', '上海大学', '南京航空航天大学', '南京理工大学', '中国矿业大学', '中国矿业大学(北京)', '河海大学', '江南大学', '南京农业大学', '合肥工业大学', '安徽大学', '福州大学', '南昌大学', '中国石油大学(华东)', '中国石油大学(北京)', '郑州大学', '中国地质大学(武汉)', '华中农业大学', '华中师范大学', '中南财经政法大学', '湖南师范大学', '暨南大学', '华南师范大学', '广西大学', '海南大学', '贵州大学', '云南大学', '西藏大学', '西北大学', '西安电子科技大学', '长安大学', '陕西师范大学', '宁夏大学', '青海大学', '新疆大学', '石河子大学'], label: '211' },
  ]
  for (const item of tagsMap) {
    if (item.keywords.some(k => name.includes(k))) {
      tags.push(item.label)
    }
  }
  tags.push(schoolData.value.province ? `${schoolData.value.province}高校` : '')
  return tags.filter(Boolean)
})

// ---------- 图表 refs ----------
const lineChartRef = ref(null)
const graphChartRef = ref(null)
let lineChart = null
let graphChart = null

// ---------- 加载学校详情 ----------
const loadSchoolDetail = async () => {
  if (!schoolName.value) return
  loading.value = true
  try {
    const res = await http.get('/graph/school/detail', {
      params: { schoolName: schoolName.value }
    })
    if (res.data.success) {
      schoolData.value = res.data.data
      // 详情加载完成后渲染折线图
      await nextTick()
      renderLineChart()
    } else {
      ElMessage.error(res.data.message || '加载学校详情失败')
    }
  } catch (error) {
    console.error(error)
    ElMessage.error('加载学校详情失败，请检查后端服务是否正常')
  } finally {
    loading.value = false
  }
}

// ---------- 加载图谱 ----------
const loadGraphData = async () => {
  if (!schoolName.value) return
  graphLoading.value = true
  try {
    const res = await http.get('/graph/school', {
      params: { schoolName: schoolName.value }
    })
    if (res.data.success) {
      await nextTick()
      renderGraphChart(res.data.data)
    }
  } catch (error) {
    console.error(error)
    ElMessage.error('图谱数据加载失败')
  } finally {
    graphLoading.value = false
  }
}

// ---------- 加载历年分数线真实数据 ----------
const loadRealScoreLines = async () => {
  if (!schoolName.value) return
  lineChartLoading.value = true
  try {
    const res = await http.get('/graph/score-trend', {
      params: { schoolName: schoolName.value }
    })
    if (res.data.success && res.data.data && res.data.data.length > 0) {
      scoreDataSource.value = 'real'
      schoolData.value.scoreTrends = res.data.data
    } else {
      scoreDataSource.value = 'empty'
      schoolData.value.scoreTrends = []
    }
    await nextTick()
    renderLineChart()
  } catch (error) {
    console.warn('获取历年分数线数据失败:', error)
    scoreDataSource.value = 'empty'
    await nextTick()
    renderLineChart()
  } finally {
    lineChartLoading.value = false
  }
}

// 刷新分数线图表
const refreshScoreChart = async () => {
  scoreDataSource.value = 'empty'
  await loadRealScoreLines()
  if (scoreDataSource.value === 'empty') {
    ElMessage.info('暂无历年分数线数据')
  }
}

// ---------- ECharts 双Y轴混合图表（分数线折线 + 招生人数柱状） ----------
const renderLineChart = () => {
  if (!lineChartRef.value) return
  if (lineChart) { lineChart.dispose(); lineChart = null }

  const majors = schoolData.value.majors || []

  // 取有历史分数线的专业（最多取 5 条，避免太拥挤）
  const chartMajors = majors
    .filter(m => m.scoreLine || m.historyScores)
    .slice(0, 5)

  // 如果没有任何数据，显示空状态
  if (chartMajors.length === 0) {
    lineChart = echarts.init(lineChartRef.value)
    lineChart.setOption({
      title: {
        text: '暂无历史分数线数据',
        left: 'center',
        top: 'center',
        textStyle: { color: '#909399', fontSize: 14 }
      },
      xAxis: { show: false },
      yAxis: { show: false },
      series: []
    })
    return
  }

  lineChart = echarts.init(lineChartRef.value)

  const years = ['2023', '2024', '2025']
  const nationalLineBase = [273, 273, 273]
  const series = []
  const legendData = []

  chartMajors.forEach((m, i) => {
    const scores = parseHistoryScores(m.historyScores)
    const scoreLine = m.scoreLine

    // 颜色调色板
    const colorPalette = ['#5470C6', '#91CC75', '#FAC858', '#EE6666', '#73C0DE']
    const color = colorPalette[i % colorPalette.length]

    // 构建分数数据
    let scoreData
    if (scores.length >= 3) {
      // 历史分数线数组：直接使用解析后的数据
      scoreData = scores.map(s => typeof s === 'object' ? s.score : s)
    } else if (scores.length > 0) {
      // 历史数据不足3年，用已有数据 + 当前分数线补充
      scoreData = scores.map(s => typeof s === 'object' ? s.score : s)
      // 补充缺失的年份为当前分数线
      while (scoreData.length < 3) {
        scoreData.unshift(null)
      }
    } else if (scoreLine) {
      // 没有历史数据，但有当前分数线，填充三年
      scoreData = [null, null, scoreLine]
    } else {
      scoreData = [null, null, null]
    }

    // 分数线折线
    series.push({
      name: m.majorName + '(分)',
      type: 'line',
      smooth: true,
      data: scoreData,
      yAxisIndex: 0,
      itemStyle: { color },
      lineStyle: { width: 2 },
      emphasis: { scale: true },
      connectNulls: true
    })
    legendData.push(m.majorName + '(分)')

    // 招生人数柱状（次Y轴）
    const admissionData = [m.admissionCount || 0, m.admissionCount || 0, m.admissionCount || 0]
    series.push({
      name: m.majorName + '(人)',
      type: 'bar',
      data: admissionData,
      yAxisIndex: 1,
      itemStyle: {
        color: new echarts.graphic.LinearGradient(1, 0, 0, 0, [
          { offset: 0, color: color },
          { offset: 1, color: color + '66' }
        ]),
        borderRadius: [0, 4, 4, 0]
      },
      barWidth: 16,
      emphasis: { scale: true }
    })
    legendData.push(m.majorName + '(人)')
  })

  // 国家线（虚线）
  series.push({
    name: '国家线',
    type: 'line',
    data: nationalLineBase,
    lineStyle: { type: 'dashed', color: '#FAAD14', width: 2 },
    itemStyle: { color: '#FAAD14' },
    symbol: 'circle',
    symbolSize: 6,
    yAxisIndex: 0
  })
  legendData.push('国家线')

  lineChart.setOption({
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'cross' },
      formatter: (params) => {
        let html = `<strong>${params[0]?.axisValue}</strong><br/>`
        params.forEach(p => {
          if (p.value != null) {
            const unit = p.seriesName.endsWith('(人)') ? ' 人' : ' 分'
            html += `${p.marker} ${p.seriesName}: <strong>${p.value}${unit}</strong><br/>`
          }
        })
        return html
      }
    },
    legend: {
      data: legendData,
      top: 0,
      type: 'scroll',
      textStyle: { fontSize: 11 }
    },
    grid: { left: 50, right: 50, bottom: 40, top: 50 },
    xAxis: {
      type: 'category',
      data: years,
      boundaryGap: true
    },
    yAxis: [
      {
        type: 'value',
        name: '分数',
        min: 250,
        max: 420,
        axisLabel: { formatter: '{value}' }
      },
      {
        type: 'value',
        name: '招生人数',
        min: 0,
        axisLabel: { formatter: '{value}' }
      }
    ],
    series,
    color: ['#5470C6', '#91CC75', '#FAC858', '#EE6666', '#73C0DE', '#FAAD14']
  })
}

/**
 * 安全解析历史分数线数据
 * 支持多种数据格式：
 * 1. 数字数组：[340, 350, 360]
 * 2. 对象数组：[{score: 340}, {score: 350}, {score: 360}]
 * 3. 带年份的对象数组：[{year: 2024, score: 340}, ...]
 */
const parseHistoryScores = (historyScores) => {
  if (!historyScores) return []

  try {
    const parsed = JSON.parse(historyScores)

    if (!Array.isArray(parsed) || parsed.length === 0) {
      return []
    }

    // 检测数组元素类型并标准化
    const first = parsed[0]

    if (typeof first === 'number') {
      // 格式1：纯数字数组 [340, 350, 360]
      return parsed
    } else if (typeof first === 'object' && first !== null) {
      // 格式2/3：对象数组，尝试提取 score 字段
      return parsed.map(item => {
        if (typeof item === 'number') return item
        if (item.score !== undefined) return item.score
        if (item.value !== undefined) return item.value
        return null
      }).filter(v => v !== null)
    }

    return []
  } catch (e) {
    console.warn('历史分数线 JSON 解析失败:', e)
    return []
  }
}

// ---------- ECharts 力导向图谱 ----------
const renderGraphChart = (data) => {
  if (!graphChartRef.value) return
  if (graphChart) { graphChart.dispose(); graphChart = null }

  graphChart = echarts.init(graphChartRef.value)

  const categoryMap = { 0: '学校', 1: '学院', 2: '专业', 3: '省份' }
  const categoryColor = { 0: '#ee6666', 1: '#5470c6', 2: '#91cc75', 3: '#fac858' }

  graphChart.setOption({
    tooltip: { formatter: '{b}' },
    legend: [
      {
        data: ['学校', '学院', '专业', '省份'],
        bottom: 0,
        textStyle: { fontSize: 12 }
      }
    ],
    series: [{
      type: 'graph',
      layout: 'force',
      roam: true,
      draggable: true,
      label: { show: true, position: 'right', fontSize: 11 },
      categories: [
        { name: '学校', itemStyle: { color: categoryColor[0] } },
        { name: '学院', itemStyle: { color: categoryColor[1] } },
        { name: '专业', itemStyle: { color: categoryColor[2] } },
        { name: '省份', itemStyle: { color: categoryColor[3] } },
      ],
      data: (data.nodes || []).map(node => ({
        ...node,
        symbolSize: node.category === 0 ? 60 : (node.category === 1 ? 40 : (node.category === 2 ? 20 : 30))
      })),
      links: data.links || [],
      lineStyle: {
        show: true,
        color: 'source',
        width: 2,
        curveness: 0.2,
        opacity: 0.8
      },
      force: {
        repulsion: 800,
        edgeLength: [80, 150]
      }
    }]
  })
}

// ---------- 响应式 ----------
const handleResize = () => {
  if (lineChart) lineChart.resize()
  if (graphChart) graphChart.resize()
}

// ---------- 生命周期 ----------
onMounted(() => {
  loadSchoolDetail()
  loadGraphData()
  // 异步加载历年分数线数据
  loadRealScoreLines()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  if (lineChart) { lineChart.dispose(); lineChart = null }
  if (graphChart) { graphChart.dispose(); graphChart = null }
})

const handleBack = () => router.back()
</script>

<style scoped>
.detail-container {
  max-width: 1400px;
  margin: 0 auto;
  padding: 30px;
  background-color: #f5f7fa;
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

/* ---- 顶部 Banner ---- */
.top-section {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.back-btn {
  align-self: flex-start;
  background-color: #409EFF;
  border-color: #409EFF;
}

.school-banner {
  border-radius: 12px;
  overflow: hidden;
}

.banner-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 16px;
}

.banner-left {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.school-name-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.school-name {
  font-size: 24px;
  font-weight: 700;
  color: #303133;
  letter-spacing: 1px;
}

.school-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.banner-right {}

.action-buttons {
  display: flex;
  align-items: center;
  gap: 16px;
}

.admission-summary {
  display: flex;
  gap: 32px;
}

.summary-item {
  text-align: center;
}

.summary-value {
  font-size: 32px;
  font-weight: 700;
  color: #409EFF;
  line-height: 1;
}

.summary-label {
  font-size: 12px;
  color: #909399;
  margin-top: 4px;
}

/* ---- 中段布局 ---- */
.middle-section {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px;
}

@media (max-width: 900px) {
  .middle-section {
    grid-template-columns: 1fr;
  }
}

.chart-card,
.desc-card {
  border-radius: 12px;
  overflow: hidden;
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
}

.line-chart-container {
  width: 100%;
  height: 360px;
}

.school-description {
  font-size: 14px;
  line-height: 2;
  color: #606266;
  text-indent: 2em;
}

/* ---- 招生表格卡片 ---- */
.majors-card {
  border-radius: 12px;
  overflow: hidden;
}

/* ---- 底部图谱卡片 ---- */
.graph-card {
  border-radius: 12px;
  overflow: hidden;
}

.graph-chart-container {
  width: 100%;
  height: 520px;
}

/* 数据来源提示 */
.data-source-tip {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 12px;
  margin-bottom: 10px;
  background: #fdf6ec;
  border-radius: 4px;
  font-size: 12px;
  color: #e6a23c;
}

.data-source-tip .el-icon {
  flex-shrink: 0;
}
</style>
