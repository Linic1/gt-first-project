import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  { path: '/', redirect: '/dashboard' },
  {
    path: '/login',
    name: 'Login',
    component: () => import('../views/LoginView.vue'),
    meta: { title: '登录' }
  },
  {
    path: '/dashboard',
    name: 'Dashboard',
    component: () => import('../views/DashboardView.vue'),
    meta: { title: '仪表盘', requiresAuth: true }
  }
  // TODO: 设备台账、借用审批、维修报废、耗材、统计、系统管理等路由
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  document.title = `${to.meta.title || '实验室设备管理系统'} - 实验室设备管理系统`
  // TODO: 登录态校验（token），未登录跳转 /login
  return true
})

export default router
