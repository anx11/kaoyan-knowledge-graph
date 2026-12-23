<template>
  <div class="ratings-container">
    <el-card class="main-card" shadow="hover">
      <template #header>
        <div class="card-header">
          <span class="title">
            <el-icon><StarFilled /></el-icon>
            我的评分
          </span>
          <el-tag type="info" size="small">共 {{ ratingsList.length }} 条评分记录</el-tag>
        </div>
      </template>

      <el-table
        :data="ratingsList"
        v-loading="loading"
        border
        stripe
        style="width: 100%"
        height="calc(100vh - 220px)"
        empty-text="您还没有评分任何院校，快去推荐页面看看吧~"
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
        <el-table-column prop="rating" label="我的评分" width="120" align="center">
          <template #default="scope">
            <el-rate v-model="scope.row.rating" disabled text-color="#ff9900" />
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="评分时间" width="160" align="center">
          <template #default="scope">
            <span v-if="scope.row.createTime">{{ formatTime(scope.row.createTime) }}</span>
            <span v-else style="color: #999;">-</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" align="center" fixed="right">
          <template #default="scope">
            <el-button type="primary" size="small" @click="handleEdit(scope.row)">
              <el-icon><Edit /></el-icon>
              修改
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 修改评分对话框 -->
    <el-dialog v-model="editDialogVisible" title="修改评分" width="500px" destroy-on-close>
      <el-form :model="editForm" label-width="80px">
        <el-form-item label="学校名称">
          <span>{{ editForm.schoolName }}</span>
        </el-form-item>
        <el-form-item label="我的评分">
          <el-rate v-model="editForm.rating" show-text :texts="['很差', '较差', '一般', '满意', '非常满意']" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSaveEdit" :loading="saving">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import axios from 'axios'
import { ElMessage } from 'element-plus'
import { StarFilled, Edit } from '@element-plus/icons-vue'

const router = useRouter()

const loading = ref(false)
const ratingsList = ref([])
const editDialogVisible = ref(false)
const saving = ref(false)

const editForm = ref({
  id: null,
  schoolName: '',
  schoolCode: '',
  planKey: '',
  rating: 0
})

const getUserId = () => {
  const user = JSON.parse(localStorage.getItem('user') || '{}')
  return user.id || null
}

const getUsername = () => {
  const user = JSON.parse(localStorage.getItem('user') || '{}')
  return user.username || null
}

const loadRatings = async () => {
  const username = getUsername()
  if (!username) {
    ElMessage.warning('请先登录')
    router.push('/login')
    return
  }

  loading.value = true
  try {
    const res = await axios.get('http://localhost:8080/api/rating/list', {
      params: { username }
    })

    if (res.data.code === 200) {
      ratingsList.value = res.data.data || []
    } else {
      ratingsList.value = []
      ElMessage.error(res.data.message || '获取评分列表失败')
    }
  } catch (error) {
    console.error('获取评分列表失败:', error)
    ratingsList.value = []
  } finally {
    loading.value = false
  }
}

const handleEdit = (row) => {
  editForm.value = {
    id: row.id,
    schoolName: row.schoolName,
    schoolCode: row.schoolCode || '',
    planKey: row.planKey || '',
    rating: row.rating || 0
  }
  editDialogVisible.value = true
}

const handleSaveEdit = async () => {
  const username = getUsername()
  if (!username) {
    ElMessage.warning('请先登录')
    return
  }

  saving.value = true
  try {
    const res = await axios.post('http://localhost:8080/api/rating/update', {
      username: username,
      schoolName: editForm.value.schoolName,
      planKey: editForm.value.planKey,
      rating: editForm.value.rating
    })

    if (res.data.code === 200) {
      ElMessage.success('修改成功')
      editDialogVisible.value = false
      loadRatings()
    } else {
      ElMessage.error(res.data.message || '修改失败')
    }
  } catch (error) {
    console.error('修改评分失败:', error)
    ElMessage.error('修改失败，请重试')
  } finally {
    saving.value = false
  }
}

const handleViewDetail = (row) => {
  router.push({ name: 'SchoolDetail', params: { name: encodeURIComponent(row.schoolName) } })
}

const formatTime = (time) => {
  if (!time) return '-'
  const date = new Date(time)
  return date.toLocaleString('zh-CN')
}

const getLevelTagType = (level) => {
  const map = { '985': 'danger', '211': 'warning', '双非院校': 'info' }
  return map[level] || 'info'
}

onMounted(() => {
  loadRatings()
})
</script>

<style scoped>
.ratings-container {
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
