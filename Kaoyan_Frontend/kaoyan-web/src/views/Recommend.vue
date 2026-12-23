<template>
  <div class="recommend-container">
    <el-card class="search-card" shadow="hover">
      <template #header>
        <div class="card-header">
          <span class="title">
            <el-icon><Search /></el-icon>
            智能择校推荐
          </span>
          <el-tag type="success" size="small">根据您的分数智能匹配</el-tag>
        </div>
      </template>

      <el-form :inline="true" class="search-form">
        <el-form-item label="意向省份">
          <el-select v-model="searchForm.targetProvince" filterable allow-create clearable placeholder="请选择或输入" style="width: 180px;">
            <el-option v-for="item in provinceOptions" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>

        <el-form-item label="目标专业">
          <el-select v-model="searchForm.targetMajor" placeholder="不选则不限专业" clearable style="width: 240px;">
            <el-option v-for="item in majorOptions" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>

        <el-form-item label="院校层次">
          <el-select v-model="searchForm.targetLevel" clearable placeholder="不限层次" style="width: 140px;">
            <el-option label="全部" value="全部" />
            <el-option label="985高校" value="985" />
            <el-option label="211高校" value="211" />
            <el-option label="双非院校" value="双非院校" />
          </el-select>
        </el-form-item>

        <el-form-item label="我的预估分">
          <el-input-number v-model="searchForm.userScore" :min="0" :max="500" style="width: 160px;" />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" :loading="loading" @click="handleSearch" color="#409EFF">
            <el-icon><Search /></el-icon>
            一键智能推荐
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 推荐结果表格 -->
    <el-card class="result-card" shadow="never" v-show="hasSearched">
      <template #header>
        <div class="result-header">
          <span class="title">推荐结果</span>
          <span class="result-count" v-if="tableData.length > 0">
            共找到 <strong>{{ tableData.length }}</strong> 所院校
          </span>
          <el-button
            type="warning"
            @click="exportToCSV"
            :disabled="tableData.length === 0"
            style="margin-left: auto;"
          >
            <el-icon><Download /></el-icon>
            导出CSV
          </el-button>
        </div>
      </template>

      <!-- 排序切换器 -->
      <div class="sort-bar" v-if="tableData.length > 0">
        <span class="sort-label">次级排序：</span>
        <el-radio-group v-model="currentSortType" size="default">
          <el-radio-button value="score">
            <el-icon><TrendCharts /></el-icon>
            历年分数优先
          </el-radio-button>
          <el-radio-button value="count">
            <el-icon><User /></el-icon>
            拟招生人数优先
          </el-radio-button>
        </el-radio-group>
      </div>

      <el-table
        :data="sortedRecommendList"
        v-loading="loading"
        border
        stripe
        style="width: 100%"
        height="calc(100vh - 320px)"
        empty-text="暂无匹配院校，请尝试放宽条件或调整预估分数~"
        highlight-current-row
      >
        <el-table-column type="index" label="排名" width="60" align="center" />
        <el-table-column prop="schoolName" label="学校名称" min-width="150" />
        <el-table-column prop="level" label="院校层次" width="100" align="center">
          <template #default="scope">
            <el-tag v-if="scope.row.level" :type="getLevelTagType(scope.row.level)" size="small">
              {{ scope.row.level }}
            </el-tag>
            <span v-else style="color: #999;">暂无</span>
          </template>
        </el-table-column>
        <el-table-column prop="collegeName" label="学院名称" min-width="180" show-overflow-tooltip />
        <el-table-column prop="majorName" label="专业名称" min-width="180" show-overflow-tooltip>
          <template #default="scope">
            <span v-if="scope.row.majorNames">{{ scope.row.majorNames }}</span>
            <span v-else>{{ scope.row.majorName }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="direction" label="研究方向" min-width="200" show-overflow-tooltip>
          <template #default="scope">
            <span v-if="scope.row.direction">{{ scope.row.direction }}</span>
            <span v-else style="color: #999;">无</span>
          </template>
        </el-table-column>
        <el-table-column prop="historyScore" label="历年分数线" width="100" align="center">
          <template #default="scope">
            <span v-if="scope.row.historyScore !== null && scope.row.historyScore !== undefined">
              {{ scope.row.historyScore }} 分
            </span>
            <span v-else style="color: #999;">暂无</span>
          </template>
        </el-table-column>
        <el-table-column prop="admissionCount" label="拟招生人数" width="110" align="center">
          <template #default="scope">
            <span
              v-if="scope.row.admissionCount !== null && scope.row.admissionCount !== undefined && scope.row.admissionCount > 0"
              :style="{
                color: currentSortType === 'count' ? '#409EFF' : 'inherit',
                fontWeight: currentSortType === 'count' ? 'bold' : 'normal'
              }"
            >
              {{ scope.row.admissionCount }} 人
            </span>
            <span v-else style="color: #909399;">详见官网</span>
          </template>
        </el-table-column>
        <el-table-column label="推荐评估" width="100" align="center" fixed="right">
          <template #default="scope">
            <el-tag :type="getTagType(scope.row.recommendType)" effect="dark" size="large">
              {{ scope.row.recommendType }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220" align="center" fixed="right">
          <template #default="scope">
            <el-button
              :type="scope.row.isFavorite ? 'warning' : 'default'"
              circle
              @click.stop="handleToggleFavorite(scope.row)"
              :loading="scope.row.favoriteLoading"
              :title="scope.row.isFavorite ? '取消收藏' : '添加收藏'"
            >
              <el-icon :color="scope.row.isFavorite ? '#FFFFFF' : '#909399'" :size="16">
                <StarFilled v-if="scope.row.isFavorite" />
                <Star v-else />
              </el-icon>
            </el-button>
            <el-button
              type="primary"
              circle
              @click.stop="handleOpenRating(scope.row)"
              :title="'给该校评分'"
            >
              <el-icon :size="16"><Edit /></el-icon>
            </el-button>
            <el-button type="primary" link @click.stop="handleViewDetail(scope.row)">
              查看详情
            </el-button>
            <el-button
              :type="isInCompare(scope.row.schoolName) ? 'success' : 'default'"
              link
              @click.stop="handleToggleCompare(scope.row)"
            >
              <el-icon><ScaleToOriginal /></el-icon>
              {{ isInCompare(scope.row.schoolName) ? '已选' : '对比' }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 未搜索时的引导提示 -->
    <el-empty v-if="!hasSearched && !loading" description="请输入搜索条件开始智能推荐" />

    <!-- 评分弹窗 -->
    <el-dialog
      v-model="ratingDialogVisible"
      :title="'请对 ' + currentRatingSchool + ' 进行评价'"
      width="420px"
      :close-on-click-modal="false"
    >
      <div class="rating-dialog-content">
        <div class="rating-label">选择评分：</div>
        <el-rate
          v-model="ratingScore"
          :max="5"
          show-text
          :texts="['很差', '较差', '一般', '良好', '很棒']"
          @change="handleSubmitRating"
        />
      </div>
    </el-dialog>

    <!-- 院校对比托盘（仅在推荐页面显示） -->
    <CompareTray />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import axios from 'axios'
import { ElMessage } from 'element-plus'
import { Search, Star, StarFilled, Download, TrendCharts, User, Edit, ScaleToOriginal } from '@element-plus/icons-vue'
import { useCompareStore } from '@/stores/compareStore'
import CompareTray from '@/components/CompareTray.vue'

const router = useRouter()
const compareStore = useCompareStore()

// 搜索表单
const searchForm = ref({
  targetMajor: '',
  targetProvince: '不限',
  targetLevel: '全部',
  userScore: 330
})

// 状态
const loading = ref(false)
const hasSearched = ref(false)
const tableData = ref([])
const majorOptions = ref([])
const provinceOptions = ref(['不限'])

// 加载省份列表
const loadProvinceOptions = async () => {
  try {
    const res = await axios.get('http://localhost:8080/api/user/provinces')
    if (res.data.code === 200 && res.data.data) {
      provinceOptions.value = ['不限', ...res.data.data]
    }
  } catch (e) {
    console.error('获取省份列表失败', e)
  }
}

// 排序
const currentSortType = ref('score')

// 评分相关
const ratingDialogVisible = ref(false)
const currentRatingSchool = ref('')
const ratingScore = ref(0)
const ratingLoading = ref(false)

// 推荐评估权重
const STATUS_WEIGHT = {
  '保底': 1,
  '稳妥': 2,
  '冲刺': 3,
  '高危': 4,
  '暂无数据': 5
}

// 计算属性：排序后的列表
const sortedRecommendList = computed(() => {
  if (!tableData.value?.length) return []

  return [...tableData.value].sort((a, b) => {
    const weightA = STATUS_WEIGHT[a.recommendType] ?? 99
    const weightB = STATUS_WEIGHT[b.recommendType] ?? 99
    if (weightA !== weightB) return weightA - weightB

    if (currentSortType.value === 'count') {
      return (b.admissionCount ?? 0) - (a.admissionCount ?? 0)
    } else {
      return (b.historyScore ?? 0) - (a.historyScore ?? 0)
    }
  })
})

// 获取用户信息
const getUserId = () => {
  const user = JSON.parse(localStorage.getItem('user') || '{}')
  return user.id || null
}

const getUsername = () => {
  const user = JSON.parse(localStorage.getItem('user') || '{}')
  return user.username || null
}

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

// 【关键】严格校验的用户信息获取
const getValidatedUserInfo = () => {
  const userStr = localStorage.getItem('user')
  if (!userStr || userStr === 'null' || userStr === '{}') {
    return null
  }

  try {
    const user = JSON.parse(userStr)
    const score = user?.score
    const major = user?.targetMajor || user?.major
    const province = user?.province

    // 严格校验：分数必须在合理区间 (0-500)
    if (score !== null && score !== undefined && (score < 0 || score > 500)) {
      return null
    }

    return { score, major, province }
  } catch {
    return null
  }
}

// 【关键】onMounted 自动推荐（严格校验版）
onMounted(async () => {
  // 1. 加载专业列表和省份列表
  await Promise.all([loadMajorOptions(), loadProvinceOptions()])

  // 2. 获取并校验用户信息
  const userInfo = getValidatedUserInfo()

  if (userInfo && userInfo.score !== null && userInfo.score !== undefined) {
    // 3. 只有分数在合法区间才回填并自动搜索
    searchForm.value.userScore = userInfo.score
    searchForm.value.targetProvince = userInfo.province || '不限'

    if (userInfo.major) {
      searchForm.value.targetMajor = userInfo.major
    }

    // 4. 等待DOM更新后触发搜索
    setTimeout(() => {
      handleSearch()
    }, 100)
  }
})

// 监听省份变化，同步到用户资料
watch(() => searchForm.value.targetProvince, async (newProvince) => {
  if (!newProvince || newProvince === '不限') return

  const user = JSON.parse(localStorage.getItem('user') || '{}')
  if (!user?.username) return

  try {
    await axios.post('http://localhost:8080/api/user/update', { ...user, province: newProvince })
    localStorage.setItem('user', JSON.stringify({ ...user, province: newProvince }))
  } catch (e) {
    console.error('省份同步失败:', e)
  }
})

// 搜索
const handleSearch = async () => {
  if (searchForm.value.userScore === null || searchForm.value.userScore === undefined) {
    ElMessage.warning('请务必输入您的【预估分数】！')
    return
  }

  loading.value = true
  hasSearched.value = true

  try {
    const userId = getUserId()
    const res = await axios.get('http://localhost:8080/api/recommend', {
      params: {
        targetMajor: searchForm.value.targetMajor,
        targetProvince: searchForm.value.targetProvince,
        targetLevel: searchForm.value.targetLevel,
        userScore: searchForm.value.userScore,
        userId: userId
      }
    })

    tableData.value = res.data.data || []
    tableData.value?.forEach(row => {
      row.favoriteLoading = false
    })

    if (!tableData.value?.length) {
      ElMessage.info('未找到符合条件的学校，试试放宽搜索条件吧~')
    } else if (tableData.value.length === 100) {
      ElMessage.warning('符合条件的院校较多，当前仅展示前100所。建议添加省份或层次条件进行精准过滤！')
    } else {
      ElMessage.success(`查询成功！为您智能匹配到 ${tableData.value.length} 所院校。`)
    }
  } catch (error) {
    console.error(error)
    ElMessage.error('糟糕，服务器开小差了，请检查后端是否运行正常~')
  } finally {
    loading.value = false
  }
}

// 收藏切换
const handleToggleFavorite = async (row) => {
  const userId = getUserId()
  if (!userId) {
    ElMessage.warning('请先登录后再收藏院校')
    return router.push('/login')
  }

  const oldState = row.isFavorite
  row.isFavorite = !oldState  // 乐观更新：先切换状态
  row.favoriteLoading = true

  try {
    const res = await axios.post('http://localhost:8080/api/favorite/toggle', null, {
      params: { userId, planKey: row.planKey }
    })

    // 后端返回 success: true/false
    if (res.data.success) {
      row.isFavorite = res.data.isFavorite
      ElMessage.success(res.data.message)
    } else {
      row.isFavorite = oldState  // 失败则回滚
      ElMessage.error(res.data.message || '操作失败')
    }
  } catch (error) {
    row.isFavorite = oldState  // 异常也回滚
    ElMessage.error('操作失败，请重试')
  } finally {
    row.favoriteLoading = false
  }
}

// 查看详情
const handleViewDetail = (row) => {
  router.push({ name: 'SchoolDetail', params: { name: encodeURIComponent(row.schoolName) } })
}

// 打开评分弹窗（重置表单）
const handleOpenRating = (row) => {
  ratingScore.value = 0
  currentRatingSchool.value = row.schoolName
  ratingDialogVisible.value = true
}

// 提交评分（星级点击即自动提交）
const handleSubmitRating = async () => {
  if (ratingScore.value === 0) return

  let userId = null
  const userStr = localStorage.getItem('user')

  try {
    if (userStr && userStr !== 'null' && userStr !== '{}') {
      const user = JSON.parse(userStr)
      userId = user.id || user.username || null
    }
  } catch (e) {
    userId = null
  }

  if (!userId) {
    ratingDialogVisible.value = false
    ratingScore.value = 0
    ElMessage.error('用户未登录或登录状态失效')
    return
  }

  ratingLoading.value = true
  try {
    const username = getUsername()
    const res = await axios.post('http://localhost:8080/api/rating/add', {
      schoolName: currentRatingSchool.value,
      rating: ratingScore.value,
      username: username
    })

    if (res.data.code === 200) {
      ratingDialogVisible.value = false
      ratingScore.value = 0
      ElMessage.success(res.data.message || '评分成功，感谢您的反馈！')
    } else {
      ElMessage.error(res.data.message || '评分失败，请重试')
    }
  } catch (error) {
    ElMessage.error('评分失败，请检查网络或后端服务')
  } finally {
    ratingLoading.value = false
  }
}

// 导出CSV
const exportToCSV = () => {
  const headers = ['学校名称', '院校层次', '学院名称', '专业名称', '研究方向', '历年分数线', '拟招生人数', '推荐评估']
  const rows = tableData.value.map(item => [
    item.schoolName || '',
    item.level || '',
    item.collegeName || '',
    item.majorName || '',
    item.direction || '',
    item.historyScore !== null && item.historyScore !== undefined ? `${item.historyScore} 分` : '暂无',
    item.admissionCount !== null && item.admissionCount !== undefined ? `${item.admissionCount} 人` : '详见官网',
    item.recommendType || ''
  ])

  const csvContent = [
    headers.join(','),
    ...rows.map(row => row.map(cell => `"${cell}"`).join(','))
  ].join('\n')

  const blob = new Blob(['\uFEFF' + csvContent], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.setAttribute('download', `智能择校推荐报告_${new Date().toISOString().slice(0, 10)}.csv`)
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(url)

  ElMessage.success('报告导出成功！')
}

// 标签类型
const getTagType = (type) => {
  const map = { '保底': 'success', '稳妥': 'primary', '冲刺': 'warning', '高危': 'danger', '暂无数据': 'info' }
  return map[type] || 'info'
}

const getLevelTagType = (level) => {
  const map = { '985': 'danger', '211': 'warning', '双非院校': 'info' }
  return map[level] || 'info'
}

// 对比功能
const isInCompare = (schoolName) => {
  return compareStore.isSelected(schoolName)
}

const handleToggleCompare = (row) => {
  // 参数检查
  if (!row || !row.schoolName) {
    console.error('对比功能异常：缺少院校数据')
    return
  }

  // 登录检查
  const user = JSON.parse(localStorage.getItem('user') || '{}')
  if (!user || !user.username) {
    ElMessage.warning('请先登录后再使用对比功能')
    router.push('/login')
    return
  }

  const schoolName = row.schoolName
  if (compareStore.isSelected(schoolName)) {
    compareStore.removeSchool(schoolName)
    ElMessage.success(`已从对比列表移除「${schoolName}」`)
  } else {
    if (compareStore.isFull()) {
      ElMessage.warning(`对比列表已满，最多只能添加 ${compareStore.MAX_SCHOOLS} 所院校`)
      return
    }
    const added = compareStore.addSchool(schoolName)
    if (added) {
      ElMessage.success(`已添加「${schoolName}」到对比列表`)
    }
  }
}
</script>

<style scoped>
.recommend-container {
  max-width: 100%;
}

.search-card {
  margin-bottom: 20px;
  border-radius: 8px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.card-header .title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
  font-size: 16px;
  color: #303133;
}

.search-form {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  align-items: center;
}

.search-form .el-form-item {
  margin-bottom: 0;
}

.result-card {
  border-radius: 8px;
}

.result-header {
  display: flex;
  align-items: center;
  gap: 12px;
}

.result-header .title {
  font-weight: 600;
  font-size: 15px;
  color: #303133;
}

.result-count {
  color: #606266;
  font-size: 14px;
}

.sort-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
  padding: 12px;
  background: #f5f7fa;
  border-radius: 6px;
}

.sort-label {
  font-size: 14px;
  color: #606266;
}

:deep(.el-table__row) {
  cursor: pointer;
  transition: background-color 0.2s;
}

:deep(.el-table__row:hover) {
  background-color: #ecf5ff !important;
}

.rating-dialog-content {
  padding: 10px 0;
}

.rating-label {
  font-size: 14px;
  color: #606266;
  margin-bottom: 8px;
}
</style>
