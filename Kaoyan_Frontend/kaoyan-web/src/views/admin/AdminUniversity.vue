<template>
  <div class="admin-university">
    <!-- 页面标题 -->
    <div class="page-header">
      <h2>院校管理</h2>
    </div>

    <!-- 操作栏 -->
    <div class="toolbar">
      <el-input
        v-model="searchKeyword"
        placeholder="搜索院校名称"
        style="width: 240px"
        clearable
        @keyup.enter="handleSearch"
        @clear="loadData"
      >
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
        <template #append>
          <el-button @click="handleSearch">搜索</el-button>
        </template>
      </el-input>
      <el-button type="primary" @click="openAddDialog">
        <el-icon><Plus /></el-icon>
        新增院校
      </el-button>
      <el-button @click="loadData">
        <el-icon><Refresh /></el-icon>
        刷新
      </el-button>
    </div>

    <!-- 院校表格 -->
    <el-table
      :data="tableData"
      v-loading="loading"
      stripe
      border
      style="width: 100%"
    >
      <el-table-column prop="name" label="院校名称" min-width="200" />
      <el-table-column prop="level" label="层次" width="100">
        <template #default="{ row }">
          <el-tag v-if="row.level" type="info" size="small">{{ row.level }}</el-tag>
          <span v-else class="text-muted">-</span>
        </template>
      </el-table-column>
      <el-table-column prop="rank" label="排名" width="80" align="center" />
      <el-table-column prop="type" label="类型" width="100">
        <template #default="{ row }">
          <el-tag v-if="row.type" size="small">{{ row.type }}</el-tag>
          <span v-else class="text-muted">-</span>
        </template>
      </el-table-column>
      <el-table-column prop="description" label="简介" min-width="200" show-overflow-tooltip />
      <el-table-column label="操作" width="160" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link size="small" @click="openEditDialog(row)">
            <el-icon><Edit /></el-icon>
            编辑
          </el-button>
          <el-button type="danger" link size="small" @click="handleDelete(row)">
            <el-icon><Delete /></el-icon>
            删除
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 新增/编辑弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogMode === 'add' ? '新增院校' : '编辑院校'"
      width="500px"
      @close="resetForm"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="院校名称" prop="name">
          <el-input v-model="form.name" placeholder="如：北京大学" />
        </el-form-item>
        <el-form-item label="层次" prop="level">
          <el-select v-model="form.level" placeholder="请选择层次" clearable style="width: 100%">
            <el-option label="985" value="985" />
            <el-option label="211" value="211" />
            <el-option label="双一流" value="双一流" />
            <el-option label="普通本科" value="普通本科" />
          </el-select>
        </el-form-item>
        <el-form-item label="排名" prop="rank">
          <el-input-number v-model="form.rank" :min="1" :max="9999" style="width: 100%" />
        </el-form-item>
        <el-form-item label="类型" prop="type">
          <el-select v-model="form.type" placeholder="请选择类型" clearable style="width: 100%">
            <el-option label="综合类" value="综合类" />
            <el-option label="理工类" value="理工类" />
            <el-option label="师范类" value="师范类" />
            <el-option label="医药类" value="医药类" />
            <el-option label="农林类" value="农林类" />
            <el-option label="语言类" value="语言类" />
            <el-option label="财经类" value="财经类" />
            <el-option label="政法类" value="政法类" />
            <el-option label="体育类" value="体育类" />
            <el-option label="艺术类" value="艺术类" />
            <el-option label="民族类" value="民族类" />
          </el-select>
        </el-form-item>
        <el-form-item label="简介" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="3"
            placeholder="请输入院校简介"
            maxlength="500"
            show-word-limit
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '@/api/http'
import {
  Plus, Refresh, Edit, Delete, Search
} from '@element-plus/icons-vue'

const BASE_URL = '' // 统一使用 @/api/http 的 baseURL

// 表格数据
const tableData = ref([])
const loading = ref(false)
const searchKeyword = ref('')

