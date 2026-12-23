<template>
  <div class="graph-explorer">
    <!-- ========== 顶部搜索区 ========== -->
    <div class="search-bar">
      <el-radio-group v-model="searchType" size="default">
        <el-radio-button value="direction">
          <el-icon><Connection /></el-icon>
          查专业生态
        </el-radio-button>
        <el-radio-button value="school">
          <el-icon><School /></el-icon>
          查具体学校
        </el-radio-button>
      </el-radio-group>

      <el-input
        v-model="keyword"
        placeholder="输入专业关键词，如：计算机、人工智能..."
        style="width: 360px;"
        clearable
        @keyup.enter="handleSearch"
      >
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
      </el-input>

      <el-button type="primary" :loading="loading" @click="handleSearch">
        搜索
      </el-button>

      <!-- 图谱动画控制按钮 -->
      <el-button 
        v-if="graph.nodes.length > 0"
        :type="animationEnabled ? 'success' : 'default'"
        @click="toggleAnimation"
        :icon="animationEnabled ? 'VideoPause' : 'VideoPlay'"
        size="default"
      >
        {{ animationEnabled ? '暂停动画' : '播放路径动画' }}
      </el-button>
    </div>

    <!-- ========== 图卡联动主区域 ========== -->
    <div v-loading="loading" class="main-content">
      <!-- 空状态 -->
      <el-empty
        v-if="!loading && schools.length === 0 && graph.nodes.length === 0"
        description="未检索到相关图谱生态，请尝试其他关键词"
      />

      <!-- 图卡双栏 -->
      <el-row :gutter="16" v-show="schools.length > 0 || graph.nodes.length > 0">
        <!-- 左侧：ECharts 力导向图 -->
        <el-col :span="16">
          <el-card shadow="hover" class="chart-card">
            <div ref="graphRef" style="height: calc(100vh - 200px); min-height: 60vh; width: 100%;"></div>
            <!-- 动画控制面板 -->
            <div v-if="animationEnabled" class="animation-panel">
              <div class="animation-info">
                <el-icon><Timer /></el-icon>
                <span>路径动画播放中...</span>
              </div>
              <el-progress 
                :percentage="animationProgress" 
                :stroke-width="4"
                :show-text="false"
                :color="animationColor"
              />
            </div>
          </el-card>
        </el-col>

        <!-- 右侧：学校卡片列表 -->
        <el-col :span="8">
          <el-scrollbar height="calc(100vh - 200px)">
            <div class="card-list">
              <el-card
                v-for="school in schools"
                :key="school.schoolId"
                :id="'card-' + school.schoolId"
                shadow="hover"
                class="school-card"
                :class="{ 'active-card': school.schoolId === activeCardId }"
                @mouseenter="highlightNode(school.schoolId)"
                @mouseleave="downplayNode(school.schoolId)"
              >
                <!-- 学校头部 -->
                <div class="card-header">
                  <el-tag type="primary" effect="dark" size="small">大学</el-tag>
                  <h3 class="school-name">{{ school.schoolName }}</h3>
                  <el-tag v-if="school.province" size="small">{{ school.province }}</el-tag>
                </div>

                <!-- 专业/方向列表 -->
                <div class="major-list" v-if="school.majors && school.majors.length > 0">
                  <div class="major-title">
                    <el-icon><Document /></el-icon>
                    相关方向
                  </div>
                  <div
                    v-for="(major, index) in school.majors.slice(0, 5)"
                    :key="index"
                    class="major-item"
                  >
                    <span class="major-direction">{{ major.direction }}</span>
                    <span class="major-meta">
                      <span v-if="major.admissionCount">招生 {{ major.admissionCount }} 人</span>
                    </span>
                  </div>
                  <div v-if="school.majors.length > 5" class="more-hint">
                    + 还有 {{ school.majors.length - 5 }} 个方向...
                  </div>
                </div>

                <!-- 操作区 -->
                <div class="card-footer">
                  <el-button
                    type="primary"
                    link
                    size="small"
                    @click="goToDetail(school.schoolName)"
                  >
                    查看详情
                    <el-icon><ArrowRight /></el-icon>
                  </el-button>
                </div>
              </el-card>
            </div>
          </el-scrollbar>
        </el-col>
      </el-row>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import * as echarts from 'echarts'
import axios from 'axios'
import { ElMessage } from 'element-plus'
import { Search, Connection, School, Document, ArrowRight, Timer } from '@element-plus/icons-vue'

