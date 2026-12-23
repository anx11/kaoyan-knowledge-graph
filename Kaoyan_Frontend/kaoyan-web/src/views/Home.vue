<template>
  <div class="app-container">
    <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px;">
      <h1 style="margin: 0; color: #303133;">💻 计算机专业考研智能择校推荐系统</h1>
      <el-menu mode="horizontal" :default-active="$route.path" :ellipsis="false" router style="flex: 1; margin: 0 40px; border-bottom: none; background-color: transparent;">
        <el-menu-item index="/home">首页推荐</el-menu-item>
        <el-menu-item index="/graph-explorer">图谱探索</el-menu-item>
      </el-menu>
      <div class="user-dropdown">
        <el-dropdown @command="handleCommand" trigger="click">
          <span style="cursor: pointer; color: #409EFF; font-size: 16px; font-weight: bold; display: flex; align-items: center;">
            <el-avatar :size="32" style="margin-right: 10px; background-color: #409EFF;">
              {{ currentUser?.nickname?.charAt(0) || currentUser?.username?.charAt(0) || 'U' }}
            </el-avatar>
            {{ currentUser?.nickname || currentUser?.username }}
            <el-icon class="el-icon--right"><ArrowDown /></el-icon>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
<el-dropdown-item command="favorites">⭐ 我的收藏</el-dropdown-item>
              <el-dropdown-item command="profile">👤 修改资料</el-dropdown-item>
              <el-dropdown-item command="logout" divided>🚪 退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </div>
    
    <el-card class="search-card" shadow="hover">
      <el-form :inline="true" class="search-form">
        <el-form-item label="意向省份">
          <el-select v-model="targetProvince" filterable allow-create clearable placeholder="请选择或输入">
            <el-option v-for="item in provinceOptions" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>

        <el-form-item label="目标专业">
          <el-select v-model="targetMajor" placeholder="不选则不限专业" clearable style="width: 280px;">
            <el-option v-for="item in majorOptions" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>

        <el-form-item label="院校层次">
          <el-select v-model="targetLevel" clearable placeholder="不限层次" style="width: 140px;">
            <el-option label="全部" value="全部" />
            <el-option label="985高校" value="985" />
            <el-option label="211高校" value="211" />
            <el-option label="双非院校" value="双非院校" />
          </el-select>
        </el-form-item>

        <el-form-item label="我的预估分">
          <el-input-number v-model="userScore" :min="0" :max="500" />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" :loading="loading" @click="handleSearch" color="#409EFF">
            ✨ 一键智能推荐
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <div class="hero-graph-section" style="text-align: center; margin-top: 24px; margin-bottom: 10px;">
      <el-button type="success" size="large" round @click="router.push('/graph-explorer')" style="font-size: 16px; padding: 20px 40px; box-shadow: 0 4px 12px rgba(103, 194, 58, 0.4);">
        <el-icon style="margin-right: 8px; font-size: 20px;"><DataAnalysis /></el-icon>
        探索全景考研图谱
      </el-button>
    </div>

    <!-- ========== 专业热度排行榜 ========== -->
    <el-card class="hot-rank-card" shadow="never" v-loading="hotRankLoading">
      <template #header>
        <div class="card-header">
          <span class="card-title">
            <el-icon><TrendCharts /></el-icon>
            专业热度排行榜 TOP 10
          </span>
          <el-tag type="danger" size="small">实时更新</el-tag>
        </div>
      </template>
      <div class="hot-rank-content">
        <div
          v-for="(item, index) in hotMajorRankList"
          :key="index"
          class="rank-item"
          @click="handleHotMajorClick(item.majorName)"
        >
          <div class="rank-left">
            <span class="rank-number" :class="getRankClass(index + 1)">{{ index + 1 }}</span>
            <span class="rank-major-name">{{ item.majorName }}</span>
          </div>
          <div class="rank-right">
            <span class="rank-school-count">{{ item.schoolCount }} 所院校</span>
            <span class="rank-plan-count">{{ item.planCount }} 个方向</span>
          </div>
        </div>
        <el-empty v-if="hotMajorRankList.length === 0 && !hotRankLoading" description="暂无热度数据" />
      </div>
    </el-card>

    <el-card class="table-card" shadow="never">
      <!-- ========== 多维排序切换器 ========== -->
      <div style="margin-bottom: 16px; display: flex; align-items: center; gap: 12px;">
        <span style="font-size: 14px; color: #606266;">次级排序：</span>
        <el-radio-group v-model="currentSortType" size="default">
          <el-radio-button value="score">
            📊 历年分数优先
          </el-radio-button>
          <el-radio-button value="count">
            👥 拟招生人数优先
          </el-radio-button>
        </el-radio-group>
        <el-button type="warning" @click="exportToCSV" :disabled="tableData.length === 0" style="margin-left: auto;">  <!-- 【新增】导出CSV按钮 -->
          📥 导出推荐报告 (CSV)
        </el-button>
      </div>

      <el-table 
        :data="sortedRecommendList" 
        v-loading="loading" 
        border 
        stripe 
        style="width: 100%"
        height="calc(100vh - 280px)"
        empty-text="暂无匹配院校，请尝试放宽条件或降低预估分数哦~"
        highlight-current-row
      >
        <el-table-column type="index" label="排名" width="60" align="center" />
        <el-table-column prop="schoolName" label="学校名称" min-width="150" />
        <el-table-column prop="level" label="院校层次" width="100" align="center">  <!-- 【新增】院校层次列 -->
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
        <el-table-column prop="direction" label="研究方向" min-width="220" show-overflow-tooltip>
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

        <el-table-column label="推荐评估" width="120" align="center" fixed="right">
          <template #default="scope">
            <el-tag
              :type="getTagType(scope.row.recommendType)"
              effect="dark"
              size="large"
            >
              {{ scope.row.recommendType }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" align="center" fixed="right">
          <template #default="scope">
            <el-button
              :type="scope.row.isFavorite ? 'warning' : 'info'"
              circle
              @click.stop="handleToggleFavorite(scope.row)"
              :loading="scope.row.favoriteLoading"
              :title="scope.row.isFavorite ? '取消收藏' : '添加收藏'"
            >
              <el-icon :color="scope.row.isFavorite ? '#E6A23C' : '#909399'" :size="16">
                <StarFilled v-if="scope.row.isFavorite" />
                <Star v-else />
              </el-icon>
            </el-button>
            <el-button type="primary" link @click.stop="handleViewDetail(scope.row)">
              查看详情
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- ========== 收藏列表对话框 ========== -->
      <el-dialog v-model="favoritesDialogVisible" title="⭐ 我的收藏" width="900px" destroy-on-close>
        <el-table :data="favoritesList" border stripe max-height="500">
          <el-table-column type="index" label="序号" width="60" align="center" />
          <el-table-column prop="schoolName" label="学校名称" min-width="150" />
          <el-table-column prop="collegeName" label="学院名称" min-width="150" show-overflow-tooltip />
          <el-table-column prop="majorName" label="专业名称" min-width="150" show-overflow-tooltip />
          <el-table-column prop="historyScore" label="历年分数线" width="100" align="center">
            <template #default="scope">
              <span v-if="scope.row.historyScore !== null && scope.row.historyScore !== undefined">
                {{ scope.row.historyScore }} 分
              </span>
              <span v-else style="color: #999;">暂无</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="100" align="center">
            <template #default="scope">
              <el-button
                type="danger"
                size="small"
                @click="handleRemoveFavorite(scope.row)"
              >
                取消收藏
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-dialog>
    </el-card>

  </div>
</template>

<script setup>
import { ref, watch, onMounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import axios from 'axios'
import { ElMessage } from 'element-plus'
import { ArrowDown, Star, StarFilled, DataAnalysis, TrendCharts } from '@element-plus/icons-vue'

const router = useRouter()
const currentUser = ref(JSON.parse(localStorage.getItem('user')) || {})

// 定义响应式变量
const targetMajor = ref('')
const targetProvince = ref('不限')
const targetLevel = ref('全部')  // 【新增】院校层次筛选
const userScore = ref(330)
const loading = ref(false)
const tableData = ref([])

// ========== 专业热度排行榜 ==========
const hotRankLoading = ref(false)
const hotMajorRankList = ref([])

// ========== 多维排序功能 ==========
const currentSortType = ref('score')  // 'score' 历年分数优先, 'count' 拟招生人数优先

// ========== 收藏功能相关 ==========
const favoritesDialogVisible = ref(false)
const favoritesList = ref([])

// 获取用户ID的辅助函数
const getUserId = () => {
  const user = JSON.parse(localStorage.getItem('user') || '{}')
  return user.id || null
}

// ========== 多维排序 computed ==========
import { computed } from 'vue'

// 推荐评估权重映射（数值越小排越前）
const STATUS_WEIGHT = {
  '保底': 1,
  '稳妥': 2,
  '冲刺': 3,
  '高危': 4,
  '暂无数据': 5
}

/**
 * 双重稳定排序：
 * 第一优先级：按推荐评估（保底>稳妥>冲刺>高危>暂无数据）
 * 第二优先级：根据 currentSortType 按分数或录取人数降序
 */
const sortedRecommendList = computed(() => {
  const data = tableData.value
  if (!data || data.length === 0) return []

  return [...data].sort((a, b) => {
    // 第一优先级：按状态权重
    const weightA = STATUS_WEIGHT[a.recommendType] ?? 99
    const weightB = STATUS_WEIGHT[b.recommendType] ?? 99
    if (weightA !== weightB) return weightA - weightB

    // 第二优先级：根据用户选择的排序方式
    if (currentSortType.value === 'count') {
      // 按录取人数降序
      const countA = a.admissionCount ?? 0
      const countB = b.admissionCount ?? 0
      return countB - countA
    } else {
      // 默认按历年分数线降序
      const scoreA = a.historyScore ?? 0
      const scoreB = b.historyScore ?? 0
      return scoreB - scoreA
    }
  })
})

// ========== 收藏相关方法 ==========

/**
 * 切换收藏状态（乐观更新 + 错误回滚）
 */
const handleToggleFavorite = async (row) => {
  // 未登录用户不能收藏
  const userId = getUserId()
  if (!userId) {
    ElMessage.warning('请先登录后再收藏院校')
    router.push('/login')
    return
  }

  // 乐观更新：先保存旧状态，再更新UI
  const oldFavoriteState = row.isFavorite
  row.isFavorite = !oldFavoriteState
  row.favoriteLoading = true

  try {
    const res = await axios.post('http://localhost:8080/api/favorite/toggle', null, {
      params: {
        userId: userId,
        planKey: row.planKey
      }
    })

    if (res.data.success) {
      row.isFavorite = res.data.isFavorite
      ElMessage.success(res.data.message)
    } else {
      // 失败回滚
      row.isFavorite = oldFavoriteState
      ElMessage.error(res.data.message || '操作失败')
    }
  } catch (error) {
    // 错误回滚
    row.isFavorite = oldFavoriteState
    console.error('收藏操作失败:', error)
    ElMessage.error('操作失败，请重试')
  } finally {
    row.favoriteLoading = false
  }
}

/**
 * 打开收藏列表对话框
 */
const handleShowFavorites = async () => {
  const userId = getUserId()
  if (!userId) {
    ElMessage.warning('请先登录后再查看收藏')
    router.push('/login')
    return
  }

  try {
    const res = await axios.get('http://localhost:8080/api/favorite/list', {
      params: { userId: userId }
    })

    if (res.data.success) {
      favoritesList.value = res.data.data || []
      // 初始化收藏加载状态
      favoritesList.value.forEach(row => {
        row.favoriteLoading = false
      })
      favoritesDialogVisible.value = true
    } else {
      ElMessage.error(res.data.message || '获取收藏列表失败')
    }
  } catch (error) {
    console.error('获取收藏列表失败:', error)
    ElMessage.error('获取收藏列表失败')
  }
}

/**
 * 从收藏列表中移除（同时同步主表格状态）
 */
const handleRemoveFavorite = async (row) => {
  const userId = getUserId()
  if (!userId) return

  // 保存当前行的 favoriteLoading 状态用于恢复
  const wasLoading = row.favoriteLoading
  row.favoriteLoading = true

  try {
    const res = await axios.post('http://localhost:8080/api/favorite/toggle', null, {
      params: {
        userId: userId,
        planKey: row.planKey
      }
    })

    if (res.data.success) {
      // 1. 从收藏弹窗列表中移除该行
      favoritesList.value = favoritesList.value.filter(item => item.planKey !== row.planKey)

      // 2. 【修复】强制同步主表格 tableData 中对应行的收藏状态
      const targetRow = tableData.value.find(item => item.planKey === row.planKey)
      if (targetRow) {
        targetRow.isFavorite = false
      }

      ElMessage.success('已取消收藏')
    } else {
      ElMessage.error(res.data.message || '操作失败')
    }
  } catch (error) {
    console.error('取消收藏失败:', error)
    ElMessage.error('操作失败，请重试')
  } finally {
    row.favoriteLoading = wasLoading
  }
}

// ========== 专业热度排行榜 ==========
/**
 * 加载专业热度排行榜 TOP 10
 */
const loadHotMajorRank = async () => {
  hotRankLoading.value = true
  try {
    const res = await axios.get('http://localhost:8080/api/graph/hot-majors')
    if (res.data.success) {
      hotMajorRankList.value = res.data.data || []
    }
  } catch (error) {
    console.error('加载专业热度排行榜失败:', error)
  } finally {
    hotRankLoading.value = false
  }
}

/**
 * 点击热搜专业，自动填充搜索条件并搜索
 */
const handleHotMajorClick = (majorName) => {
  targetMajor.value = majorName
  handleSearch()
}

// ========== 加载专业下拉选项 ==========
const provinceOptions = ['不限', '北京', '上海', '江苏', '浙江', '广东', '山东', '湖北', '四川', '湖南', '陕西']
const majorOptions = ref([])  // 专业下拉选项（从后端加载）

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

onMounted(async () => {
  // 加载专业列表
  await loadMajorOptions()

  // 加载专业热度排行榜
  loadHotMajorRank()

  // 每次进入页面都重新读取 localStorage，确保获取最新数据
  const userStr = localStorage.getItem('user')
  console.log('【Home】刚进入主页，读到的本地缓存字符串:', userStr)

  if (userStr && userStr !== 'null' && userStr !== '{}') {
    try {
      const currentUser = JSON.parse(userStr)
      console.log('【Home】解析后的用户对象:', currentUser)

      let needAutoSearch = false

      // 如果用户有保存的省份，设置到搜索表单
      if (currentUser.province) {
        targetProvince.value = currentUser.province
        needAutoSearch = true
      }
      // 如果用户有保存的分数，设置到搜索表单
      if (currentUser.score) {
        userScore.value = currentUser.score
        needAutoSearch = true
      }

      console.log('【Home】回填到搜索栏后的表单数据:', {
        province: targetProvince.value,
        score: userScore.value
      })

      // 如果带有个人条件，等待DOM更新后，自动触发一次查询展示结果
      if (needAutoSearch) {
        nextTick(() => {
          handleSearch()
        })
      } else {
        // 即使没有个人条件，也执行一次默认查询
        handleSearch()
      }
    } catch (e) {
      console.error('用户数据解析失败:', e)
      handleSearch()
    }
  } else {
    handleSearch()
  }
})

// 监听意向省份变化，自动同步到用户资料
watch(targetProvince, async (newProvince) => {
  if (!newProvince || newProvince === '不限') return
  if (!currentUser.value?.username) return

  try {
    const updateData = {
      ...currentUser.value,
      province: newProvince
    }
    await axios.post('http://localhost:8080/api/user/update', updateData)
    // 更新本地存储的用户数据
    localStorage.setItem('user', JSON.stringify({ ...currentUser.value, province: newProvince }))
    currentUser.value.province = newProvince
  } catch (e) {
    console.error('省份同步失败:', e)
  }
})

const handleSearch = async () => {
  // 拦截逻辑：分数是推荐的灵魂
  if (userScore.value === null || userScore.value === undefined) {
    ElMessage.warning('请务必输入您的【预估分数】，系统需要以此为您精准匹配院校！')
    return
  }

  loading.value = true
  try {
    const userId = getUserId()
    const res = await axios.get('http://localhost:8080/api/recommend', {
      params: {
        targetMajor: targetMajor.value,
        targetProvince: targetProvince.value,
        targetLevel: targetLevel.value,
        userScore: userScore.value,
        userId: userId
      }
    })
    tableData.value = res.data.data || []
    // 初始化收藏加载状态
    tableData.value?.forEach(row => {
      row.favoriteLoading = false
    })
    if (!tableData.value?.length) {
      ElMessage.info('未找到符合条件的学校，试试放宽搜索条件吧~')
    } else if (tableData.value.length === 100) {
      ElMessage.warning('符合条件的院校较多，当前仅展示前 100 所。建议选择【意向省份】或【院校层次】进行精准过滤！')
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

const getTagType = (type) => {
  const map = {
    '保底': 'success',
    '稳妥': 'primary',
    '冲刺': 'warning',
    '高危': 'danger',
    '暂无数据': 'info'
  }
  return map[type] || 'info'
}

// 【新增】获取排名的样式类（前三名特殊颜色）
const getRankClass = (rank) => {
  if (rank === 1) return 'rank-gold'
  if (rank === 2) return 'rank-silver'
  if (rank === 3) return 'rank-bronze'
  return ''
}

// 【新增】获取院校层次的标签类型
const getLevelTagType = (level) => {
  const map = {
    '985': 'danger',    // 红色突出 985
    '211': 'warning',   // 橙色突出 211
    '双非院校': 'info'  // 灰色显示双非
  }
  return map[level] || 'info'
}

// 【新增】导出推荐结果为CSV文件（防中文乱码版）
const exportToCSV = () => {
  // 1. 定义表头
  const headers = ['学校名称', '院校层次', '学院名称', '专业名称', '研究方向', '历年分数线', '拟招生人数', '推荐评估']

  // 2. 映射当前表格数据
  const rows = tableData.value.map(item => [
    item.schoolName || '',
    item.level || '',           // 院校层次：985/211/双非院校
    item.collegeName || '',
    item.majorName || '',
    item.direction || '',
    item.historyScore !== null && item.historyScore !== undefined ? `${item.historyScore} 分` : '暂无',
    item.admissionCount !== null && item.admissionCount !== undefined ? `${item.admissionCount} 人` : '详见官网',
    item.recommendType || ''
  ])

  // 3. 拼接CSV字符串（用双引号包裹防止字段内自带逗号导致错行）
  const csvContent = [
    headers.join(','),
    ...rows.map(row => row.map(cell => `"${cell}"`).join(','))
  ].join('\n')

  // 4. 创建Blob并加入BOM头\uFEFF防止中文乱码
  const blob = new Blob(['\uFEFF' + csvContent], { type: 'text/csv;charset=utf-8;' })

  // 5. 触发浏览器静默下载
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

const handleViewDetail = (row) => {
  const encodedName = encodeURIComponent(row.schoolName)
  router.push({
    name: 'SchoolDetail',
    params: { name: encodedName }
  })
}

const handleLogout = () => {
  localStorage.removeItem('user')
  router.push('/login')
}

const handleCommand = (command) => {
  if (command === 'logout') {
    localStorage.removeItem('user')
    router.push('/login')
  } else if (command === 'profile') {
    router.push('/profile')
  } else if (command === 'favorites') {
    handleShowFavorites()
  }
}
</script>

<style scoped>
.app-container {
  max-width: 100%;
  margin: 0 auto;
  padding: 20px;
  font-family: 'Helvetica Neue', Helvetica, 'PingFang SC', 'Hiragino Sans GB', 'Microsoft YaHei', Arial, sans-serif;
}
.page-title {
  text-align: center;
  color: #303133;
  margin-bottom: 30px;
  font-size: 28px;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-wrap: wrap;
  gap: 8px;
}
.welcome-text {
  font-size: 16px;
  color: #606266;
  font-weight: normal;
}
.search-card {
  margin-bottom: 20px;
  border-radius: 8px;
}
.search-form {
  display: flex;
  justify-content: center;
  flex-wrap: wrap;
  gap: 24px;
  align-items: center;
}

.search-form .el-select {
  width: 180px;
}

.search-form .el-input-number {
  width: 160px;
}

.search-form .el-form-item {
  margin-right: 0;
  margin-bottom: 10px;
}
.table-card {
  border-radius: 8px;
  cursor: pointer;
}
.chart-card {
  border-radius: 8px;
}
:deep(.el-table__row) {
  cursor: pointer;
  transition: background-color 0.2s;
}
:deep(.el-table__row:hover) {
  background-color: #ecf5ff !important;
}
:deep(.el-table__row.current-row) {
  background-color: #d6eaff !important;
}

/* ========== 专业热度排行榜样式 ========== */
.hot-rank-card {
  border-radius: 8px;
  margin-bottom: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.card-header .card-title {
  font-weight: 600;
  font-size: 15px;
  color: #303133;
  display: flex;
  align-items: center;
  gap: 6px;
}

.hot-rank-content {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.rank-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 16px;
  background: #f5f7fa;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
}

.rank-item:hover {
  background: #ecf5ff;
  transform: translateX(4px);
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.15);
}

.rank-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.rank-number {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  font-weight: bold;
  font-size: 14px;
  background: #e0e0e0;
  color: #666;
}

.rank-number.rank-gold {
  background: linear-gradient(135deg, #ffd700, #ffb347);
  color: #8B4513;
}

.rank-number.rank-silver {
  background: linear-gradient(135deg, #c0c0c0, #a8a8a8);
  color: #555;
}

.rank-number.rank-bronze {
  background: linear-gradient(135deg, #cd7f32, #b87333);
  color: #fff;
}

.rank-major-name {
  font-size: 14px;
  color: #303133;
  font-weight: 500;
}

.rank-right {
  display: flex;
  gap: 16px;
  font-size: 12px;
  color: #909399;
}

.rank-school-count {
  color: #409EFF;
}

.rank-plan-count {
  color: #67C23A;
}
</style>
