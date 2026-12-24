<template>
  <div class="layout">
    <!-- 移动端遮罩 -->
    <div v-if="mobileOpen" class="mask" @click="mobileOpen = false" />
    <aside class="sidebar" :class="{ collapsed, mobileOpen }">
      <div class="logo">
        <div class="logo-icon"><el-icon :size="22"><Cpu /></el-icon></div>
        <div v-if="!collapsed" class="logo-text">
          <div class="logo-title">实验室设备管理</div>
          <div class="logo-sub">云南工商学院</div>
        </div>
      </div>
      <el-menu :default-active="route.path" router class="menu" :collapse="collapsed" background-color="transparent" text-color="#c7d2fe" active-text-color="#ffffff">
        <el-menu-item v-for="item in menus" :key="item.path" :index="item.path" @click="mobileOpen = false">
          <el-icon><component :is="item.icon" /></el-icon>
          <template #title>{{ item.title }}</template>
        </el-menu-item>
      </el-menu>
      <div v-if="!collapsed" class="side-foot">
        <el-tag :type="auth.isDemo ? 'warning' : 'success'" effect="dark" round>
          {{ auth.isDemo ? '演示模式 · 本地数据' : '真实后端模式 · /api' }}
        </el-tag>
        <div class="side-user">
          <el-avatar :size="34" class="avatar">{{ auth.user?.realName?.slice(0, 1) }}</el-avatar>
          <div>
            <div class="side-name">{{ auth.user?.realName }}</div>
            <div class="side-role">{{ auth.user?.roleName }}</div>
          </div>
        </div>
      </div>
    </aside>

    <div class="main">
      <header class="topbar">
        <el-button text class="fold-btn" @click="toggleSidebar">
          <el-icon :size="20"><Fold v-if="!collapsed" /><Expand v-else /></el-icon>
        </el-button>
        <el-breadcrumb separator="/">
          <el-breadcrumb-item :to="{ path: '/dashboard' }">首页</el-breadcrumb-item>
          <el-breadcrumb-item>{{ route.meta.title }}</el-breadcrumb-item>
        </el-breadcrumb>
        <div class="spacer" />
        <el-input v-model="globalKeyword" class="global-search" placeholder="搜索设备 / 编号，回车跳转台账" clearable @keyup.enter="globalSearch">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-tag v-if="auth.isDemo" type="warning" effect="dark" round class="mode-tag">演示模式</el-tag>
        <el-tag v-else type="success" effect="dark" round class="mode-tag">真实后端</el-tag>
        <el-badge :value="unread || undefined" class="bell">
          <el-button text circle @click="openNotifications"><el-icon :size="20"><Bell /></el-icon></el-button>
        </el-badge>
        <el-dropdown trigger="click" @command="onUserCommand">
          <div class="user-chip">
            <el-avatar :size="34" class="avatar">{{ auth.user?.realName?.slice(0, 1) }}</el-avatar>
            <span class="user-name">{{ auth.user?.realName }}</span>
            <el-icon><ArrowDown /></el-icon>
          </div>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile"><el-icon><User /></el-icon>个人中心</el-dropdown-item>
              <el-dropdown-item v-if="auth.isDemo" command="reset"><el-icon><Refresh /></el-icon>重置演示数据</el-dropdown-item>
              <el-dropdown-item command="switchMode"><el-icon><Switch /></el-icon>{{ auth.isDemo ? '切换到真实后端模式' : '切换到演示模式' }}</el-dropdown-item>
              <el-dropdown-item divided command="logout"><el-icon><SwitchButton /></el-icon>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </header>

      <main class="content">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in"><component :is="Component" /></transition>
        </router-view>
      </main>
      <footer class="footer">基于 SpringBoot + Vue 的实验室设备管理系统 · 云南工商学院毕业设计{{ auth.isDemo ? ' · 当前为演示模式，数据保存在浏览器本地' : ' · 当前连接真实后端 /api' }}</footer>
    </div>

    <el-drawer v-model="notifyOpen" title="通知中心" size="380px">
      <div class="notify-head">
        <span class="muted">共 {{ notifications.length }} 条，{{ unread }} 条未读</span>
        <el-button text type="primary" @click="readAll">全部已读</el-button>
      </div>
      <el-empty v-if="!notifications.length" description="暂无通知" />
      <div v-for="n in notifications" :key="n.id" class="notify-item" :class="{ unread: !n.read }" @click="readOne(n)">
        <div class="notify-title"><span v-if="!n.read" class="dot" />{{ n.title }}</div>
        <div class="notify-content">{{ n.content }}</div>
        <div class="muted">{{ fmtDate(n.createdAt) }}</div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ArrowDown, Bell, Box, Cpu, DataAnalysis, Document, Expand, Fold, Monitor,
  Odometer, OfficeBuilding, Refresh, Search, Setting, Switch, SwitchButton, Tools, User
} from '@element-plus/icons-vue'
import { useAuthStore } from '../stores/auth'
import { api } from '../api'
import { fmtDate } from '../utils/constants'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const collapsed = ref(false)
const mobileOpen = ref(false)
const globalKeyword = ref('')
const notifyOpen = ref(false)
const notifications = ref([])
const unread = computed(() => notifications.value.filter(n => !n.read).length)

