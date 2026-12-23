<template>
  <div class="search-container">
    <!-- 查询条件卡片 -->
    <el-card class="query-card" shadow="hover">
      <template #header>
        <div class="card-header">
          <span class="title">
            <el-icon><Document /></el-icon>
            专业/分数/报录比查询
          </span>
          <el-tag type="info" size="small">数据字典查询</el-tag>
        </div>
      </template>

      <el-form :inline="true" class="query-form">
        <el-form-item label="专业名称">
          <el-input
            v-model="queryForm.majorName"
            placeholder="输入专业名称关键字"
            clearable
            style="width: 200px;"
            @keyup.enter="handleQuery"
          />
        </el-form-item>

        <el-form-item label="院校名称">
          <el-input
            v-model="queryForm.schoolName"
            placeholder="输入院校名称关键字"
            clearable
            style="width: 200px;"
            @keyup.enter="handleQuery"
          />
        </el-form-item>

        <el-form-item label="省份">
          <el-select v-model="queryForm.province" placeholder="选择省份" clearable style="width: 140px;">
            <el-option v-for="item in provinceOptions" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>

        <el-form-item label="分数区间">
          <el-input-number v-model="queryForm.minScore" :min="0" :max="500" placeholder="最低分" style="width: 100px;" />
          <span style="margin: 0 8px; color: #909399;">-</span>
          <el-input-number v-model="queryForm.maxScore" :min="0" :max="500" placeholder="最高分" style="width: 100px;" />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="handleQuery" :loading="loading">
            <el-icon><Search /></el-icon>
            查询
          </el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 查询结果 -->
    <el-card class="result-card" shadow="never" v-show="hasQueried">
      <template #header>
        <div class="result-header">
          <span>查询结果</span>
          <span class="result-count" v-if="tableData.length > 0">
            共 <strong>{{ tableData.length }}</strong> 条记录
          </span>
        </div>
      </template>

      <el-table
        :data="tableData"
        v-loading="loading"
        border
        stripe
        style="width: 100%"
        height="calc(100vh - 300px)"
        empty-text="暂无数据，请输入查询条件"
      >
        <el-table-column type="index" label="序号" width="60" align="center" />
        <el-table-column prop="schoolName" label="学校名称" min-width="150" />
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
        <el-table-column prop="level" label="院校层次" width="100" align="center">
          <template #default="scope">
            <el-tag v-if="scope.row.level" :type="getLevelTagType(scope.row.level)" size="small">
              {{ scope.row.level }}
            </el-tag>
            <span v-else style="color: #999;">暂无</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160" align="center" fixed="right">
          <template #default="scope">
            <el-button type="primary" link @click="handleViewDetail(scope.row)">
              查看详情
            </el-button>
            <el-button
              :type="isInCompare(scope.row.schoolName) ? 'success' : 'default'"
              link
              @click="handleToggleCompare(scope.row)"
            >
              <el-icon><ScaleToOriginal /></el-icon>
              {{ isInCompare(scope.row.schoolName) ? '已选' : '对比' }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 初始状态 -->
    <el-empty v-if="!hasQueried" description="请输入查询条件开始检索">
      <template #image>
        <el-icon :size="60" color="#C0C4CC"><Search /></el-icon>
      </template>
    </el-empty>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import axios from 'axios'
import { ElMessage } from 'element-plus'
import { Document, Search, ScaleToOriginal } from '@element-plus/icons-vue'
import { useCompareStore } from '@/stores/compareStore'

const router = useRouter()
const compareStore = useCompareStore()

// 查询表单
const queryForm = ref({
  majorName: '',
  schoolName: '',
  province: '',
  minScore: null,
  maxScore: null
})

// 状态
const loading = ref(false)
const hasQueried = ref(false)
const tableData = ref([])

// 省份选项
const provinceOptions = ['北京', '上海', '江苏', '浙江', '广东', '山东', '湖北', '四川', '湖南', '陕西', '安徽', '福建', '甘肃', '广西', '贵州', '海南', '河北', '河南', '黑龙江', '吉林', '江西', '辽宁', '内蒙古', '宁夏', '青海', '山西', '天津', '新疆', '云南', '重庆']

// 查询
const handleQuery = async () => {
  // 如果没有输入任何条件，提示用户
  const hasCondition = queryForm.value.majorName ||
    queryForm.value.schoolName ||
    queryForm.value.province ||
    queryForm.value.minScore !== null ||
    queryForm.value.maxScore !== null

  if (!hasCondition) {
    ElMessage.warning('请至少输入一个查询条件')
    return
  }

  loading.value = true
  hasQueried.value = true

  try {
    // 构建查询参数
    const params = {}
    if (queryForm.value.majorName) params.majorName = queryForm.value.majorName
    if (queryForm.value.schoolName) params.schoolName = queryForm.value.schoolName
    if (queryForm.value.province) params.province = queryForm.value.province
    if (queryForm.value.minScore !== null) params.minScore = queryForm.value.minScore
    if (queryForm.value.maxScore !== null) params.maxScore = queryForm.value.maxScore

    const res = await axios.get('http://localhost:8080/api/recommend', { params })

    if (res.data.success) {
      tableData.value = res.data.data || []
      if (tableData.value.length === 0) {
        ElMessage.info('未找到符合条件的记录')
      } else {
        ElMessage.success(`查询成功，共找到 ${tableData.value.length} 条记录`)
      }
    } else {
      ElMessage.error(res.data.message || '查询失败')
    }
  } catch (error) {
    console.error('查询失败:', error)
    ElMessage.error('查询失败，请检查网络或后端服务')
  } finally {
    loading.value = false
  }
}

// 重置
const handleReset = () => {
  queryForm.value = {
    majorName: '',
    schoolName: '',
    province: '',
    minScore: null,
    maxScore: null
  }
  hasQueried.value = false
  tableData.value = []
}

// 查看详情
const handleViewDetail = (row) => {
  router.push({ name: 'SchoolDetail', params: { name: encodeURIComponent(row.schoolName) } })
}

// 标签类型
const getLevelTagType = (level) => {
  const map = { '985': 'danger', '211': 'warning', '双非院校': 'info' }
  return map[level] || 'info'
}

// 检查是否在对比列表中
const isInCompare = (schoolName) => {
  return compareStore.isSelected(schoolName)
}

// 切换对比状态
const handleToggleCompare = (row) => {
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

onMounted(() => {
  // 页面加载时显示空状态
})
</script>

<style scoped>
.search-container {
  max-width: 100%;
}

.query-card {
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

.query-form {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  align-items: center;
}

.query-form .el-form-item {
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

.result-count {
  color: #606266;
  font-size: 14px;
}
</style>
