<template>
  <div class="app-layout">
    <!-- 顶栏导航 -->
    <header class="main-header">
      <div class="header-left">
        <span class="logo" @click="router.push('/dashboard')">
          <el-icon><Monitor /></el-icon>
          考研择校系统
        </span>
      </div>

      <el-menu
        mode="horizontal"
        :default-active="activeMenu"
        :ellipsis="false"
        class="header-nav"
        @select="handleNavSelect"
      >
        <el-menu-item index="/dashboard">
          <span>首页</span>
        </el-menu-item>
        <el-menu-item index="/recommend">
          <span>院校推荐</span>
        </el-menu-item>
        <el-menu-item index="/graph-explorer">
          <span>数据可视化</span>
        </el-menu-item>
        <el-menu-item index="/my-favorites">
          <span>我的收藏</span>
        </el-menu-item>
        <el-menu-item index="/my-ratings">
          <span>我的评分</span>
        </el-menu-item>
        <el-menu-item index="/compare">
          <span>院校对比</span>
        </el-menu-item>
      </el-menu>

      <div class="header-right">
        <el-dropdown @command="handleCommand" trigger="click">
          <span class="user-info">
            <el-avatar :size="32" style="background-color: #409EFF;">
              {{ currentUser?.nickname?.charAt(0) || currentUser?.username?.charAt(0) || 'U' }}
            </el-avatar>
            <span class="username">{{ currentUser?.nickname || currentUser?.username }}</span>
            <el-icon><ArrowDown /></el-icon>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile">
                <el-icon><User /></el-icon>
                个人资料
              </el-dropdown-item>
              <el-dropdown-item v-if="isAdmin" command="admin" divided>
                <el-icon><Setting /></el-icon>
                后台管理
              </el-dropdown-item>
              <el-dropdown-item command="logout" divided>
                <el-icon><SwitchButton /></el-icon>
                退出登录
              </el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </header>

    <!-- 主内容区域 -->
    <main class="main-content">
      <router-view v-slot="{ Component, route }">
        <keep-alive include="Recommend,GraphExplorer">
          <component :is="Component" :key="route.path" />
        </keep-alive>
      </router-view>
    </main>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import {
  Monitor,
  User,
  ArrowDown,
  SwitchButton,
  Setting
} from '@element-plus/icons-vue'

const router = useRouter()
const route = useRoute()

// 当前用户信息
const currentUser = ref({})
const updateCurrentUser = () => {
  const userStr = localStorage.getItem('user')
  try {
    currentUser.value = userStr ? JSON.parse(userStr) : {}
  } catch {
    currentUser.value = {}
  }
}

// 动态计算当前高亮的菜单项（解决动态路由高亮丢失问题）
const activeMenu = computed(() => {
  // 优先使用 meta.activeMenu
  if (route.meta?.activeMenu) {
    return route.meta.activeMenu
  }
  // 对于精确路径，直接匹配
  const currentPath = route.path
  // 提取基础路径（去掉动态参数部分）
  const basePath = '/' + currentPath.split('/').filter(Boolean)[0]
  return basePath
})

// 导航选择处理
const handleNavSelect = (index) => {
  router.push(index)
}

// 下拉菜单命令处理
const handleCommand = (command) => {
  if (command === 'logout') {
    localStorage.removeItem('user')
    localStorage.removeItem('compareSchools')
    router.push('/login')
  } else if (command === 'profile') {
    router.push('/profile')
  } else if (command === 'admin') {
    router.push('/admin/university')
  }
}

// 判断是否为管理员
const isAdmin = computed(() => {
  return currentUser.value?.role === 'admin'
})

onMounted(() => {
  updateCurrentUser()

  // 监听用户信息变化
  window.addEventListener('storage', (e) => {
    if (e.key === 'user') {
      updateCurrentUser()
    }
  })
})
</script>

<style scoped>
.app-layout {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.main-header {
  display: flex;
  align-items: center;
  background: #fff;
  border-bottom: 1px solid #e4e7ed;
  padding: 0 20px;
  height: 60px;
  position: sticky;
  top: 0;
  z-index: 1000;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
}

.header-left {
  flex-shrink: 0;
  margin-right: 40px;
}

.logo {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 18px;
  font-weight: 600;
  color: #409EFF;
  cursor: pointer;
  transition: opacity 0.3s;
}

.logo:hover {
  opacity: 0.8;
}

.logo .el-icon {
  font-size: 24px;
}

.header-nav {
  flex: 1;
  border-bottom: none;
}

.header-nav .el-menu-item {
  display: flex;
  align-items: center;
  gap: 6px;
}

.header-nav .el-menu-item .el-icon {
  margin-right: 2px;
}

.header-right {
  flex-shrink: 0;
  margin-left: 20px;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  padding: 4px 8px;
  border-radius: 4px;
  transition: background-color 0.3s;
}

.user-info:hover {
  background-color: #f5f7fa;
}

.username {
  font-size: 14px;
  color: #606266;
  font-weight: 500;
  max-width: 100px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.main-content {
  flex: 1;
  padding: 20px;
  background-color: #f5f7fa;
}

/* 下拉菜单图标对齐 */
:deep(.el-dropdown-menu__item) {
  display: flex;
  align-items: center;
  gap: 8px;
}
</style>
