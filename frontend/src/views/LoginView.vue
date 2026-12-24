<template>
  <div class="login-page">
    <div class="orb orb1" /><div class="orb orb2" /><div class="orb orb3" />
    <div class="login-wrap">
      <section class="intro">
        <div class="brand"><div class="brand-icon"><el-icon :size="26"><Cpu /></el-icon></div><span>云南工商学院</span></div>
        <h1>实验室设备<br /><span class="gradient-text-light">智能管理系统</span></h1>
        <p class="intro-desc">基于 SpringBoot + Vue 的毕业设计系统：设备台账、借用审批、维修报废、耗材库存、统计报表与操作日志全流程线上化，让实验室资产管理更高效、更透明。</p>
        <div class="features">
          <div v-for="f in features" :key="f.title" class="feature">
            <el-icon :size="20"><component :is="f.icon" /></el-icon>
            <div><div class="feature-title">{{ f.title }}</div><div class="feature-desc">{{ f.desc }}</div></div>
          </div>
        </div>
        <div class="roles-hint">
          <el-tag effect="dark" round>系统管理员</el-tag>
          <el-tag effect="dark" type="success" round>实验室管理员</el-tag>
          <el-tag effect="dark" type="warning" round>学生借用者</el-tag>
          <span>三角色统一入口，按角色分配菜单与权限</span>
        </div>
      </section>

      <section class="login-card">
        <h2>欢迎登录</h2>
        <p class="muted">请选择运行模式后使用账号密码登录</p>

        <div class="mode-switch">
          <button :class="{ active: mode === 'demo' }" @click="switchMode('demo')">
            <el-icon><VideoPlay /></el-icon> 演示模式
            <small>本地演示数据，后端未启动可完整演示</small>
          </button>
          <button :class="{ active: mode === 'real' }" @click="switchMode('real')">
            <el-icon><Connection /></el-icon> 真实后端模式
            <small>请求 /api，需 Spring Boot 已启动</small>
          </button>
        </div>
        <el-alert v-if="mode === 'demo'" type="warning" :closable="false" show-icon
          title="当前为演示模式：数据保存在浏览器本地（localStorage），不会冒充已连接真实后端。演示账号密码均为 123456。" />
        <el-alert v-else type="info" :closable="false" show-icon
          title="当前为真实后端模式：将调用 POST /api/auth/login。若后端未启动，登录会失败并提示，可切回演示模式。" />

        <el-form ref="formRef" :model="form" :rules="rules" class="form" @keyup.enter="onSubmit">
          <el-form-item prop="username">
            <el-input v-model="form.username" size="large" placeholder="用户名" clearable>
              <template #prefix><el-icon><User /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-form-item prop="password">
            <el-input v-model="form.password" size="large" type="password" placeholder="密码" show-password>
              <template #prefix><el-icon><Lock /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-button type="primary" size="large" class="submit" :loading="loading" @click="onSubmit">登 录</el-button>
        </el-form>

        <el-divider>一键演示登录{{ mode === 'real' ? '（真实模式同样使用 seed 账号）' : '' }}</el-divider>
        <div class="quick">
          <el-button v-for="q in quickAccounts" :key="q.username" :loading="quickLoading === q.username" @click="quickLogin(q)">
            {{ q.label }}<span class="quick-user">{{ q.username }}</span>
          </el-button>
        </div>
        <div class="foot-actions">
          <el-button v-if="mode === 'demo'" text type="primary" @click="resetDemo">重置演示数据</el-button>
          <span class="muted">账号：admin / labadmin / student，密码 123456</span>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Box, Connection, Cpu, DataAnalysis, Lock, Monitor, Switch, Tools, User, VideoPlay } from '@element-plus/icons-vue'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()
