<template>
  <div class="login-container">
    <el-card class="login-card" shadow="hover">
      <div class="login-header">
        <h2 class="title">计算机专业考研智能择校系统</h2>
        <p class="subtitle">{{ isLogin ? '欢迎回来，请登录您的账号' : '注册新账号，开启择校之旅' }}</p>
      </div>

      <el-form :model="authForm" label-position="top" size="large" class="login-form">
        <el-form-item label="账号">
          <el-input v-model="authForm.username" placeholder="请输入账号" clearable prefix-icon="User" />
        </el-form-item>
        
        <el-form-item label="密码">
          <el-input v-model="authForm.password" type="password" placeholder="请输入密码" show-password clearable prefix-icon="Lock" @keyup.enter="submitAuth" />
        </el-form-item>

        <el-form-item v-if="!isLogin" label="昵称">
          <el-input v-model="authForm.nickname" placeholder="系统里怎么称呼你？" clearable prefix-icon="Star" />
        </el-form-item>

        <el-form-item style="margin-top: 30px;">
          <el-button type="primary" class="submit-btn" :loading="loading" @click="submitAuth">
            {{ isLogin ? '登 录' : '注 册' }}
          </el-button>
        </el-form-item>
      </el-form>

      <div class="toggle-action">
        <span class="text">{{ isLogin ? '还没有账号？' : '已有账号？' }}</span>
        <el-button type="primary" link @click="toggleAuthType">
          {{ isLogin ? '立即注册' : '返回登录' }}
        </el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import axios from 'axios'
import { ElMessage } from 'element-plus'
import { User, Lock, Star } from '@element-plus/icons-vue' // 引入图标库

const router = useRouter()

// 状态控制
const authType = ref('login')
const isLogin = computed(() => authType.value === 'login')
const loading = ref(false)

// 表单数据
const authForm = ref({
  username: '',
  password: '',
  nickname: ''
})

// 切换登录/注册
const toggleAuthType = () => {
  authType.value = isLogin.value ? 'register' : 'login'
  authForm.value = { username: '', password: '', nickname: '' } // 清空表单
}

// 提交逻辑
const submitAuth = async () => {
  if (!authForm.value.username || !authForm.value.password) {
    ElMessage.warning('账号和密码不能为空哦！')
    return
  }

  loading.value = true
  try {
    if (isLogin.value) {
      // ===== 登录逻辑 =====
      const res = await axios.post('http://localhost:8080/api/user/login', authForm.value)
      if (res.data.code === 200) {
        // 探照灯：严格检查后端是否真的传回了数据实体
        if (res.data.data && res.data.data !== null) {
          const userData = res.data.data
          ElMessage.success('登录成功，欢迎回来！')
          localStorage.setItem('user', JSON.stringify(userData))
          // 核心拦截：如果没有省份或分数，说明是首次登录的新用户，踢去完善资料！
          if (!userData.province || !userData.score) {
            router.push('/profile')
          } else {
            // 老用户，资料齐全，直接进主页
            router.push('/dashboard')
          }
        } else {
          ElMessage.error('系统异常：后端验证通过，但未返回用户凭证，请检查后端代码！')
        }
      } else {
        ElMessage.error(res.data.message || '登录失败，请检查账号密码')
      }
    } else {
      // ===== 注册逻辑 =====
      const res = await axios.post('http://localhost:8080/api/user/register', authForm.value)
      if (res.data.code === 200) {
        ElMessage.success('注册成功！请使用新账号登录')
        // 自动把刚刚注册的账号填入登录框并切换回登录状态
        authForm.value = { username: authForm.value.username, password: '', nickname: '' }
        authType.value = 'login'
      } else {
        ElMessage.error(res.data.message || '注册失败')
      }
    }
  } catch (error) {
    console.error(error)
    ElMessage.error(error.response?.data?.message || '服务器连接失败，请检查后端状态')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
/* 极简高级灰白背景 */
.login-container {
  min-height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  background-color: #f0f2f5;
  background-image: url('data:image/svg+xml,%3Csvg width="60" height="60" viewBox="0 0 60 60" xmlns="http://www.w3.org/2000/svg"%3E%3Cg fill="none" fill-rule="evenodd"%3E%3Cg fill="%23d5d7da" fill-opacity="0.4"%3E%3Cpath d="M36 34v-4h-2v4h-4v2h4v4h2v-4h4v-2h-4zm0-30V0h-2v4h-4v2h4v4h2V6h4V4h-4zM6 34v-4H4v4H0v2h4v4h2v-4h4v-2H6zM6 4V0H4v4H0v2h4v4h2V6h4V4H6z"/%3E%3C/g%3E%3C/g%3E%3C/svg%3E');
}

.login-card {
  width: 100%;
  max-width: 420px;
  border-radius: 12px;
  border: none;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.05);
  padding: 20px;
}

.login-header {
  text-align: center;
  margin-bottom: 30px;
}

.login-header .title {
  margin: 0;
  font-size: 22px;
  color: #1f2f3d;
  font-weight: 600;
  letter-spacing: 1px;
}

.login-header .subtitle {
  margin-top: 10px;
  font-size: 14px;
  color: #909399;
}

.submit-btn {
  width: 100%;
  font-size: 16px;
  letter-spacing: 2px;
  border-radius: 6px;
}

.toggle-action {
  text-align: center;
  margin-top: 15px;
}

.toggle-action .text {
  font-size: 14px;
  color: #606266;
  margin-right: 5px;
}
</style>
