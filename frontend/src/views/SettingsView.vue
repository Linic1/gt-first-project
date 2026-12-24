<template>
  <div class="page">
    <div class="page-head">
      <div><h1 class="page-title">系统设置</h1><div class="page-sub">仅系统管理员可见{{ auth.isDemo ? ' · 演示模式下保存在浏览器本地' : '' }}</div></div>
    </div>
    <el-row :gutter="16">
      <el-col :xs="24" :lg="14" class="col-gap">
        <el-card shadow="never">
          <template #header><b>基础与借用规则</b></template>
          <el-skeleton v-if="loading" :rows="6" animated />
          <el-form v-else ref="formRef" :model="form" :rules="rules" label-width="150px">
            <el-form-item label="系统名称" prop="systemName"><el-input v-model="form.systemName" /></el-form-item>
            <el-form-item label="学校名称"><el-input v-model="form.schoolName" /></el-form-item>
            <el-form-item label="借用天数上限">
              <el-input-number v-model="form.maxBorrowDays" :min="1" :max="90" /> <span class="muted hint">单次借用最长天数</span>
            </el-form-item>
            <el-form-item label="续借次数上限">
              <el-input-number v-model="form.maxRenewCount" :min="0" :max="10" /> <span class="muted hint">每条借用记录最多续借次数（演示状态机已生效）</span>
            </el-form-item>
            <el-form-item label="逾期提前提醒">
              <el-input-number v-model="form.overdueRemindDays" :min="0" :max="30" /> <span class="muted hint">应还前多少天开始提醒</span>
            </el-form-item>
            <el-form-item label="低库存预警">
              <el-switch v-model="form.warningEnabled" active-text="开启" inactive-text="关闭" />
              <span class="muted hint">关闭后耗材页不再显示预警横幅（演示模式已生效）</span>
            </el-form-item>
            <el-form-item label="借用人可报修">
              <el-switch v-model="form.allowBorrowerRepair" active-text="允许" inactive-text="不允许" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="saving" @click="save">保存设置</el-button>
              <el-button @click="load">重置表单</el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="10" class="col-gap">
        <el-card shadow="hover">
          <template #header><b>运行模式</b></template>
          <el-descriptions :column="1" border>
            <el-descriptions-item label="当前模式">
              <el-tag :type="auth.isDemo ? 'warning' : 'success'" round>{{ auth.isDemo ? '演示模式（本地数据）' : '真实后端模式（/api）' }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="说明">
              {{ auth.isDemo ? '数据保存在浏览器 localStorage，可一键重置；不代表已连接真实后端。' : '请求经 Vite 代理转发到 Spring Boot（8080）。' }}
            </el-descriptions-item>
          </el-descriptions>
          <div class="mode-actions">
            <el-button v-if="auth.isDemo" type="warning" @click="resetDemo">重置演示数据</el-button>
            <el-button @click="switchMode">{{ auth.isDemo ? '切换到真实后端模式' : '切换到演示模式' }}</el-button>
          </div>
        </el-card>
        <el-card shadow="hover" style="margin-top:16px">
          <template #header><b>关于系统</b></template>
          <el-descriptions :column="1">
            <el-descriptions-item label="课题">基于 SpringBoot+Vue 的实验室设备管理系统</el-descriptions-item>
            <el-descriptions-item label="学校">云南工商学院</el-descriptions-item>
            <el-descriptions-item label="技术栈">Vue 3 · Element Plus · Pinia · ECharts · Vite 6 / Spring Boot · MyBatis-Plus · MySQL</el-descriptions-item>
            <el-descriptions-item label="演示账号">admin / labadmin / student（密码 123456）</el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { api } from '../api'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const router = useRouter()
const loading = ref(true)
const saving = ref(false)
const formRef = ref()
const form = reactive({ systemName: '', schoolName: '', maxBorrowDays: 14, maxRenewCount: 2, overdueRemindDays: 2, warningEnabled: true, allowBorrowerRepair: true })
const rules = { systemName: [{ required: true, message: '请输入系统名称', trigger: 'blur' }] }
async function load() {
  loading.value = true
  try { Object.assign(form, await api.settings()) } catch { /* 已提示 */ } finally { loading.value = false }
}
async function save() {
  await formRef.value.validate()
  saving.value = true
  try {
    await api.settingsUpdate({ ...form })
    ElMessage.success(auth.isDemo ? '设置已保存到本地（演示模式）' : '设置已保存')
  } catch (e) { ElMessage.error(e.message) } finally { saving.value = false }
}
async function resetDemo() {
  await ElMessageBox.confirm('恢复全部演示数据到初始状态？', '重置演示数据', { type: 'warning' })
  auth.resetDemoData()
  ElMessage.success('演示数据已重置')
  router.go(0)
}
async function switchMode() {
  await ElMessageBox.confirm('切换模式后需重新登录，确定继续？', '切换模式', { type: 'warning' })
  auth.setMode(auth.isDemo ? 'real' : 'demo')
  await auth.logout()
  router.push('/login')
}
onMounted(load)
</script>

<style scoped>
.col-gap { margin-bottom: 16px; }
.hint { margin-left: 12px; }
.mode-actions { margin-top: 16px; display: flex; gap: 10px; flex-wrap: wrap; }
</style>