const router = useRouter()

// ========== 响应式状态 ==========
const searchType = ref('direction')
const keyword = ref('')
const loading = ref(false)
const activeCardId = ref('')

// 图谱 DOM 引用和实例
const graphRef = ref(null)
let chartInstance = null

// 接口数据
const graph = ref({ nodes: [], links: [] })
const schools = ref([])

// ========== 路径动画状态 ==========
const animationEnabled = ref(false)
const animationProgress = ref(0)
const animationColor = ref('#409EFF')
let animationTimer = null
let currentHighlightIndex = ref(0)
let pathNodes = ref([])  // 路径上的节点

// ========== ECharts 初始化 ==========
const initChart = () => {
  if (!graphRef.value) return
  chartInstance = echarts.init(graphRef.value)
  updateChart()
}

const updateChart = () => {
  if (!chartInstance) return

  // 防御性截断：防止极端关键词导致节点爆炸
  let nodes = [...graph.value.nodes]
  let links = [...graph.value.links]
  if (nodes.length > 80) {
    ElMessage.warning('结果生态过于庞大，已为您截断展示核心节点')
    nodes = nodes.slice(0, 80)
    const validIds = new Set(nodes.map(n => n.id))
    links = links.filter(l => validIds.has(l.source) && validIds.has(l.target))
  }

  // categories 定义：0=大学, 1=学院, 2=方向/专业
  const categories = [
    { name: '大学', itemStyle: { color: '#1e40af' } },
    { name: '学院', itemStyle: { color: '#7c3aed' } },
    { name: '专业', itemStyle: { color: '#ea580c' } }
  ]

  // 为节点设置 symbolSize（大学节点更大）
  const processedNodes = nodes.map(node => ({
    ...node,
    symbolSize: node.category === 0 ? 50 : (node.category === 1 ? 30 : 20),
    label: {
      show: true,
      formatter: node.name,
      fontSize: node.category === 0 ? 12 : 10,
      color: '#333'
    }
  }))

  const option = {
    animation: true,
    backgroundColor: '#f8fafc',
    legend: {
      data: categories.map(c => c.name),
      top: 10,
      left: 'center'
    },
    tooltip: {
      trigger: 'item',
      formatter: (params) => {
        if (params.dataType === 'edge') {
          return `${params.data.name || '关联'}`
        }
        return `<b>${params.data.name}</b><br/>类型：${categories[params.data.category]?.name || '未知'}`
      }
    },
    series: [
      {
        type: 'graph',
        layout: 'force',
        roam: true,
        draggable: true,
        label: {
          show: true,
          position: 'right',
          fontSize: 10
        },
        categories: categories,
        force: {
          repulsion: 500,
          edgeLength: [60, 100],
          gravity: 0.1,
          layoutAnimation: true
        },
        lineStyle: {
          width: 1.5,
          color: '#94a3b8',
          curveness: 0.1
        },
        emphasis: {
          focus: 'adjacency',
          lineStyle: { width: 3 },
          itemStyle: { shadowBlur: 10, shadowColor: 'rgba(59, 130, 246, 0.5)' }
        },
        data: processedNodes,
        links: links
      }
    ]
  }

  chartInstance.setOption(option, true)
  bindChartEvents()
}

// ========== 窗口 resize 监听 ==========
const handleResize = () => {
  chartInstance?.resize()
}

onMounted(() => {
  window.addEventListener('resize', handleResize)
  nextTick(() => initChart())
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  stopAnimation()
  chartInstance?.dispose()
  chartInstance = null
})

// ========== 搜索逻辑 ==========
const handleSearch = async () => {
  if (!keyword.value.trim()) {
    ElMessage.warning('请输入搜索关键词')
    return
  }

  if (searchType.value === 'school') {
    router.push({ name: 'SchoolDetail', params: { name: keyword.value.trim() } })
    return
  }

  // direction 模式：查询图谱
  loading.value = true
  activeCardId.value = ''

  try {
    const res = await axios.get('http://localhost:8080/api/graph/search', {
      params: { keyword: keyword.value.trim() }
    })

    if (res.data.success) {
      const data = res.data.data
      graph.value = data.graph || { nodes: [], links: [] }
      schools.value = data.schools || []

      if (schools.value.length === 0 && graph.value.nodes.length === 0) {
        ElMessage.info('未检索到相关图谱生态')
        return
      }

      ElMessage.success(`检索成功：${data.schoolCount} 所高校，${res.data.nodeCount} 个节点`)
      await nextTick()
      // 核心修复：如果实例尚未创建，必须先初始化，再执行更新！
      if (!chartInstance && graphRef.value) {
        chartInstance = echarts.init(graphRef.value)
      }
      updateChart()
    } else {
      ElMessage.error(res.data.message || '图谱检索失败')
    }
  } catch (error) {
    console.error('图谱检索失败:', error)
    ElMessage.error('服务器异常，图谱检索失败')
  } finally {
    loading.value = false
  }
}

