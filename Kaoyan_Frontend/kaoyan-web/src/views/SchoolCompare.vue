<template>
  <div class="compare-container">
    <!-- 顶部操作区 -->
    <el-card class="control-card" shadow="hover">
      <template #header>
        <div class="card-header">
          <span class="title">
            <el-icon><ScaleToOriginal /></el-icon>
            院校对比
          </span>
          <el-tag type="info" size="small">选择2-3所院校进行横向对比</el-tag>
        </div>
      </template>

      <!-- 目标专业选择 -->
      <div class="major-input">
        <span class="input-label">目标专业：</span>
        <el-select
          v-model="majorName"
          placeholder="不选则不限专业"
          clearable
          style="width: 280px;"
        >
          <el-option v-for="item in majorOptions" :key="item" :label="item" :value="item" />
        </el-select>
        <span class="input-hint">（可选，用于筛选特定专业数据）</span>
      </div>

      <!-- 已选院校列表 -->
      <div class="selected-schools">
        <span class="input-label">已选院校：</span>
        <div class="school-tags">
          <transition-group name="list">
            <el-tag
              v-for="school in selectedSchools"
              :key="school"
              type="primary"
              closable
              @close="handleRemove(school)"
              class="school-tag"
            >
              {{ school }}
            </el-tag>
          </transition-group>
          <span v-if="selectedSchools.length === 0" class="empty-tip">
            暂无选中院校，请从院校列表页添加
          </span>
        </div>
        <span class="count-tip">{{ selectedSchools.length }} / {{ maxSchools }}</span>
      </div>

      <!-- 操作按钮 -->
      <div class="action-buttons">
        <el-button
          type="primary"
          :loading="loading"
          :disabled="selectedSchools.length < 2"
          @click="handleCompare"
        >
          <el-icon><DataAnalysis /></el-icon>
          开始对比
        </el-button>
        <el-button @click="handleClear">
          <el-icon><Delete /></el-icon>
          清空
        </el-button>
        <el-button type="info" @click="showHistory = true" :disabled="historyList.length === 0">
          <el-icon><Clock /></el-icon>
          历史记录 ({{ historyList.length }})
        </el-button>
      </div>
    </el-card>

    <!-- 对比结果区域 -->
    <transition name="fade">
      <el-card v-if="hasResult" class="result-card" shadow="never">
        <template #header>
          <div class="card-header">
            <span class="title">对比结果</span>
            <span class="result-tip" v-if="majorName">
              <el-icon><Filter /></el-icon>
              专业：{{ majorName }}
            </span>
            <el-button type="success" size="small" @click="exportToCSV" v-if="tableData.length > 0">
              <el-icon><Download /></el-icon>
              导出CSV
            </el-button>
          </div>
        </template>

        <!-- 对比表格（横向） -->
        <el-table
          :data="tableData"
          border
          stripe
          style="width: 100%"
          :row-class-name="getRowClassName"
        >
          <el-table-column prop="metric" label="对比指标" width="140" fixed="left" align="center">
            <template #default="scope">
              <span :class="{ 'highlight-row': scope.row.isHighlight }">{{ scope.row.metric }}</span>
            </template>
          </el-table-column>
          <el-table-column
            v-for="(school, index) in compareResult"
            :key="school.schoolName"
            :label="school.schoolName"
            min-width="160"
            align="center"
          >
            <template #default="scope">
              <span :class="{ 'highlight-value': scope.row.isHighlight }">
                {{ formatValue(scope.row[`school${index}`], scope.row.metric) }}
              </span>
            </template>
          </el-table-column>
        </el-table>

        <!-- 差异分析 -->
        <div class="analysis-section" v-if="analysisResult">
          <el-divider content-position="left">
            <el-icon><TrendCharts /></el-icon>
            对比分析
          </el-divider>
          <div class="analysis-content" v-html="analysisResult"></div>
        </div>
      </el-card>
    </transition>

    <!-- 初始空状态 -->
    <el-empty
      v-if="!hasResult && !loading"
      description="请先选择至少2所院校，然后点击「开始对比」"
    >
      <template #image>
        <el-icon :size="80" color="#C0C4CC"><ScaleToOriginal /></el-icon>
      </template>
      <el-button type="primary" @click="$router.push('/recommend')">
        <el-icon><Search /></el-icon>
        去院校推荐页选学校
      </el-button>
    </el-empty>

    <!-- 历史记录抽屉 -->
    <CompareHistoryDrawer v-model="showHistory" @restore="handleCompare" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import axios from 'axios'
import { ElMessage } from 'element-plus'
import { ScaleToOriginal, DataAnalysis, Delete, Download, Filter, TrendCharts, Search, Clock } from '@element-plus/icons-vue'
import { useCompareStore } from '@/stores/compareStore'
import CompareHistoryDrawer from '@/components/CompareHistoryDrawer.vue'