const ALL_MENUS = [
  { path: '/dashboard', title: '数据仪表盘', icon: Odometer, roles: ['SYSTEM_ADMIN', 'LAB_ADMIN', 'BORROWER'] },
  { path: '/equipment', title: '设备台账', icon: Monitor, roles: ['SYSTEM_ADMIN', 'LAB_ADMIN', 'BORROWER'] },
  { path: '/laboratories', title: '实验室管理', icon: OfficeBuilding, roles: ['SYSTEM_ADMIN', 'LAB_ADMIN', 'BORROWER'] },
  { path: '/borrow', title: '借用管理', icon: Switch, roles: ['SYSTEM_ADMIN', 'LAB_ADMIN', 'BORROWER'] },
  { path: '/repair', title: '维修工单', icon: Tools, roles: ['SYSTEM_ADMIN', 'LAB_ADMIN', 'BORROWER'] },
  { path: '/consumables', title: '耗材管理', icon: Box, roles: ['SYSTEM_ADMIN', 'LAB_ADMIN', 'BORROWER'] },
  { path: '/announcements', title: '公告管理', icon: Bell, roles: ['SYSTEM_ADMIN', 'LAB_ADMIN', 'BORROWER'] },
  { path: '/stats', title: '统计报表', icon: DataAnalysis, roles: ['SYSTEM_ADMIN', 'LAB_ADMIN'] },
  { path: '/users', title: '用户与角色', icon: User, roles: ['SYSTEM_ADMIN'] },
  { path: '/logs', title: '操作日志', icon: Document, roles: ['SYSTEM_ADMIN', 'LAB_ADMIN'] },
  { path: '/settings', title: '系统设置', icon: Setting, roles: ['SYSTEM_ADMIN'] }
]
const menus = computed(() => ALL_MENUS.filter(m => m.roles.includes(auth.roleCode)))

function toggleSidebar() {
  if (window.innerWidth <= 768) mobileOpen.value = !mobileOpen.value
  else collapsed.value = !collapsed.value
}
function globalSearch() {
  router.push({ path: '/equipment', query: { keyword: globalKeyword.value } })
}
async function loadNotifications() {
  try { notifications.value = await api.notifications() } catch { notifications.value = [] }
}
function openNotifications() { notifyOpen.value = true; loadNotifications() }
async function readOne(n) {
  if (!n.read) { await api.notificationRead(n.id); n.read = true }
}
async function readAll() {
  await api.notificationsReadAll()
  notifications.value.forEach(n => { n.read = true })
}
async function onUserCommand(cmd) {
  if (cmd === 'profile') router.push('/profile')
  if (cmd === 'logout') {
    await auth.logout()
    ElMessage.success('已退出登录')
    router.push('/login')
  }
  if (cmd === 'reset') {
    await ElMessageBox.confirm('将恢复全部演示数据到初始状态，当前演示操作记录将被清除。确定重置？', '重置演示数据', { type: 'warning' })
    auth.resetDemoData()
    ElMessage.success('演示数据已重置')
    loadNotifications()
    router.go(0)
  }
  if (cmd === 'switchMode') {
    const target = auth.isDemo ? 'real' : 'demo'
    await ElMessageBox.confirm(
      target === 'real' ? '切换到真实后端模式后将请求 /api 接口，需 Spring Boot 后端已启动。切换后需重新登录。' : '切换回演示模式将使用浏览器本地演示数据。切换后需重新登录。',
      '切换模式', { type: 'warning' })
    auth.setMode(target)
    await auth.logout()
    router.push('/login')
  }
}
onMounted(loadNotifications)
</script>

