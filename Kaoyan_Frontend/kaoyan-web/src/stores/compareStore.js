// 院校对比状态管理
// 使用简单的 reactive 对象实现跨组件状态共享

import { reactive, readonly } from 'vue'
import { ElMessage } from 'element-plus'

const MAX_SCHOOLS = 3
const MAX_HISTORY = 20  // 最多保留 20 条历史记录

const state = reactive({
  // 已选中的学校列表（当前临时托盘）
  schools: [],
  // 当前选中的专业（用于对比）
  majorName: '',
  // 对比历史记录
  compareHistory: []
})

export function useCompareStore() {
  // 安全提取学校名称（兼容纯字符串或对象数组）
  const getSchoolKeys = (schoolsList) => {
    if (!schoolsList || !Array.isArray(schoolsList)) return ''
    return [...schoolsList]
      .map(s => typeof s === 'string' ? s : (s.schoolName || s.name || ''))
      .filter(Boolean)
      .sort()
      .join(',')
  }

  // 保存到历史记录（防重复 + 容量控制）
  const saveToHistory = () => {
    if (!state.schools || state.schools.length === 0) return

    // 与最新记录比对学校组合和专业名称
    if (state.compareHistory.length > 0) {
      const currentSchoolsStr = getSchoolKeys(state.schools)
      const lastSchoolsStr = getSchoolKeys(state.compareHistory[0].schools)
      const currentMajor = state.majorName || ''
      const lastMajor = state.compareHistory[0].majorName || ''

      // 学校组合 + 专业名称 都完全一致才判定为重复
      if (currentSchoolsStr === lastSchoolsStr && currentMajor === lastMajor) {
        return
      }
    }

    // 深拷贝快照，防止响应式污染
    const snapshot = {
      id: Date.now(),
      schools: JSON.parse(JSON.stringify(state.schools)),
      majorName: state.majorName || '',
      createdAt: new Date().toLocaleString('zh-CN')
    }

    // 插入到数组首位
    state.compareHistory.unshift(snapshot)

    // 容量控制：最多保留 20 条
    if (state.compareHistory.length > MAX_HISTORY) {
      state.compareHistory = state.compareHistory.slice(0, MAX_HISTORY)
    }

    saveToStorage()
  }

  // 获取历史记录
  const getHistory = () => {
    return [...state.compareHistory]
  }

  // 删除单条历史记录
  const deleteHistory = (id) => {
    const index = state.compareHistory.findIndex(item => item.id === id)
    if (index > -1) {
      state.compareHistory.splice(index, 1)
      saveToStorage()
    }
  }

  // 清空全部历史记录
  const clearAllHistory = () => {
    state.compareHistory = []
    saveToStorage()
  }

  // 添加学校到对比列表
  const addSchool = (schoolName) => {
    if (!schoolName) return false

    // 检查是否已存在
    if (state.schools.includes(schoolName)) {
      ElMessage.warning('该院校已在对比列表中')
      return false
    }

    // 检查是否达到上限
    if (state.schools.length >= MAX_SCHOOLS) {
      ElMessage.warning('最多只能对比 3 所院校哦！')
      return false
    }

    state.schools.push(schoolName)
    saveToStorage()
    return true
  }

  // 从对比列表移除学校
  const removeSchool = (schoolName) => {
    const index = state.schools.indexOf(schoolName)
    if (index > -1) {
      state.schools.splice(index, 1)
      saveToStorage()
    }
  }

  // 清空对比列表（当前托盘）
  const clearSchools = () => {
    state.schools = []
    state.majorName = ''
    saveToStorage()
  }

  // 检查学校是否已选中
  const isSelected = (schoolName) => {
    return state.schools.includes(schoolName)
  }

  // 获取当前选中数量
  const getCount = () => {
    return state.schools.length
  }

  // 是否达到上限
  const isFull = () => {
    return state.schools.length >= MAX_SCHOOLS
  }

  // 设置/获取当前专业
  const setMajor = (major) => {
    state.majorName = major
    saveToStorage()
  }

  // 从 localStorage 恢复状态（同时恢复 schools 和 compareHistory）
  const restoreFromStorage = () => {
    try {
      const saved = localStorage.getItem('compareSchools')
      if (saved) {
        const data = JSON.parse(saved)
        const userStr = localStorage.getItem('user')
        const userData = userStr ? JSON.parse(userStr) : {}
        const currentUsername = userData?.username || null

        // 严格校验：用户名不匹配则清空
        if (data.username !== currentUsername) {
          localStorage.removeItem('compareSchools')
          state.schools = []
          state.majorName = ''
          state.compareHistory = []
          return
        }

        // 恢复 schools（防止刷新/多标签页丢失）
        state.schools = data.schools || []
        state.majorName = data.majorName || ''
        // 恢复历史记录
        state.compareHistory = data.compareHistory || []
      }
    } catch (e) {
      console.warn('Failed to restore compare state:', e)
    }
  }

  // 保存状态到 localStorage
  const saveToStorage = () => {
    try {
      const userStr = localStorage.getItem('user')
      const userData = userStr ? JSON.parse(userStr) : {}
      const currentUsername = userData?.username || null

      localStorage.setItem('compareSchools', JSON.stringify({
        schools: state.schools,
        majorName: state.majorName,
        compareHistory: state.compareHistory,
        username: currentUsername
      }))
    } catch (e) {
      console.warn('Failed to save compare state:', e)
    }
  }

  // 初始化
  restoreFromStorage()

  return {
    // 使用 getter 确保响应式追踪
    get schools() {
      return state.schools
    },
    get majorName() {
      return state.majorName
    },
    get compareHistory() {
      return state.compareHistory
    },
    addSchool,
    removeSchool,
    clearSchools,
    isSelected,
    getCount,
    isFull,
    setMajor,
    saveToHistory,
    getHistory,
    deleteHistory,
    clearAllHistory,
    MAX_SCHOOLS,
    MAX_HISTORY
  }
}
