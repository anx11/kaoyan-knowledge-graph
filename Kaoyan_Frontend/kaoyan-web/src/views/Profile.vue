<template>
  <div style="display: flex; justify-content: center; align-items: center; height: 100vh; background-color: #f5f7fa;">
    <el-card style="width: 500px; padding: 20px; border-radius: 12px; box-shadow: 0 8px 20px rgba(0,0,0,0.1);">
      <div style="text-align: center; margin-bottom: 30px;">
        <h2 style="margin: 0; color: #409EFF;">👋 欢迎来到考研智能择校系统</h2>
        <p style="color: #909399; margin-top: 10px;">为了给您提供最精准的推荐，请先完善您的考研意向</p>
      </div>
      <el-form :model="profileForm" label-position="top">
        <el-form-item label="您的昵称">
          <el-input v-model="profileForm.nickname" placeholder="给自己起个好听的名字" />
        </el-form-item>
        <el-form-item label="意向省份 (必填)">
          <el-select v-model="profileForm.province" placeholder="请选择意向省份" style="width: 100%;" filterable clearable>
            <el-option v-for="item in provinceOptions" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>
        <el-form-item label="目标专业 (选填)">
          <el-select v-model="profileForm.targetMajor" placeholder="请选择目标专业" style="width: 100%;" clearable filterable>
            <el-option v-for="item in majorOptions" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>
        <el-form-item label="考研预估分数 (必填)">
          <el-input-number v-model="profileForm.score" :min="1" :max="500" style="width: 100%;" controls-position="right" placeholder="例如：330" />
        </el-form-item>
        <el-button type="primary" size="large" style="width: 100%; margin-top: 10px;" :loading="loading" @click="saveProfile">
          开启智能推荐之旅 ✨
        </el-button>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import axios from 'axios'
import { ElMessage } from 'element-plus'

const router = useRouter()
const loading = ref(false)
const profileForm = ref({ username: '', nickname: '', province: '', score: null, targetMajor: '', password: '' })
const provinceOptions = ref(['不限'])
const majorOptions = ref([])

// 从后端获取省份列表和专业列表
onMounted(async () => {
  const userStr = localStorage.getItem('user')
  if (userStr && userStr !== 'null') {
    const user = JSON.parse(userStr)
    profileForm.value = { ...user, password: '' }
  }
  // 获取省份列表
  try {
    const res = await axios.get('http://localhost:8080/api/user/provinces')
    if (res.data.code === 200 && res.data.data) {
      provinceOptions.value = ['不限', ...res.data.data]
    }
  } catch (e) {
    console.error('获取省份列表失败', e)
  }
  // 获取专业列表
  try {
    const res = await axios.get('http://localhost:8080/api/major-list')
    if (res.data.success) {
      majorOptions.value = res.data.data || []
    }
  } catch (e) {
    console.error('获取专业列表失败', e)
  }
})

const saveProfile = async () => {
  if (!profileForm.value.province || !profileForm.value.score) {
    ElMessage.warning('省份和分数是进行智能推荐的必要条件哦！')
    return
  }
  loading.value = true
  try {
    console.log('【Profile】准备提交的数据:', JSON.parse(JSON.stringify(profileForm.value)))
    const res = await axios.post('http://localhost:8080/api/user/update', profileForm.value)
    if (res.data.code === 200) {
      console.log('【Profile】后端返回的最新数据:', res.data.data)
      // 强制覆盖旧缓存
      localStorage.removeItem('user')
      localStorage.setItem('user', JSON.stringify(res.data.data))
      ElMessage.success('资料采录成功！正在为您生成专属推荐...')
      router.push('/dashboard')
    } else {
      ElMessage.error(res.data.message)
    }
  } catch (e) {
    console.error('【Profile】请求失败:', e)
    ElMessage.error('网络请求失败')
  } finally {
    loading.value = false
  }
}
</script>
