import { createRouter, createWebHistory } from 'vue-router'
import { ElMessage } from 'element-plus'

// 路由白名单：无需登录即可访问
const whiteList = ['/login', '/register']

// 从 localStorage 获取当前用户
function getCurrentUser() {
  const userStr = localStorage.getItem('user')
  try {
    return userStr ? JSON.parse(userStr) : null
  } catch {
    return null
  }
}

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    // 登录页（白名单）
    {
      path: '/login',
      name: 'login',
      component: () => import('../views/Login.vue'),
      meta: { activeMenu: '/dashboard' }
    },
    {
      path: '/register',
      name: 'register',
      component: () => import('../views/Login.vue'),
      meta: { activeMenu: '/dashboard' }
    },

    // 主页 Layout 容器
    {
      path: '/',
      component: () => import('../components/Layout.vue'),
      redirect: '/dashboard',
      children: [
        // 首页（排行榜聚合页）- 公开访问
        {
          path: 'dashboard',
          name: 'Dashboard',
          component: () => import('../views/Dashboard.vue'),
          meta: { activeMenu: '/dashboard', title: '首页', public: true }
        },
        // 院校推荐 - 需要登录
        {
          path: 'recommend',
          name: 'Recommend',
          component: () => import('../views/Recommend.vue'),
          meta: { activeMenu: '/recommend', title: '智能择校' }
        },
        // 图谱探索 - 公开访问（只读）
        {
          path: 'graph-explorer',
          name: 'GraphExplorer',
          component: () => import('../views/GraphExplorer.vue'),
          meta: { activeMenu: '/graph-explorer', title: '图谱探索', public: true }
        },
        // 我的收藏 - 需要登录
        {
          path: 'my-favorites',
          name: 'MyFavorites',
          component: () => import('../views/MyFavorites.vue'),
          meta: { activeMenu: '/my-favorites', title: '我的收藏' }
        },
        // 我的评分 - 需要登录
        {
          path: 'my-ratings',
          name: 'MyRatings',
          component: () => import('../views/MyRatings.vue'),
          meta: { activeMenu: '/my-ratings', title: '我的评分' }
        },
        // 院校详情 - 公开访问（部分功能需要登录）
        {
          path: 'school/:name',
          name: 'SchoolDetail',
          component: () => import('../views/SchoolDetail.vue'),
          meta: { activeMenu: '/recommend', title: '院校详情', public: true }
        },
        // 个人资料 - 需要登录
        {
          path: 'profile',
          name: 'Profile',
          component: () => import('../views/Profile.vue'),
          meta: { activeMenu: '/recommend', title: '个人资料' }
        },
        // 院校对比 - 需要登录
        {
          path: 'compare',
          name: 'SchoolCompare',
          component: () => import('../views/SchoolCompare.vue'),
          meta: { activeMenu: '/compare', title: '院校对比' }
        }
      ]
    },

    // 管理员后台（独立布局）
    {
      path: '/admin',
      component: () => import('../components/AdminLayout.vue'),
      redirect: '/admin/university',
      children: [
        {
          path: 'university',
          name: 'AdminUniversity',
          component: () => import('../views/admin/AdminUniversity.vue'),
          meta: { title: '院校管理', requireAdmin: true }
        },
        {
          path: 'major',
          name: 'AdminMajor',
          component: () => import('../views/admin/AdminMajor.vue'),
          meta: { title: '专业管理', requireAdmin: true }
        },
        {
          path: 'import',
          name: 'CrawlerImport',
          component: () => import('../views/admin/CrawlerImport.vue'),
          meta: { title: '数据导入', requireAdmin: true }
        },
        {
          path: 'user',
          name: 'AdminUser',
          component: () => import('../views/admin/AdminUser.vue'),
          meta: { title: '用户管理', requireAdmin: true }
        }
      ]
    }
  ]
})

// 路由守卫 - 支持公开页面标记
router.beforeEach((to, from, next) => {
  // 白名单（登录/注册页）直接放行
  if (whiteList.includes(to.path)) {
    return next()
  }

  // 标记为 public 的页面允许游客访问
  if (to.meta.public) {
    return next()
  }

  // 检查登录状态
  const user = getCurrentUser()
  if (!user || !user.username) {
    return next('/login')
  }

  // /admin 路径需要 admin 角色
  if (to.path.startsWith('/admin')) {
    if (user.role !== 'admin') {
      ElMessage.error('无管理员权限，禁止访问后台')
      return next('/dashboard')
    }
  }

  // 其他页面正常放行
  next()
})

export default router