// ========== 正向联动：图谱 -> 卡片 ==========
const onChartClick = (params) => {
  const clickedId = params.data?.id
  if (!clickedId) return

  const isSchoolNode = schools.value.some(s => s.schoolId === clickedId)
  if (isSchoolNode) {
    activeCardId.value = clickedId
    nextTick(() => {
      document.getElementById('card-' + clickedId)?.scrollIntoView({
        behavior: 'smooth',
        block: 'center'
      })
    })
  } else {
    activeCardId.value = ''
  }
}

// 在 chart 实例创建后绑定点击事件
const bindChartEvents = () => {
  if (!chartInstance) return
  chartInstance.off('click')
  chartInstance.on('click', onChartClick)
}

// ========== 反向联动：卡片 -> 图谱 ==========
const findNodeIndex = (id) => {
  if (!chartInstance) return -1
  return chartInstance.getModel().getSeriesByIndex(0).getData().findIndex('id', id)
}

const highlightNode = (id) => {
  if (!chartInstance) return
  const idx = findNodeIndex(id)
  if (idx !== -1) {
    chartInstance.dispatchAction({ type: 'highlight', seriesIndex: 0, dataIndex: idx })
  }
}

const downplayNode = () => {
  if (!chartInstance) return
  // downplay 不支持 dataIndex，清除整个系列的高亮
  chartInstance.dispatchAction({ type: 'downplay', seriesIndex: 0 })
}

// ========== 路由跳转 ==========
const goToDetail = (schoolName) => {
  router.push({ name: 'SchoolDetail', query: { schoolName: schoolName } })
}

// ========== 路径动画功能 ==========
const toggleAnimation = () => {
  if (animationEnabled.value) {
    stopAnimation()
  } else {
    startAnimation()
  }
}

const startAnimation = () => {
  if (graph.value.nodes.length === 0) {
    ElMessage.warning('请先搜索图谱数据')
    return
  }
  
  animationEnabled.value = true
  animationProgress.value = 0
  currentHighlightIndex.value = 0
  
  // 按拓扑顺序提取路径节点（大学 -> 学院 -> 专业）
  const universityNodes = graph.value.nodes.filter(n => n.category === 0)
  const departmentNodes = graph.value.nodes.filter(n => n.category === 1)
  const majorNodes = graph.value.nodes.filter(n => n.category === 2)
  
  // 构建路径
  pathNodes.value = []
  
  universityNodes.forEach(univ => {
    pathNodes.value.push(univ)
    
    // 找到该大学关联的学院
    const relatedDepts = graph.value.links
      .filter(l => l.source === univ.id || l.target === univ.id)
      .map(l => l.source === univ.id ? l.target : l.source)
      .filter(id => departmentNodes.some(d => d.id === id))
      .map(id => departmentNodes.find(d => d.id === id))
    
    relatedDepts.forEach(dept => {
      pathNodes.value.push(dept)
      
      // 找到该学院关联的专业
      const relatedMajors = graph.value.links
        .filter(l => l.source === dept.id || l.target === dept.id)
        .map(l => l.source === dept.id ? l.target : l.source)
        .filter(id => majorNodes.some(m => m.id === id))
        .map(id => majorNodes.find(m => m.id === id))
      
      relatedMajors.forEach(major => {
        pathNodes.value.push(major)
      })
    })
  })
  
  // 去重
  const seen = new Set()
  pathNodes.value = pathNodes.value.filter(node => {
    if (seen.has(node.id)) return false
    seen.add(node.id)
    return true
  })
  
  if (pathNodes.value.length === 0) {
    ElMessage.warning('无法构建路径动画')
    animationEnabled.value = false
    return
  }
  
  // 开始逐节点高亮动画
  animateAlongPath()
}

