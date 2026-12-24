<template>
  <el-container class="layout">
    <el-aside width="210px">
      <div class="logo">实验室设备管理</div>
      <el-menu default-active="dashboard" router>
        <el-menu-item index="/dashboard">仪表盘</el-menu-item>
        <el-menu-item index="/equipments" disabled>设备台账（待开发）</el-menu-item>
        <el-menu-item index="/borrows" disabled>借用审批（待开发）</el-menu-item>
        <el-menu-item index="/repairs" disabled>维修报废（待开发）</el-menu-item>
        <el-menu-item index="/consumables" disabled>耗材管理（待开发）</el-menu-item>
        <el-menu-item index="/statistics" disabled>统计报表（待开发）</el-menu-item>
        <el-menu-item index="/system" disabled>系统管理（待开发）</el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="header">
        <span>仪表盘</span>
        <el-button text @click="$router.push('/login')">退出登录</el-button>
      </el-header>
      <el-main>
        <el-row :gutter="16">
          <el-col :span="6" v-for="card in cards" :key="card.label">
            <el-card shadow="hover">
              <div class="card-label">{{ card.label }}</div>
              <div class="card-value">{{ card.value }}</div>
            </el-card>
          </el-col>
        </el-row>
        <el-alert class="notice" type="info" :closable="false"
          title="项目骨架阶段：统计数据将从真实业务记录计算生成（设备使用率、借用排行、逾期提醒等），当前为占位展示。" />
        <el-card class="health">
          <template #header>后端连通性</template>
          <el-button @click="checkHealth">检查 /api/health</el-button>
          <span class="health-result">{{ healthResult }}</span>
        </el-card>
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { ref } from 'vue'
import { health } from '../api/equipment'

const cards = [
  { label: '设备总数', value: '-' },
  { label: '当前可借', value: '-' },
  { label: '借出中', value: '-' },
  { label: '逾期未还', value: '-' }
]
const healthResult = ref('未检查')

async function checkHealth() {
  try {
    const data = await health()
    healthResult.value = `后端正常：${data.service} / ${data.status}`
  } catch {
    healthResult.value = '后端未启动或接口不可达'
  }
}
</script>

<style scoped>
.layout { min-height: 100vh; }
.logo { padding: 18px; font-weight: 600; text-align: center; }
.header {
  display: flex; align-items: center; justify-content: space-between;
  background: #fff; border-bottom: 1px solid #ebeef5;
}
.card-label { color: #909399; font-size: 13px; }
.card-value { font-size: 28px; font-weight: 600; margin-top: 8px; }
.notice { margin-top: 16px; }
.health { margin-top: 16px; }
.health-result { margin-left: 12px; color: #606266; }
</style>
