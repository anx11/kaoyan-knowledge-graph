<template>
  <div class="admin-major">
    <!-- 页面标题 -->
    <div class="page-header">
      <h2>专业管理</h2>
    </div>

    <!-- 操作栏：选择专业 -->
    <div class="toolbar">
      <el-select
        v-model="selectedMajorCode"
        placeholder="请选择专业"
        filterable
        style="width: 320px"
        @change="onMajorChange"
      >
        <el-option
          v-for="major in majorList"
          :key="major.code"
          :label="`${major.code} - ${major.name}`"
          :value="major.code"
        />
      </el-select>
      <el-button type="primary" @click="loadMajors">
        <el-icon><Refresh /></el-icon>
        刷新专业列表
      </el-button>
    </div>

    <!-- 已选专业信息 -->
    <div v-if="selectedMajor" class="selected-major-info">
      <el-descriptions :column="3" border>
        <el-descriptions-item label="专业代码">{{ selectedMajor.code }}</el-descriptions-item>
        <el-descriptions-item label="专业名称">{{ selectedMajor.name }}</el-descriptions-item>
        <el-descriptions-item label="学位类型">
          <el-tag v-if="selectedMajor.degreeType" size="small">{{ selectedMajor.degreeType }}</el-tag>
          <span v-else>-</span>
        </el-descriptions-item>
      </el-descriptions>
    </div>

    <!-- 开设学校列表 -->
    <div v-if="selectedMajor" class="school-list">
      <div class="section-title">
        <span>开设该专业的学校</span>
        <el-button type="primary" size="small" @click="loadUniversities">
          <el-icon><Refresh /></el-icon>
          刷新
        </el-button>
      </div>

      <el-table
        :data="schoolList"
        v-loading="loadingSchool"
        stripe
        border
        style="width: 100%"
      >
        <el-table-column prop="universityName" label="学校名称" min-width="180" />
        <el-table-column prop="departmentName" label="学院名称" min-width="150" />
        <el-table-column prop="direction" label="招生方向" min-width="200" />
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button type="danger" link size="small" @click="handleDeleteRelation(row)">
              <el-icon><Delete /></el-icon>
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-empty v-if="!loadingSchool && schoolList.length === 0" description="暂无学校开设此专业" />
    </div>

    <el-empty v-else description="请从上方选择专业" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '@/api/http'
import { Refresh, Delete } from '@element-plus/icons-vue'

const BASE_URL = '' // 统一使用 @/api/http 的 baseURL

// 专业列表
const majorList = ref([])
const selectedMajorCode = ref('')
const selectedMajor = ref(null)

// 学校列表
const schoolList = ref([])
const loadingSchool = ref(false)

// 获取当前登录用户名
function getUsername() {
  const userStr = localStorage.getItem('user')
  try {
    const user = userStr ? JSON.parse(userStr) : null
    return user?.username || ''
  } catch {
    return ''
  }
}

// 通用请求头
function getHeaders() {
  return { 'x-username': getUsername() }
}

// 加载专业列表
const loadMajors = async () => {
  try {
    const res = await http.get(`${BASE_URL}/admin/majors`, {
      headers: getHeaders()
    })
    if (res.data.code === 200) {
      majorList.value = res.data.data || []
    } else {
      ElMessage.error(res.data.message || '加载专业列表失败')
    }
  } catch (err) {
    console.error('加载专业列表失败:', err)
    ElMessage.error('加载失败，请检查网络')
  }
}

// 专业选择变化
const onMajorChange = () => {
  if (selectedMajorCode.value) {
    selectedMajor.value = majorList.value.find(m => m.code === selectedMajorCode.value)
    loadUniversities()
  } else {
    selectedMajor.value = null
    schoolList.value = []
  }
}

// 加载开设该专业的学校列表
const loadUniversities = async () => {
  if (!selectedMajorCode.value) return
  loadingSchool.value = true
  try {
    const res = await http.get(`${BASE_URL}/admin/majors/${selectedMajorCode.value}/universities`, {
      headers: getHeaders()
    })
    if (res.data.code === 200) {
      schoolList.value = res.data.data || []
    } else {
      ElMessage.error(res.data.message || '加载学校列表失败')
    }
  } catch (err) {
    console.error('加载学校列表失败:', err)
    ElMessage.error('加载失败，请检查网络')
  } finally {
    loadingSchool.value = false
  }
}

// 删除学校-专业关系
const handleDeleteRelation = (row) => {
  ElMessageBox.confirm(
    `确定从「${row.universityName}」删除专业「${selectedMajor.value?.name}」吗？该操作将同时删除该招生方向，且不可恢复。`,
    '删除确认',
    {
      confirmButtonText: '确定删除',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(async () => {
    try {
      const res = await http.delete(`${BASE_URL}/admin/major-relation`, {
        headers: getHeaders(),
        data: {
          universityName: row.universityName,
          departmentName: row.departmentName,
          direction: row.direction,
          majorCode: selectedMajorCode.value
        }
      })
      if (res.data.code === 200) {
        ElMessage.success('删除成功')
        loadUniversities()
      } else {
        ElMessage.error(res.data.message || '删除失败')
      }
    } catch (err) {
      console.error('删除失败:', err)
      ElMessage.error('删除失败，请检查网络')
    }
  }).catch(() => {})
}

onMounted(() => {
  loadMajors()
})
</script>

<style scoped>
.admin-major {
  height: 100%;
}

.page-header {
  margin-bottom: 16px;
}

.page-header h2 {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}

.toolbar {
  margin-bottom: 16px;
  display: flex;
  gap: 10px;
  align-items: center;
}

.selected-major-info {
  margin-bottom: 20px;
}

.school-list {
  margin-top: 20px;
}

.section-title {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}
</style>
