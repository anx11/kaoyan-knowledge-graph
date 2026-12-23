<template>
  <div class="admin-user">
    <div class="page-header">
      <h2>用户管理</h2>
    </div>

    <div class="toolbar">
      <el-button @click="loadData">
        <el-icon><Refresh /></el-icon>
        刷新
      </el-button>
    </div>

    <el-table
      :data="tableData"
      v-loading="loading"
      stripe
      border
      style="width: 100%"
    >
      <el-table-column prop="username" label="用户名" width="150" />
      <el-table-column prop="nickname" label="昵称" width="150">
        <template #default="{ row }">
          {{ row.nickname || '-' }}
        </template>
      </el-table-column>
      <el-table-column prop="role" label="权限分配" width="120" align="center">
        <template #default="{ row }">
          <el-switch
            v-model="row.role"
            active-value="admin"
            inactive-value="user"
            :disabled="row.username === currentUsername"
            @change="(val) => handleRoleChange(val, row)"
          />
        </template>
      </el-table-column>
      <el-table-column prop="score" label="考研预估分" width="120" align="center">
        <template #default="{ row }">
          {{ row.score ?? '-' }}
        </template>
      </el-table-column>
      <el-table-column prop="province" label="意向省份" width="120">
        <template #default="{ row }">
          {{ row.province || '-' }}
        </template>
      </el-table-column>
      <el-table-column label="操作" width="220" fixed="right">
        <template #default="{ row }">
          <el-button
            type="warning"
            link
            size="small"
            @click="handleResetPassword(row)"
            :disabled="row.username === currentUsername"
          >
            <el-icon><Key /></el-icon>
            重置密码
          </el-button>
          <el-button
            type="danger"
            link
            size="small"
            @click="handleDelete(row)"
            :disabled="row.username === currentUsername"
          >
            <el-icon><Delete /></el-icon>
            删除
          </el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '@/api/http'
import { Refresh, Delete, Key } from '@element-plus/icons-vue'

const BASE_URL = '' // 统一使用 @/api/http 的 baseURL

const tableData = ref([])
const loading = ref(false)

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

const currentUsername = getUsername()

function getHeaders() {
  return { 'x-username': currentUsername }
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await http.get(`${BASE_URL}/admin/users`, {
      headers: getHeaders()
    })
    if (res.data.code === 200) {
      tableData.value = res.data.data || []
    } else {
      ElMessage.error(res.data.message || '加载失败')
    }
  } catch (err) {
    console.error('加载用户列表失败:', err)
    ElMessage.error('加载失败，请检查网络')
  } finally {
    loading.value = false
  }
}

const handleDelete = (row) => {
  ElMessageBox.confirm(
    `确定删除用户「${row.username}」吗？该操作不可恢复。`,
    '删除确认',
    {
      confirmButtonText: '确定删除',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(async () => {
    try {
      const res = await http.delete(`${BASE_URL}/admin/users/${row.username}`, {
        headers: getHeaders()
      })
      if (res.data.code === 200) {
        ElMessage.success('删除成功')
        loadData()
      } else {
        ElMessage.error(res.data.message || '删除失败')
      }
    } catch (err) {
      console.error('删除失败:', err)
      ElMessage.error('删除失败，请检查网络')
    }
  }).catch(() => {})
}

// 重置密码
const handleResetPassword = (row) => {
  ElMessageBox.confirm(
    `确定要将用户「${row.username}」的密码重置为 123456 吗？`,
    '重置密码确认',
    {
      confirmButtonText: '确定重置',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(async () => {
    try {
      const res = await http.put(
        `${BASE_URL}/admin/users/${row.username}/reset-password`,
        {},
        { headers: getHeaders() }
      )
      if (res.data.code === 200) {
        ElMessage.success('密码重置成功')
      } else {
        ElMessage.error(res.data.message || '重置失败')
      }
    } catch (err) {
      console.error('重置密码失败:', err)
      ElMessage.error('重置失败，请检查网络')
    }
  }).catch(() => {})
}

// 角色切换
const handleRoleChange = async (newRole, row) => {
  try {
    const res = await http.put(
      `${BASE_URL}/admin/users/${row.username}/role`,
      { role: newRole },
      { headers: getHeaders() }
    )
    if (res.data.code === 200) {
      ElMessage.success('权限更新成功')
    } else {
      ElMessage.error(res.data.message || '更新失败')
    }
  } catch (err) {
    console.error('权限更新失败:', err)
    ElMessage.error('更新失败，请检查网络')
  }
  loadData()
}

onMounted(() => {
  loadData()
})
</script>

<style scoped>
.admin-user {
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
}
</style>