const mode = ref(auth.mode)
const loading = ref(false)
const quickLoading = ref('')
const formRef = ref()
const form = reactive({ username: '', password: '' })
const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}
const features = [
  { icon: Monitor, title: '设备台账', desc: '全生命周期状态追踪' },
  { icon: Switch, title: '借用审批', desc: '申请—审批—领用—归还闭环' },
  { icon: Tools, title: '维修报废', desc: '工单派单与报废审批' },
  { icon: Box, title: '耗材库存', desc: '出入库流水与低库存预警' },
  { icon: DataAnalysis, title: '统计报表', desc: '多维图表与数据导出' }
]
const quickAccounts = [
  { label: '系统管理员', username: 'admin' },
  { label: '实验室管理员', username: 'labadmin' },
  { label: '学生借用者', username: 'student' }
]
function switchMode(m) { mode.value = m; auth.setMode(m) }
async function doLogin(username, password) {
  auth.setMode(mode.value)
  const user = await auth.login(username, password)
  ElMessage.success(`欢迎回来，${user.realName}（${mode.value === 'demo' ? '演示模式' : '真实后端模式'}）`)
  router.push(route.query.redirect || '/dashboard')
}
async function onSubmit() {
  await formRef.value.validate()
  loading.value = true
  try { await doLogin(form.username, form.password) }
  catch (e) {
    ElMessage.error(e.message || '登录失败')
    if (mode.value === 'real') ElMessage.warning('真实后端不可用时，可切换到上方“演示模式”继续完整演示')
  } finally { loading.value = false }
}
async function quickLogin(q) {
  quickLoading.value = q.username
  try { await doLogin(q.username, '123456') }
  catch (e) { ElMessage.error(e.message || '登录失败') }
  finally { quickLoading.value = '' }
}
function resetDemo() {
  auth.resetDemoData()
  ElMessage.success('演示数据已重置为初始状态')
}
</script>

<style scoped>
.login-page {
  min-height: 100vh; position: relative; overflow: hidden;
  background: linear-gradient(135deg, #0f172a 0%, #1e1b4b 45%, #0e3a5d 100%);
  display: flex; align-items: center; justify-content: center; padding: 32px 20px;
}
.orb { position: absolute; border-radius: 50%; filter: blur(70px); opacity: .55; }
.orb1 { width: 420px; height: 420px; background: #7c3aed; top: -120px; left: -80px; }
.orb2 { width: 360px; height: 360px; background: #06b6d4; bottom: -100px; right: 10%; }
.orb3 { width: 240px; height: 240px; background: #4f46e5; top: 40%; left: 45%; }
.login-wrap { position: relative; z-index: 1; display: grid; grid-template-columns: 1.1fr .9fr; gap: 48px; max-width: 1120px; width: 100%; align-items: center; }
.intro { color: #fff; }
.brand { display: flex; align-items: center; gap: 12px; font-weight: 700; letter-spacing: 2px; }
.brand-icon { width: 48px; height: 48px; border-radius: 14px; background: var(--gradient); display: flex; align-items: center; justify-content: center; }
.intro h1 { font-size: 52px; line-height: 1.15; margin: 28px 0 18px; font-weight: 900; }
.gradient-text-light { background: linear-gradient(90deg, #a5b4fc, #67e8f9); -webkit-background-clip: text; background-clip: text; color: transparent; }
.intro-desc { color: #cbd5e1; line-height: 1.9; max-width: 520px; }
.features { display: grid; grid-template-columns: repeat(2, 1fr); gap: 14px; margin-top: 28px; max-width: 560px; }
.feature { display: flex; gap: 12px; background: rgba(255,255,255,.07); border: 1px solid rgba(255,255,255,.12); border-radius: 14px; padding: 14px; backdrop-filter: blur(6px); }
.feature-title { font-weight: 700; }
.feature-desc { color: #a5b4fc; font-size: 12px; margin-top: 3px; }
.roles-hint { margin-top: 26px; display: flex; gap: 8px; align-items: center; flex-wrap: wrap; color: #cbd5e1; font-size: 13px; }
.login-card { background: rgba(255,255,255,.97); border-radius: 24px; padding: 34px 34px 26px; box-shadow: 0 30px 80px rgba(0,0,0,.4); }
.login-card h2 { margin: 0; font-size: 26px; }
.mode-switch { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; margin: 18px 0 14px; }
.mode-switch button {
  border: 2px solid #e2e8f0; background: #f8fafc; border-radius: 14px; padding: 12px;
  cursor: pointer; font-weight: 700; font-size: 14px; color: #334155; text-align: left;
  display: flex; flex-direction: column; gap: 4px; transition: all .2s; font-family: inherit;
}
.mode-switch button small { font-weight: 400; color: #94a3b8; font-size: 11px; line-height: 1.5; }
.mode-switch button.active { border-color: var(--primary); background: #eef2ff; color: var(--primary); }
.form { margin-top: 18px; }
.submit { width: 100%; height: 48px; font-size: 16px; letter-spacing: 6px; }
.quick { display: grid; grid-template-columns: repeat(3, 1fr); gap: 10px; }
.quick .el-button { margin: 0; height: auto; padding: 10px 4px; flex-direction: column; }
.quick-user { display: block; font-size: 11px; color: #94a3b8; margin-top: 2px; }
.foot-actions { margin-top: 14px; display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 6px; }
@media (max-width: 900px) {
  .login-wrap { grid-template-columns: 1fr; gap: 28px; }
  .intro h1 { font-size: 36px; }
  .features { display: none; }
}
</style>