<style scoped>
.layout { display: flex; min-height: 100vh; }
.sidebar {
  width: 232px; flex-shrink: 0; background: var(--sidebar-bg); color: #fff;
  display: flex; flex-direction: column; position: sticky; top: 0; height: 100vh;
  transition: width .25s, transform .25s; z-index: 100; overflow: hidden;
}
.sidebar.collapsed { width: 68px; }
.logo { display: flex; align-items: center; gap: 12px; padding: 20px 18px; }
.logo-icon { width: 42px; height: 42px; border-radius: 12px; background: var(--gradient); display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.logo-title { font-weight: 800; font-size: 16px; white-space: nowrap; }
.logo-sub { font-size: 12px; color: #a5b4fc; margin-top: 2px; }
.menu { border-right: none; flex: 1; overflow-y: auto; padding: 0 10px; }
.menu :deep(.el-menu-item) { border-radius: 10px; margin: 4px 0; height: 46px; }
.menu :deep(.el-menu-item:hover) { background: rgba(255,255,255,.08); }
.menu :deep(.el-menu-item.is-active) { background: var(--gradient); box-shadow: 0 6px 16px rgba(79,70,229,.45); }
.side-foot { padding: 16px; border-top: 1px solid rgba(255,255,255,.12); display: flex; flex-direction: column; gap: 14px; align-items: flex-start; }
.side-user { display: flex; gap: 10px; align-items: center; }
.avatar { background: var(--gradient); color: #fff; font-weight: 700; }
.side-name { font-weight: 600; font-size: 14px; }
.side-role { font-size: 12px; color: #a5b4fc; }
.main { flex: 1; min-width: 0; display: flex; flex-direction: column; }
.topbar {
  height: 62px; background: rgba(255,255,255,.9); backdrop-filter: blur(8px);
  display: flex; align-items: center; gap: 14px; padding: 0 20px;
  border-bottom: 1px solid #e2e8f0; position: sticky; top: 0; z-index: 90;
}
.spacer { flex: 1; }
.global-search { width: 280px; }
.user-chip { display: flex; align-items: center; gap: 8px; cursor: pointer; padding: 4px 6px; border-radius: 12px; }
.user-chip:hover { background: #f1f5f9; }
.user-name { font-weight: 600; font-size: 14px; }
.content { padding: 20px; flex: 1; }
.footer { text-align: center; color: #94a3b8; font-size: 12px; padding: 14px; }
.mask { position: fixed; inset: 0; background: rgba(15,23,42,.5); z-index: 99; }
.notify-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
.notify-item { padding: 14px; border-radius: 12px; background: #f8fafc; margin-bottom: 10px; cursor: pointer; }
.notify-item.unread { background: #eef2ff; border-left: 3px solid var(--primary); }
.notify-title { font-weight: 700; display: flex; align-items: center; gap: 8px; }
.notify-title .dot { width: 8px; height: 8px; border-radius: 50%; background: #ef4444; }
.notify-content { color: #475569; font-size: 13px; margin: 6px 0; line-height: 1.6; }
.fade-enter-active, .fade-leave-active { transition: opacity .18s; }
.fade-enter-from, .fade-leave-to { opacity: 0; }
@media (max-width: 768px) {
  .sidebar { position: fixed; left: 0; transform: translateX(-100%); }
  .sidebar.mobileOpen { transform: translateX(0); }
  .global-search, .mode-tag, .user-name { display: none; }
  .content { padding: 14px; }
}
</style>