const router = useRouter()
const compareStore = useCompareStore()

// 状态
const majorName = ref('')
const majorOptions = ref([])
const loading = ref(false)
const hasResult = ref(false)
const compareResult = ref([])
const maxSchools = compareStore.MAX_SCHOOLS
const showHistory = ref(false)
const historyList = computed(() => compareStore.getHistory())

// 指标配置（用于矩阵转置）
const metrics = [
  { key: 'level', label: '院校层次' },
  { key: 'province', label: '所在省份' },
  { key: 'majorAdmissionCount', label: '招生人数', highlight: true },
  { key: 'avgScoreLine', label: '历年平均分数线', highlight: true },
  { key: 'avgRating', label: '院校评分' },
  { key: 'ratingCount', label: '评分人数' },
  { key: 'favoriteCount', label: '收藏人数' }
]

// 获取已选院校
const selectedSchools = computed(() => {
  return compareStore.schools.length > 0 ? [...compareStore.schools] : []
})

// 加载专业列表
const loadMajorOptions = async () => {
  try {
    const res = await axios.get('http://localhost:8080/api/major-list')
    if (res.data.success) {
      majorOptions.value = res.data.data || []
    }
  } catch (error) {
    console.error('加载专业列表失败:', error)
  }
}

// 转置后的表格数据
const tableData = computed(() => {
  if (!compareResult.value || compareResult.value.length === 0) return []
  
  return metrics.map(metric => {
    const row = { metric: metric.label, isHighlight: metric.highlight || false }
    compareResult.value.forEach((school, idx) => {
      row[`school${idx}`] = school[metric.key] ?? null
    })
    return row
  })
})

// 差异分析结果
const analysisResult = computed(() => {
  if (!compareResult.value || compareResult.value.length < 2) return ''
  
  let html = '<div class="analysis-items">'
  
  // 招生人数对比
  const admissionCounts = compareResult.value.map(s => s.majorAdmissionCount).filter(v => v && v > 0)
  if (admissionCounts.length >= 2) {
    const maxAdmission = Math.max(...admissionCounts)
    const bestSchool = compareResult.value.find(s => s.majorAdmissionCount === maxAdmission)
    html += `<div class="analysis-item"><span class="label">招生最多：</span><span class="value highlight">${bestSchool.schoolName}</span>（${maxAdmission}人）</div>`
  }
  
  // 分数线对比（分数线越低越好考）
  const scores = compareResult.value.map(s => s.avgScoreLine).filter(v => v && v > 0)
  if (scores.length >= 2) {
    const minScore = Math.min(...scores)
    const displayScore = Number(minScore.toFixed(2))
    const bestSchool = compareResult.value.find(s => s.avgScoreLine === minScore)
    html += `<div class="analysis-item"><span class="label">分数线最低：</span><span class="value success">${bestSchool.schoolName}</span>（${displayScore}分）</div>`
  }
  
  // 评分对比
  const ratings = compareResult.value.map(s => s.avgRating).filter(v => v && v > 0)
  if (ratings.length >= 2) {
    const maxRating = Math.max(...ratings)
    const bestSchool = compareResult.value.find(s => s.avgRating === maxRating)
    html += `<div class="analysis-item"><span class="label">评分最高：</span><span class="value">${bestSchool.schoolName}</span>（${maxRating.toFixed(1)}分）</div>`
  }
  
  html += '</div>'
  return html
})

// 格式化数值显示
const formatValue = (value, metric) => {
  if (value === null || value === undefined) return '-'
  
  if (metric === '招生人数' || metric === '评分人数' || metric === '收藏人数') {
    return value > 0 ? value : '-'
  }
  
  if (metric === '历年平均分数线') {
    return value > 0 ? value.toFixed(1) : '-'
  }
  
  if (metric === '院校评分') {
    return value > 0 ? value.toFixed(1) : '-'
  }
  
  return value
}

// 行样式
const getRowClassName = ({ row }) => {
  return row.isHighlight ? 'highlight-row' : ''
}

// 开始对比
const handleCompare = async () => {
  if (selectedSchools.value.length < 2) {
    ElMessage.warning('请至少选择2所院校进行对比')
    return
  }

  // 同步专业名称到 store
  compareStore.setMajor(majorName.value)
  // 保存到历史记录
  compareStore.saveToHistory()

  loading.value = true

  try {
    const res = await axios.post('http://localhost:8080/api/compare/schools', {
      schoolNames: selectedSchools.value,
      majorName: majorName.value || null
    })

    if (res.data.code === 200) {
      compareResult.value = res.data.data || []
      hasResult.value = true
      if (compareResult.value.length === 0) {
        ElMessage.warning('未找到对比数据，请检查院校名称是否正确')
      } else {
        ElMessage.success(`对比成功，共获取 ${compareResult.value.length} 所院校数据`)
      }
    } else {
      ElMessage.error(res.data.message || '对比失败')
    }
  } catch (error) {
    console.error('对比失败:', error)
    ElMessage.error('对比请求失败，请检查网络或后端服务')
  } finally {
    loading.value = false
  }
}

