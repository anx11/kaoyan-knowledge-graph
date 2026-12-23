<template>
  <!-- 对比托盘：右下角浮动面板 -->
  <transition name="slide-up">
    <div v-if="compareStore.getCount() > 0" class="compare-tray">
      <div class="tray-header">
        <span class="tray-title">
          <el-icon><ScaleToOriginal /></el-icon>
          院校对比
        </span>
        <span class="tray-count">{{ compareStore.getCount() }} / {{ compareStore.MAX_SCHOOLS }}</span>
        <!-- 历史记录入口 -->
        <el-button
          type="info"
          link
          size="small"
          @click="showHistory = true"
          class="history-btn"
          :disabled="compareStore.compareHistory.length === 0"
        >
          <el-icon><Clock /></el-icon>
          历史
        </el-button>
        <el-button type="primary" size="small" @click="goToCompare" :disabled="compareStore.getCount() < 2">
          开始对比
        </el-button>
        <el-button type="danger" size="small" link @click="compareStore.clearSchools()">
          <el-icon><Delete /></el-icon>
        </el-button>
      </div>
      <div class="tray-content">
        <transition-group name="list" tag="div" class="school-list">
          <div v-for="school in compareStore.schools" :key="school" class="school-item">
            <span class="school-name">{{ school }}</span>
            <el-button
              type="danger"
              size="small"
              link
              @click="compareStore.removeSchool(school)"
              class="remove-btn"
            >
              <el-icon><Close /></el-icon>
            </el-button>
          </div>
        </transition-group>
      </div>
    </div>
  </transition>

  <!-- 历史记录抽屉 -->
  <CompareHistoryDrawer v-model="showHistory" />
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useCompareStore } from '@/stores/compareStore'
import { ScaleToOriginal, Delete, Close, Clock } from '@element-plus/icons-vue'
import CompareHistoryDrawer from '@/components/CompareHistoryDrawer.vue'

const router = useRouter()
const compareStore = useCompareStore()

// 抽屉开关状态
const showHistory = ref(false)

// 跳转到对比页
const goToCompare = () => {
  compareStore.saveToHistory()
  showHistory.value = false
  router.push('/compare')
}
</script>

<style scoped>
.compare-tray {
  position: fixed;
  bottom: 80px;
  right: 30px;
  width: 320px;
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.15);
  z-index: 2000;
  overflow: hidden;
}

.tray-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 16px;
  background: linear-gradient(135deg, #409EFF, #66b1ff);
  color: #fff;
}

.tray-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-weight: 600;
  font-size: 14px;
}

.tray-count {
  font-size: 12px;
  opacity: 0.9;
}

.history-btn {
  color: #fff !important;
  opacity: 0.9;
  font-size: 12px;
}

.history-btn:hover {
  opacity: 1;
  background: rgba(255, 255, 255, 0.1) !important;
}

.tray-content {
  padding: 12px;
  max-height: 200px;
  overflow-y: auto;
}

.school-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.school-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 12px;
  background: #f5f7fa;
  border-radius: 6px;
  transition: all 0.3s;
}

.school-item:hover {
  background: #ecf5ff;
}

.school-name {
  font-size: 13px;
  color: #303133;
  font-weight: 500;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.remove-btn {
  padding: 2px;
}

/* 动画 */
.slide-up-enter-active,
.slide-up-leave-active {
  transition: all 0.3s ease;
}

.slide-up-enter-from,
.slide-up-leave-to {
  opacity: 0;
  transform: translateY(20px);
}

.list-enter-active,
.list-leave-active {
  transition: all 0.3s ease;
}

.list-enter-from {
  opacity: 0;
  transform: translateX(-20px);
}

.list-leave-to {
  opacity: 0;
  transform: translateX(20px);
}

.history-list-enter-active,
.history-list-leave-active {
  transition: all 0.3s ease;
}

.history-list-enter-from {
  opacity: 0;
  transform: translateX(20px);
}

.history-list-leave-to {
  opacity: 0;
  transform: translateX(-20px);
}
</style>