// 弹窗控制
const dialogVisible = ref(false)
const dialogMode = ref('add') // 'add' | 'edit'
const submitting = ref(false)
const formRef = ref(null)
const originalName = ref('') // 记录编辑前的原始名称，用于改名场景

// 表单数据
const form = reactive({
  name: '',
  level: '',
  rank: null,
  type: '',
  description: ''
})

// 表单验证规则
const rules = {
  name: [{ required: true, message: '请输入院校名称', trigger: 'blur' }]
}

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

// 搜索院校
const handleSearch = async () => {
  if (!searchKeyword.value.trim()) {
    loadData()
    return
  }
  loading.value = true
  try {
    const res = await http.get(`${BASE_URL}/admin/universities/search`, {
      headers: getHeaders(),
      params: { keyword: searchKeyword.value.trim() }
    })
    if (res.data.code === 200) {
      tableData.value = res.data.data || []
    } else {
      ElMessage.error(res.data.message || '搜索失败')
    }
  } catch (err) {
    console.error('搜索失败:', err)
    ElMessage.error('搜索失败，请检查网络')
  } finally {
    loading.value = false
  }
}

// 加载院校列表
const loadData = async () => {
  loading.value = true
  try {
    const res = await http.get(`${BASE_URL}/admin/universities`, {
      headers: getHeaders()
    })
    if (res.data.code === 200) {
      tableData.value = res.data.data || []
    } else {
      ElMessage.error(res.data.message || '加载失败')
    }
  } catch (err) {
    console.error('加载院校列表失败:', err)
    ElMessage.error('加载失败，请检查网络')
  } finally {
    loading.value = false
  }
}

// 打开新增弹窗
const openAddDialog = () => {
  dialogMode.value = 'add'
  dialogVisible.value = true
}

// 打开编辑弹窗
const openEditDialog = (row) => {
  dialogMode.value = 'edit'
  originalName.value = row.name // 保存原始名称，用于改名后的精准定位
  Object.assign(form, {
    name: row.name,
    level: row.level || '',
    rank: row.rank,
    type: row.type || '',
    description: row.description || ''
  })
  dialogVisible.value = true
}

// 重置表单
const resetForm = () => {
  originalName.value = '' // 清空原始名称
  Object.assign(form, {
    name: '',
    level: '',
    rank: null,
    type: '',
    description: ''
  })
  formRef.value?.clearValidate()
}

// 提交表单
const handleSubmit = async () => {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    if (dialogMode.value === 'add') {
      const res = await http.post(`${BASE_URL}/admin/universities`, form, {
        headers: getHeaders()
      })
      if (res.data.code === 200) {
        ElMessage.success('新增成功')
        dialogVisible.value = false
        loadData()
      } else {
        ElMessage.error(res.data.message || '新增失败')
      }
    } else {
      const updates = {
        name: form.name,
        level: form.level,
        rank: form.rank,
        type: form.type,
        description: form.description
      }
      const res = await http.put(
        `${BASE_URL}/admin/universities/${encodeURIComponent(originalName.value)}`,
        updates,
        { headers: getHeaders() }
      )
      if (res.data.code === 200) {
        ElMessage.success('更新成功')
        dialogVisible.value = false
        loadData()
      } else {
        ElMessage.error(res.data.message || '更新失败')
      }
    }
  } catch (err) {
    console.error('提交失败:', err)
    ElMessage.error('操作失败，请检查网络')
  } finally {
    submitting.value = false
  }
}

// 删除院校
const handleDelete = (row) => {
  ElMessageBox.confirm(
    `确定删除院校「${row.name}」吗？该操作将同时删除所有关联数据（学院、专业、招生方向等），且不可恢复。`,
    '删除确认',
    {
      confirmButtonText: '确定删除',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(async () => {
    try {
      const res = await http.delete(`${BASE_URL}/admin/universities/${encodeURIComponent(row.name)}`, {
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

onMounted(() => {
  loadData()
})
</script>

<style scoped>
.admin-university {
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

.text-muted {
  color: #c0c4cc;
  font-size: 13px;
}
</style>