const animateAlongPath = () => {
  if (!animationEnabled.value || !chartInstance) {
    return
  }
  
  const totalNodes = pathNodes.value.length
  const idx = currentHighlightIndex.value % totalNodes
  
  // 清除之前的高亮
  chartInstance.dispatchAction({ type: 'downplay', seriesIndex: 0 })
  
  // 高亮当前节点
  const nodeDataIndex = chartInstance.getModel().getSeriesByIndex(0).getData().findIndex('id', pathNodes.value[idx].id)
  if (nodeDataIndex !== -1) {
    chartInstance.dispatchAction({
      type: 'highlight',
      seriesIndex: 0,
      dataIndex: nodeDataIndex
    })
    
    // 高亮相邻边
    highlightAdjacentEdges(pathNodes.value[idx].id)
  }
  
  // 更新进度
  animationProgress.value = Math.round((currentHighlightIndex.value / totalNodes) * 100)
  
  // 切换到下一个节点
  currentHighlightIndex.value++
  
  // 动画速度：节点多时加快
  const interval = totalNodes > 30 ? 400 : (totalNodes > 15 ? 600 : 800)
  animationTimer = setTimeout(animateAlongPath, interval)
}

const highlightAdjacentEdges = (nodeId) => {
  if (!chartInstance) return
  
  // 获取所有边
  const option = chartInstance.getOption()
  const links = option.series[0].links || []
  
  // 找到与当前节点相连的边
  links.forEach((link, index) => {
    if (link.source === nodeId || link.target === nodeId) {
      chartInstance.dispatchAction({
        type: 'highlight',
        seriesIndex: 0
      })
    }
  })
}

const stopAnimation = () => {
  animationEnabled.value = false
  animationProgress.value = 0
  currentHighlightIndex.value = 0
  
  if (animationTimer) {
    clearTimeout(animationTimer)
    animationTimer = null
  }
  
  // 清除高亮
  if (chartInstance) {
    chartInstance.dispatchAction({ type: 'downplay', seriesIndex: 0 })
  }
}
</script>

<style scoped>
.graph-explorer {
  padding: 16px 20px;
  min-height: 100vh;
  background-color: #f1f5f9;
}

/* ========== 搜索栏 ========== */
.search-bar {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px 20px;
  background: #fff;
  border-radius: 8px;
  margin-bottom: 16px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.08);
}

/* ========== 主内容区 ========== */
.main-content {
  min-height: calc(100vh - 160px);
}

.chart-card {
  border-radius: 8px;
  overflow: hidden;
}

/* ========== 右侧卡片列表 ========== */
.card-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding-right: 4px;
}

.school-card {
  border-radius: 8px;
  transition: all 0.3s ease;
  cursor: default;
}

/* 卡片高亮态 */
.active-card {
  border: 2px solid #3b82f6 !important;
  box-shadow: 0 0 12px rgba(59, 130, 246, 0.3) !important;
  background-color: #eff6ff !important;
}

.card-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
}

.school-name {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: #1e293b;
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* 专业列表 */
.major-list {
  margin-bottom: 12px;
}

.major-title {
  font-size: 12px;
  color: #64748b;
  margin-bottom: 8px;
  display: flex;
  align-items: center;
  gap: 4px;
}

.major-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 5px 8px;
  margin-bottom: 4px;
  background: #f8fafc;
  border-radius: 4px;
  font-size: 12px;
}

.major-direction {
  color: #334155;
  font-weight: 500;
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.major-meta {
  color: #94a3b8;
  font-size: 11px;
  white-space: nowrap;
  margin-left: 8px;
}

.more-hint {
  font-size: 12px;
  color: #94a3b8;
  text-align: center;
  padding: 4px;
}

/* 卡片底部 */
.card-footer {
  display: flex;
  justify-content: flex-end;
  border-top: 1px solid #f1f5f9;
  padding-top: 10px;
}

/* ========== 动画控制面板 ========== */
.animation-panel {
  position: absolute;
  bottom: 20px;
  left: 50%;
  transform: translateX(-50%);
  background: rgba(255, 255, 255, 0.95);
  border-radius: 20px;
  padding: 10px 20px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.15);
  min-width: 200px;
  z-index: 100;
}

.animation-info {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
  font-size: 12px;
  color: #409EFF;
}

.animation-info .el-icon {
  animation: pulse 1s infinite;
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.5; }
}

/* 卡片内图表容器需要相对定位 */
.chart-card {
  position: relative;
}
</style>
