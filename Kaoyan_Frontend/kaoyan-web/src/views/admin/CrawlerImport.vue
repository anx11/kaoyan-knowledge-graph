<template>
  <div class="import-container">
    <!-- 页面标题 -->
    <div class="page-header">
      <h2>
        <el-icon><UploadFilled /></el-icon>
        研招网数据导入
      </h2>
      <p class="subtitle">上传爬虫CSV文件，批量导入院校、专业、招生方向数据</p>
    </div>

    <!-- 上传卡片 -->
    <el-card class="upload-card" shadow="never">
      <!-- 数据库统计 -->
      <div class="stats-section" v-loading="statsLoading">
        <el-row :gutter="20">
          <el-col :span="4" v-for="(item, index) in stats" :key="index">
            <div class="stat-item">
              <div class="stat-value">{{ item.value }}</div>
              <div class="stat-label">{{ item.label }}</div>
            </div>
          </el-col>
        </el-row>
      </div>

      <el-divider />

      <!-- 上传区域 -->
      <div class="upload-section">
        <el-upload
          ref="uploadRef"
          class="upload-area"
          drag
          :action="uploadUrl"
          :headers="uploadHeaders"
          :auto-upload="false"
          :on-change="handleFileChange"
          :on-success="handleSuccess"
          :on-error="handleError"
          :on-progress="handleProgress"
          :file-list="fileList"
          accept=".csv"
          :limit="1"
        >
          <el-icon class="upload-icon"><UploadFilled /></el-icon>
          <div class="upload-text">
            <span class="main-text">将CSV文件拖到此处</span>
            <span class="sub-text">或<em>点击上传</em></span>
          </div>
          <template #tip>
            <div class="upload-tip">
              <el-icon><InfoFilled /></el-icon>
              支持 .csv 格式文件，建议文件大小不超过 100MB
            </div>
          </template>
        </el-upload>

        <!-- 文件信息 -->
        <div v-if="currentFile" class="file-info">
          <el-icon><Document /></el-icon>
          <span class="file-name">{{ currentFile.name }}</span>
          <span class="file-size">({{ formatFileSize(currentFile.size) }})</span>
          <el-button 
            type="danger" 
            link 
            @click="removeFile"
            :disabled="uploading"
          >
            移除
          </el-button>
        </div>

        <!-- 导入说明 -->
        <div class="import-guide">
          <el-collapse>
            <el-collapse-item title="导入说明" name="guide">
              <div class="guide-content">
                <h4>支持的数据格式</h4>
                <p>CSV文件应包含以下字段（支持中文字段名）：</p>
                <ul>
                  <li><strong>学校名称</strong> - 必填</li>
                  <li><strong>学校层次</strong> - 可选（如：985、211、双一流）</li>
                  <li><strong>院系</strong> - 可选</li>
                  <li><strong>专业代码</strong> - 必填</li>
                  <li><strong>专业名称</strong> - 必填</li>
                  <li><strong>学位类型</strong> - 可选（学术学位/专业学位）</li>
                  <li><strong>研究方向</strong> - 可选</li>
                  <li><strong>考试方式</strong> - 可选（全国统考/单独考试等）</li>
                  <li><strong>学习方式</strong> - 可选（全日制/非全日制）</li>
                  <li><strong>拟招生人数</strong> - 可选</li>
                  <li><strong>省份</strong> - 可选</li>
                </ul>

                <h4>导入特性</h4>
                <ul>
                  <li>✅ 使用 MERGE 语义，自动跳过重复数据（增量更新）</li>
                  <li>✅ 不会删除用户已有的评分、收藏等数据</li>
                  <li>✅ 每 2000 条数据自动分批写入，防止内存溢出</li>
                  <li>✅ 自动建立学校→院系→招生方向→专业的图谱关系</li>
                </ul>
              </div>
            </el-collapse-item>
          </el-collapse>
        </div>

        <!-- 操作按钮 -->
        <div class="action-buttons">
          <el-button 
            type="primary" 
            size="large" 
            :loading="uploading"
            :disabled="!currentFile || uploading"
            @click="startImport"
          >
            <el-icon v-if="!uploading"><Upload /></el-icon>
            {{ uploading ? '导入中...' : '开始导入' }}
          </el-button>
          <el-button 
            size="large" 
            @click="removeFile"
            :disabled="uploading"
          >
            重置
          </el-button>
        </div>
      </div>
    </el-card>

    <!-- 导入进度 -->
    <el-card v-if="uploading || importResult" class="progress-card" shadow="never">
      <template #header>
        <div class="card-header">
          <span>
            <el-icon><CircleCheck v-if="importResult && !uploading" /><Loading v-else /></el-icon>
            导入结果
          </span>
        </div>
      </template>

      <!-- 进度条 -->
      <div v-if="uploading" class="progress-section">
        <el-progress 
          :percentage="progressPercent" 
          :status="progressPercent === 100 ? 'success' : ''"
          :stroke-width="20"
        />
        <p class="progress-text">{{ statusMessage }}</p>
      </div>

      <!-- 结果统计 -->
      <div v-if="importResult && !uploading" class="result-section">
        <el-result
          :icon="importResult.errorCount > 0 ? 'warning' : 'success'"
          :title="importResult.errorCount > 0 ? '导入完成（部分失败）' : '导入成功'"
          :sub-title="statusMessage"
        >
          <template #extra>
            <el-descriptions :column="2" border>
              <el-descriptions-item label="处理总行数">
                {{ importResult.totalCount }}
              </el-descriptions-item>
              <el-descriptions-item label="成功导入">
                <el-tag type="success">{{ importResult.successCount }}</el-tag>
              </el-descriptions-item>
              <el-descriptions-item label="失败行数">
                <el-tag type="danger">{{ importResult.errorCount }}</el-tag>
              </el-descriptions-item>
              <el-descriptions-item label="处理批次">
                {{ importResult.currentBatch }} / {{ importResult.totalBatches }}
              </el-descriptions-item>
            </el-descriptions>

            <!-- 错误列表 -->
            <div v-if="importResult.errors && importResult.errors.length > 0" class="error-list">
              <h4>错误详情：</h4>
              <el-alert
                v-for="(error, index) in importResult.errors"
                :key="index"
                :title="error"
                type="error"
                :closable="false"
                show-icon
              />
            </div>
          </template>
        </el-result>

        <div class="result-actions">
          <el-button type="primary" @click="refreshStats">刷新统计</el-button>
          <el-button @click="resetImport">重新导入</el-button>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import axios from 'axios'