// 移除院校
const handleRemove = (schoolName) => {
  compareStore.removeSchool(schoolName)
  // 如果当前有结果且院校不在列表中，刷新结果
  if (hasResult.value) {
    const remaining = selectedSchools.value.filter(s => s !== schoolName)
    if (remaining.length < 2) {
      hasResult.value = false
      compareResult.value = []
    }
  }
}

// 清空
const handleClear = () => {
  compareStore.clearSchools()
  majorName.value = ''
  hasResult.value = false
  compareResult.value = []
}

// 导出CSV
const exportToCSV = () => {
  if (tableData.value.length === 0) return

  const headers = ['对比指标', ...compareResult.value.map(s => s.schoolName)]
  const rows = tableData.value.map(row => {
    const cells = [row.metric]
    compareResult.value.forEach((_, idx) => {
      cells.push(formatValue(row[`school${idx}`], row.metric))
    })
    return cells
  })

  let csv = '\uFEFF' // BOM for UTF-8
  csv += headers.join(',') + '\n'
  rows.forEach(row => {
    csv += row.join(',') + '\n'
  })

  const blob = new Blob([csv], { type: 'text/csv;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `院校对比_${new Date().toLocaleDateString()}.csv`
  a.click()
  URL.revokeObjectURL(url)
  ElMessage.success('导出成功')
}

onMounted(async () => {
  // 加载专业列表
  await loadMajorOptions()

  // 恢复专业名称
  if (compareStore.majorName) {
    majorName.value = compareStore.majorName
  }

  // 自动触发对比（如果有已选院校 >= 2 所）
  if (selectedSchools.value.length >= 2) {
    await handleCompare()
  }
})

// 监听院校列表变化，自动触发对比
watch(selectedSchools, async (newList) => {
  if (newList.length >= 2 && !hasResult.value) {
    await handleCompare()
  }
})

// 路由离开时清空托盘
onBeforeUnmount(() => {
  compareStore.clearSchools()
})
</script>

<style scoped>
.compare-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px;
}

.control-card {
  margin-bottom: 20px;
  border-radius: 12px;
}

.card-header {
  display: flex;
  align-items: center;
  gap: 12px;
}

.title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
  font-size: 16px;
  color: #303133;
}

.major-input {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
  flex-wrap: wrap;
}

.input-label {
  font-weight: 500;
  color: #606266;
  flex-shrink: 0;
}

.input-hint {
  font-size: 12px;
  color: #909399;
}

.selected-schools {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  margin-bottom: 16px;
  flex-wrap: wrap;
}

.school-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  flex: 1;
}

.school-tag {
  font-size: 13px;
}

.empty-tip {
  font-size: 13px;
  color: #909399;
}

.count-tip {
  font-size: 12px;
  color: #909399;
  flex-shrink: 0;
  padding: 4px 8px;
  background: #f5f7fa;
  border-radius: 4px;
}

.action-buttons {
  display: flex;
  gap: 12px;
}

.result-card {
  border-radius: 12px;
}

.result-tip {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 13px;
  color: #409EFF;
  background: #ecf5ff;
  padding: 4px 12px;
  border-radius: 4px;
}

/* 高亮行样式 */
:deep(.highlight-row) {
  background-color: #fffbe6 !important;
}

.highlight-value {
  font-weight: 600;
  color: #E6A23C;
}

:deep(.el-table .highlight-row:hover > td) {
  background-color: #fff3c4 !important;
}

/* 差异分析 */
.analysis-section {
  margin-top: 24px;
  padding: 16px;
  background: #f5f7fa;
  border-radius: 8px;
}

:deep(.el-divider__text) {
  display: flex;
  align-items: center;
  gap: 6px;
}

.analysis-content {
  padding: 12px 0;
}

:deep(.analysis-items) {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

:deep(.analysis-item) {
  font-size: 14px;
  line-height: 1.6;
}

:deep(.analysis-item .label) {
  color: #606266;
  margin-right: 8px;
}

:deep(.analysis-item .value) {
  font-weight: 600;
}

:deep(.analysis-item .value.highlight) {
  color: #E6A23C;
}

:deep(.analysis-item .value.success) {
  color: #67C23A;
}

/* 空状态 */
.empty-tip-wrapper {
  margin-top: 40px;
}

/* 动画 */
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.3s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

.list-enter-active,
.list-leave-active {
  transition: all 0.3s ease;
}

.list-enter-from,
.list-leave-to {
  opacity: 0;
  transform: translateX(-10px);
}
</style>
