<template>
  <div class="favorites-container">
    <el-card class="main-card" shadow="hover">
      <template #header>
        <div class="card-header">
          <span class="title">
            <el-icon><Star /></el-icon>
            我的收藏
          </span>
          <el-tag type="warning" size="small">共 {{ favoritesList.length }} 所院校</el-tag>
        </div>
      </template>

      <el-table
        :data="favoritesList"
        v-loading="loading"
        border
        stripe
        style="width: 100%"
        height="calc(100vh - 220px)"
        empty-text="您还没有收藏任何院校，快去推荐页面看看吧~"
      >
        <el-table-column type="index" label="序号" width="60" align="center" />
        <el-table-column prop="schoolName" label="学校名称" min-width="150">
          <template #default="scope">
            <el-link type="primary" @click="handleViewDetail(scope.row)">
              {{ scope.row.schoolName }}
            </el-link>
          </template>
        </el-table-column>
        <el-table-column prop="level" label="院校层次" width="100" align="center">
          <template #default="scope">
            <el-tag v-if="scope.row.level" :type="getLevelTagType(scope.row.level)" size="small">
              {{ scope.row.level }}
            </el-tag>
            <span v-else style="color: #999;">暂无</span>
          </template>
        </el-table-column>
        <el-table-column prop="collegeName" label="学院名称" min-width="180" show-overflow-tooltip />
        <el-table-column prop="majorName" label="专业名称" min-width="150" show-overflow-tooltip />
        <el-table-column prop="direction" label="研究方向" min-width="200" show-overflow-tooltip>
          <template #default="scope">
            <span v-if="scope.row.direction">{{ scope.row.direction }}</span>
            <span v-else style="color: #999;">无</span>
          </template>
        </el-table-column>
        <el-table-column prop="historyScore" label="历年分数线" width="100" align="center">
          <template #default="scope">
            <el-tag v-if="scope.row.historyScore !== null && scope.row.historyScore !== undefined" type="success">
              {{ scope.row.historyScore }} 分
            </el-tag>
            <span v-else style="color: #999;">暂无</span>
          </template>
        </el-table-column>
        <el-table-column prop="admissionCount" label="拟招生人数" width="100" align="center">
          <template #default="scope">
            <span v-if="scope.row.admissionCount > 0">{{ scope.row.admissionCount }} 人</span>
            <span v-else style="color: #909399;">详见官网</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" align="center" fixed="right">
          <template #default="scope">
            <el-button type="danger" size="small" @click="handleRemove(scope.row)">
              <el-icon><Delete /></el-icon>
              取消收藏
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import axios from 'axios'
import { ElMessage } from 'element-plus'
import { Star, Delete } from '@element-plus/icons-vue'

const router = useRouter()

const loading = ref(false)
const favoritesList = ref([])

const getUserId = () => {
  const user = JSON.parse(localStorage.getItem('user') || '{}')
  return user.id || null
}

const loadFavorites = async () => {
  const userId = getUserId()
  if (!userId) {
    ElMessage.warning('请先登录')
    router.push('/login')
    return
  }

  loading.value = true
  try {
    const res = await axios.get('http://localhost:8080/api/favorite/list', {
      params: { userId }
    })

    if (res.data.success) {
      favoritesList.value = res.data.data || []
    } else {
      ElMessage.error(res.data.message || '获取收藏列表失败')
    }
  } catch (error) {
    console.error('获取收藏列表失败:', error)
    ElMessage.error('获取收藏列表失败')
  } finally {
    loading.value = false
  }
}

const handleRemove = async (row) => {
  const userId = getUserId()
  if (!userId) return

  try {
    const res = await axios.post('http://localhost:8080/api/favorite/toggle', null, {
      params: { userId, planKey: row.planKey }
    })

    if (res.data.success) {
      favoritesList.value = favoritesList.value.filter(item => item.planKey !== row.planKey)
      ElMessage.success('已取消收藏')
    } else {
      ElMessage.error(res.data.message || '操作失败')
    }
  } catch (error) {
    ElMessage.error('操作失败，请重试')
  }
}

const handleViewDetail = (row) => {
  router.push({ name: 'SchoolDetail', params: { name: encodeURIComponent(row.schoolName) } })
}

const getLevelTagType = (level) => {
  const map = { '985': 'danger', '211': 'warning', '双非院校': 'info' }
  return map[level] || 'info'
}

onMounted(() => {
  loadFavorites()
})
</script>

<style scoped>
.favorites-container {
  max-width: 100%;
}

.main-card {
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
</style>
