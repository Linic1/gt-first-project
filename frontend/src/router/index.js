import { createRouter, createWebHistory } from 'vue-router'

const ALL = ['SYSTEM_ADMIN', 'LAB_ADMIN', 'BORROWER']
const MANAGE = ['SYSTEM_ADMIN', 'LAB_ADMIN']

const routes = [
  { path: '/login', name: 'Login', component: () => import('../views/LoginView.vue'), meta: { title: '登录', public: true } },
  {
    path: '/',
    component: () => import('../layouts/MainLayout.vue'),
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', name: 'Dashboard', component: () => import('../views/DashboardView.vue'), meta: { title: '数据仪表盘', roles: ALL, icon: 'Odometer' } },
      { path: 'equipment', name: 'Equipment', component: () => import('../views/EquipmentView.vue'), meta: { title: '设备台账', roles: ALL, icon: 'Monitor' } },
      { path: 'laboratories', name: 'Laboratories', component: () => import('../views/LaboratoriesView.vue'), meta: { title: '实验室管理', roles: ALL, icon: 'OfficeBuilding' } },
      { path: 'borrow', name: 'Borrow', component: () => import('../views/BorrowView.vue'), meta: { title: '借用管理', roles: ALL, icon: 'Switch' } },
      { path: 'repair', name: 'Repair', component: () => import('../views/RepairView.vue'), meta: { title: '维修工单', roles: ALL, icon: 'Tools' } },
      { path: 'consumables', name: 'Consumables', component: () => import('../views/ConsumablesView.vue'), meta: { title: '耗材管理', roles: ALL, icon: 'Box' } },
      { path: 'announcements', name: 'Announcements', component: () => import('../views/AnnouncementsView.vue'), meta: { title: '公告管理', roles: ALL, icon: 'Bell' } },
      { path: 'stats', name: 'Stats', component: () => import('../views/StatsView.vue'), meta: { title: '统计报表', roles: MANAGE, icon: 'DataAnalysis' } },
      { path: 'users', name: 'Users', component: () => import('../views/UsersView.vue'), meta: { title: '用户与角色', roles: ['SYSTEM_ADMIN'], icon: 'User' } },
      { path: 'logs', name: 'Logs', component: () => import('../views/LogsView.vue'), meta: { title: '操作日志', roles: MANAGE, icon: 'Document' } },
      { path: 'settings', name: 'Settings', component: () => import('../views/SettingsView.vue'), meta: { title: '系统设置', roles: ['SYSTEM_ADMIN'], icon: 'Setting' } },
      { path: 'profile', name: 'Profile', component: () => import('../views/ProfileView.vue'), meta: { title: '个人中心', roles: ALL, hidden: true } }
    ]
  },
  { path: '/:pathMatch(.*)*', name: 'NotFound', component: () => import('../views/NotFoundView.vue'), meta: { title: '页面不存在', public: true } }
]

const router = createRouter({ history: createWebHistory(), routes })

router.beforeEach(to => {
  document.title = `${to.meta.title || '实验室设备管理系统'} · 实验室设备管理系统`
  const token = localStorage.getItem('les_token')
  const user = JSON.parse(localStorage.getItem('les_user') || 'null')
  if (!to.meta.public && (!token || !user)) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (to.path === '/login' && token && user) return '/dashboard'
  if (to.meta.roles && user && !to.meta.roles.includes(user.roleCode)) {
    return '/dashboard'
  }
  return true
})

export default router
