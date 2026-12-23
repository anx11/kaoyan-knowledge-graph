<template>
  <el-drawer v-model="visible" title="对比历史" size="400px" direction="rtl">
    <div class="history-drawer">
      <div class="history-actions">
        <el-button type="danger" size="small" @click="handleClearAll" :disabled="historyList.length === 0">
          <el-icon><Delete /></el-icon>
          清空全部
        </el-button>
      </div>

      <el-empty v-if="historyList.length === 0" description="暂无历史记录" />

      <div v-else class="history-list">
        <div v-for="item in historyList" :key="item.id" class="history-item">
          <div class="history-info">
            <div class="history-schools">{{ formatSchoolNames(item.schools) }}</div>
            <div class="history-meta">
              <el-tag v-if="item.majorName" size="small" type="info">{{ item.majorName }}</el-tag>
              <el-tag v-else size="small" type="info">不限专业</el-tag>
              <span class="history-time">{{ item.createdAt }}</span>
            </div>
          </div>
          <div class="history-buttons">
            <el-button type="primary" size="small" @click="handleRestore(item)">
              <el-icon><Refresh /></el-icon>
              还原
            </el-button>
            <el-button type="danger" size="small" plain @click="handleDelete(item.id)">
              <el-icon><Delete /></el-icon>
            </el-button>
          </div>
        </div>
      </div>
    </div>
  </el-drawer>
</template>

<script setup>
import { nextTick, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { Delete, Refresh } from '@element-plus/icons-vue'
import { useCompareStore } from '@/stores/compareStore'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['update:modelValue', 'restore'])

const router = useRouter()
const route = useRoute()
const compareStore = useCompareStore()

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const historyList = computed(() => compareStore.getHistory())

const formatSchoolNames = (schools) => {
  return schools
    .map(s => typeof s === 'string' ? s : (s.schoolName || s.name || ''))
    .filter(Boolean)
    .join(' vs ')
}

const handleRestore = (item) => {
  compareStore.clearSchools()

  const schoolsCopy = JSON.parse(JSON.stringify(item.schools))
  schoolsCopy.forEach(school => {
    const name = typeof school === 'string' ? school : (school.schoolName || school.name || '')
    if (name) compareStore.addSchool(name)
  })

  if (item.majorName) {
    compareStore.setMajor(item.majorName)
  }

  visible.value = false

  if (route.path === '/compare') {
    nextTick(() => {
      emit('restore')
    })
  } else {
    router.push('/compare')
  }
}

const handleDelete = (id) => {
  compareStore.deleteHistory(id)
}

const handleClearAll = () => {
  compareStore.clearAllHistory()
}
</script>

<style scoped>
.history-drawer {
  padding: 0 16px;
}

.history-actions {
  display: flex;
  justify-content: flex-end;
  margin-bottom: 16px;
}

.history-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.history-item {
  padding: 16px;
  background: #f5f7fa;
  border-radius: 8px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.history-info {
  flex: 1;
  min-width: 0;
}

.history-schools {
  font-weight: 600;
  color: #303133;
  margin-bottom: 8px;
  word-break: break-word;
}

.history-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.history-time {
  font-size: 12px;
  color: #909399;
}

.history-buttons {
  display: flex;
  gap: 8px;
  flex-shrink: 0;
}
</style>