import {
  UploadFilled,
  InfoFilled,
  Document,
  Upload,
  CircleCheck,
  Loading
} from '@element-plus/icons-vue'

const uploadUrl = 'http://localhost:8080/api/admin/import'
const uploadRef = ref(null)
const fileList = ref([])
const currentFile = ref(null)
const uploading = ref(false)
const progressPercent = ref(0)
const statusMessage = ref('')
const importResult = ref(null)
const stats = ref([])
const statsLoading = ref(false)

// 获取请求头
const uploadHeaders = computed(() => {
  const user = JSON.parse(localStorage.getItem('user') || '{}')
  return {
    'x-username': user.username || ''
  }
})

// 加载数据库统计
const loadStats = async () => {
  statsLoading.value = true
  try {
    const user = JSON.parse(localStorage.getItem('user') || '{}')
    const res = await axios.get('http://localhost:8080/api/admin/stats', {
      headers: { 'x-username': user.username }
    })
    if (res.data.success) {
      const data = res.data.data
      stats.value = [
        { label: '院校', value: data.universities || 0 },
        { label: '院系', value: data.departments || 0 },
        { label: '专业', value: data.majors || 0 },
        { label: '招生方向', value: data.plans || 0 },
        { label: '省份', value: data.provinces || 0 }
      ]
    }
  } catch (error) {
    console.error('加载统计失败:', error)
  } finally {
    statsLoading.value = false
  }
}

// 文件大小格式化
const formatFileSize = (size) => {
  if (size < 1024) return size + ' B'
  if (size < 1024 * 1024) return (size / 1024).toFixed(2) + ' KB'
  return (size / (1024 * 1024)).toFixed(2) + ' MB'
}

// 文件变化处理
const handleFileChange = (file, files) => {
  fileList.value = files.slice(-1)
  currentFile.value = file.raw
  importResult.value = null
  progressPercent.value = 0
  statusMessage.value = ''
}

// 移除文件
const removeFile = () => {
  fileList.value = []
  currentFile.value = null
  importResult.value = null
  progressPercent.value = 0
  statusMessage.value = ''
}

// 开始导入
const startImport = async () => {
  if (!currentFile.value) {
    ElMessage.warning('请先选择CSV文件')
    return
  }

  uploading.value = true
  progressPercent.value = 0
  statusMessage.value = '正在上传文件...'
  importResult.value = null

  // 创建 FormData
  const formData = new FormData()
  formData.append('file', currentFile.value)

  try {
    const user = JSON.parse(localStorage.getItem('user') || '{}')
    
    // 使用 XMLHttpRequest 以获取上传进度
    await new Promise((resolve, reject) => {
      const xhr = new XMLHttpRequest()
      
      xhr.upload.onprogress = (e) => {
        if (e.lengthComputable) {
          progressPercent.value = Math.round((e.loaded / e.total) * 50)
          statusMessage.value = '正在上传文件...'
        }
      }
      
      xhr.onload = () => {
        if (xhr.status === 200) {
          const response = JSON.parse(xhr.responseText)
          if (response.success) {
            importResult.value = response.data
            statusMessage.value = response.data.statusMessage || '导入完成'
            progressPercent.value = 100
            ElMessage.success('导入成功！')
            // 刷新统计
            loadStats()
          } else {
            ElMessage.error(response.message || '导入失败')
            importResult.value = response.data
            statusMessage.value = response.data?.statusMessage || '导入失败'
          }
          resolve()
        } else {
          reject(new Error('请求失败'))
        }
      }
      
      xhr.onerror = () => {
        reject(new Error('网络错误'))
      }
      
      xhr.open('POST', uploadUrl)
      xhr.setRequestHeader('x-username', user.username || '')
      xhr.send(formData)
    })
  } catch (error) {
    ElMessage.error('导入失败: ' + error.message)
    statusMessage.value = '导入失败'
  } finally {
    uploading.value = false
  }
}

