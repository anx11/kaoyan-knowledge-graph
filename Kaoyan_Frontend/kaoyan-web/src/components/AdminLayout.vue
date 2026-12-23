<template>
  <div class="admin-layout">
    <!-- 顶部导航 -->
    <header class="admin-header">
      <div class="header-left">
        <span class="admin-title">
          <el-icon><Setting /></el-icon>
          考研系统后台
        </span>
      </div>
      <div class="header-right">
        <el-button type="primary" link @click="goHome">
          <el-icon><HomeFilled /></el-icon>
          返回前台
        </el-button>
        <el-divider direction="vertical" />
        <el-button type="danger" link @click="handleLogout">
          <el-icon><SwitchButton /></el-icon>
          退出登录
        </el-button>
      </div>
    </header>

    <!-- 主体区域 -->
    <div class="admin-body">
      <!-- 左侧菜单 -->
      <aside class="admin-aside">
        <el-menu
          :default-active="activeMenu"
          router
          class="admin-menu"
          background-color="#304156"
          text-color="#bfcbd9"
          active-text-color="#409EFF"
        >
          <el-menu-item index="/admin/university">
            <el-icon><School /></el-icon>
            <span>院校管理</span>
          </el-menu-item>
          <el-menu-item index="/admin/major">
            <el-icon><Memo /></el-icon>
            <span>专业管理</span>
          </el-menu-item>
          <el-menu-item index="/admin/import">
            <el-icon><Upload /></el-icon>
            <span>数据导入</span>
          </el-menu-item>
          <el-menu-item index="/admin/user">
            <el-icon><User /></el-icon>
            <span>用户管理</span>
          </el-menu-item>
        </el-menu>
      </aside>

      <!-- 内容区 -->
      <main class="admin-main">
        <router-view />
      </main>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import {
  Setting, HomeFilled, SwitchButton, School, User, Memo, Upload
} from '@element-plus/icons-vue'

const router = useRouter()
const route = useRoute()

const activeMenu = computed(() => route.path)

const goHome = () => {
  router.push('/dashboard')
}

const handleLogout = () => {
  localStorage.removeItem('user')
  router.push('/login')
}
</script>

<style scoped>
.admin-layout {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background-color: #f0f2f5;
}

.admin-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #fff;
  border-bottom: 1px solid #e4e7ed;
  padding: 0 20px;
  height: 56px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.08);
  position: relative;
  z-index: 10;
}

.header-left {
  display: flex;
  align-items: center;
}

.admin-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 4px;
}

.admin-body {
  flex: 1;
  display: flex;
  overflow: hidden;
}

.admin-aside {
  width: 200px;
  background-color: #304156;
  overflow-y: auto;
  flex-shrink: 0;
}

.admin-menu {
  border-right: none;
}

.admin-menu .el-menu-item {
  height: 50px;
  line-height: 50px;
  font-size: 14px;
}

.admin-menu .el-menu-item .el-icon {
  margin-right: 8px;
}

.admin-main {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
}
</style>