// 上传成功回调
const handleSuccess = (response) => {
  if (response.success) {
    importResult.value = response.data
    statusMessage.value = response.data.statusMessage
    progressPercent.value = 100
    ElMessage.success('导入成功！')
    loadStats()
  } else {
    ElMessage.error(response.message || '导入失败')
  }
  uploading.value = false
}

// 上传失败回调
const handleError = (error) => {
  ElMessage.error('上传失败: ' + error.message)
  statusMessage.value = '上传失败'
  uploading.value = false
}

// 上传进度回调
const handleProgress = (event, file) => {
  if (event.percent) {
    progressPercent.value = Math.round(event.percent * 0.5) // 上传占50%进度
    statusMessage.value = '正在上传文件...'
  }
}

// 刷新统计
const refreshStats = () => {
  loadStats()
}

// 重置导入
const resetImport = () => {
  removeFile()
  fileList.value = []
}

// 页面加载时获取统计
onMounted(() => {
  loadStats()
})
</script>

<style scoped>
.import-container {
  max-width: 900px;
  margin: 0 auto;
}

.page-header {
  margin-bottom: 24px;
}

.page-header h2 {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 20px;
  font-weight: 600;
  color: #303133;
  margin: 0 0 8px 0;
}

.subtitle {
  color: #909399;
  font-size: 14px;
  margin: 0;
}

.upload-card,
.progress-card {
  border-radius: 8px;
  margin-bottom: 20px;
}

/* 统计区域 */
.stats-section {
  padding: 16px 0;
}

.stat-item {
  text-align: center;
  padding: 12px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 8px;
  color: #fff;
}

.stat-item:nth-child(2) {
  background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
}

.stat-item:nth-child(3) {
  background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%);
}

.stat-item:nth-child(4) {
  background: linear-gradient(135deg, #43e97b 0%, #38f9d7 100%);
}

.stat-item:nth-child(5) {
  background: linear-gradient(135deg, #fa709a 0%, #fee140 100%);
}

.stat-value {
  font-size: 28px;
  font-weight: bold;
}

.stat-label {
  font-size: 12px;
  opacity: 0.9;
  margin-top: 4px;
}

/* 上传区域 */
.upload-area {
  width: 100%;
}

.upload-area :deep(.el-upload-dragger) {
  padding: 40px 20px;
  border-radius: 8px;
}

.upload-icon {
  font-size: 67px;
  color: #409EFF;
  margin-bottom: 16px;
}

.upload-text {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.main-text {
  font-size: 16px;
  color: #303133;
}

.sub-text {
  font-size: 14px;
  color: #909399;
}

.sub-text em {
  color: #409EFF;
  font-style: normal;
}

.upload-tip {
  margin-top: 16px;
  display: flex;
  align-items: center;
  gap: 6px;
  color: #909399;
  font-size: 12px;
}

/* 文件信息 */
.file-info {
  margin-top: 16px;
  padding: 12px 16px;
  background: #f5f7fa;
  border-radius: 6px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.file-name {
  font-weight: 500;
  color: #303133;
}

.file-size {
  color: #909399;
  font-size: 12px;
}

/* 导入说明 */
.import-guide {
  margin-top: 20px;
}

.guide-content h4 {
  margin: 16px 0 8px 0;
  color: #303133;
}

.guide-content ul {
  margin: 0;
  padding-left: 20px;
  color: #606266;
}

.guide-content li {
  margin: 4px 0;
}

/* 操作按钮 */
.action-buttons {
  margin-top: 24px;
  display: flex;
  gap: 12px;
}

/* 进度条 */
.progress-section {
  padding: 20px 0;
}

.progress-text {
  text-align: center;
  color: #909399;
  margin-top: 12px;
}

/* 结果统计 */
.result-section {
  padding: 20px 0;
}

.error-list {
  margin-top: 20px;
  text-align: left;
}

.error-list h4 {
  margin-bottom: 12px;
  color: #F56C6C;
}

.error-list .el-alert {
  margin-bottom: 8px;
}

.result-actions {
  margin-top: 24px;
  text-align: center;
}

/* 卡片头部 */
.card-header {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
}

.card-header .el-icon {
  font-size: 18px;
}
</style>
