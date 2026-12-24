<template>
  <div class="page">
    <div class="page-head">
      <div><h1 class="page-title">统计报表</h1><div class="page-sub">多维统计与数据导出（CSV，Excel 可直接打开）</div></div>
      <div class="toolbar">
        <el-button type="primary" :loading="exporting === 'equipment'" @click="exportData('equipment')"><el-icon><Download /></el-icon>导出设备台账</el-button>
        <el-button :loading="exporting === 'borrow'" @click="exportData('borrow')"><el-icon><Download /></el-icon>导出借用记录</el-button>
      </div>
    </div>

    <el-skeleton v-if="loading" :rows="6" animated />
    <template v-else>
      <el-row :gutter="16">
        <el-col v-for="c in cards" :key="c.label" :xs="12" :lg="6" class="col-gap"><StatCard v-bind="c" /></el-col>
      </el-row>
      <el-row :gutter="16">
        <el-col :xs="24" :lg="8" class="col-gap">
          <el-card shadow="hover"><template #header><b>设备状态分布</b></template><EChart :option="pieOption(data.equipmentByStatus)" height="300px" /></el-card>
        </el-col>
        <el-col :xs="24" :lg="8" class="col-gap">
          <el-card shadow="hover"><template #header><b>借用状态分布</b></template><EChart :option="barOption(data.borrowByStatus)" height="300px" /></el-card>
        </el-col>
        <el-col :xs="24" :lg="8" class="col-gap">
          <el-card shadow="hover"><template #header><b>设备分类构成</b></template><EChart :option="pieOption(data.equipmentByCategory)" height="300px" /></el-card>
        </el-col>
      </el-row>
      <el-row :gutter="16">
        <el-col :xs="24" :lg="12" class="col-gap">
          <el-card shadow="hover"><template #header><b>各实验室设备与借用</b></template><EChart :option="labOption" height="320px" /></el-card>
        </el-col>
        <el-col :xs="24" :lg="12" class="col-gap">
          <el-card shadow="hover"><template #header><b>维修工单状态</b></template><EChart :option="barOption(data.repairByStatus)" height="320px" /></el-card>
        </el-col>
      </el-row>
      <el-alert type="info" :closable="false" show-icon
        :title="auth.isDemo ? '演示模式：导出为前端生成的 CSV 文件（UTF-8 BOM）。真实后端模式下将调用 /api/stats/export/* 下载后端文件。' : '真实后端模式：导出调用 /api/stats/export/equipment 与 /api/stats/export/borrow。'" />
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Box, DataAnalysis, Download, Monitor, Switch, Tools } from '@element-plus/icons-vue'
import { api, isDemo, realApi } from '../api'
import { useAuthStore } from '../stores/auth'
import EChart from '../components/EChart.vue'
import StatCard from '../components/StatCard.vue'
import { BORROW_STATUS, EQUIPMENT_STATUS, fmtDate, fmtMoney } from '../utils/constants'
import { downloadBlob, exportCsv } from '../utils/export'

const auth = useAuthStore()
const loading = ref(true)
const exporting = ref('')
const data = ref({ equipmentByStatus: [], borrowByStatus: [], repairByStatus: [], equipmentByCategory: [], byLab: [] })
const palette = ['#4f46e5', '#06b6d4', '#22c55e', '#f59e0b', '#ef4444', '#db2777', '#64748b', '#f97316']
const cards = computed(() => [
  { label: '设备资产总值', value: fmtMoney(data.value.totalValue || 0), icon: Monitor, gradient: 'linear-gradient(135deg,#4f46e5,#7c3aed)' },
  { label: '累计借用', value: data.value.borrowTotal ?? '-', unit: '次', icon: Switch, gradient: 'linear-gradient(135deg,#0284c7,#06b6d4)', hint: `已归还 ${data.value.returnedTotal ?? 0} 次` },
  { label: '逾期记录', value: data.value.overdueTotal ?? '-', unit: '条', icon: DataAnalysis, gradient: 'linear-gradient(135deg,#dc2626,#f97316)' },
  { label: '维修工单', value: data.value.repairTotal ?? '-', unit: '单', icon: Tools, gradient: 'linear-gradient(135deg,#059669,#22c55e)', hint: `耗材 ${data.value.consumableTotal ?? 0} 种 · 低库存 ${data.value.lowStock ?? 0} 种` }
])
function pieOption(list) {
  return {
    tooltip: { trigger: 'item', formatter: '{b}：{c}（{d}%）' },
    legend: { bottom: 0, type: 'scroll' },
    series: [{
      type: 'pie', radius: ['42%', '68%'], center: ['50%', '44%'],
      itemStyle: { borderRadius: 8, borderColor: '#fff', borderWidth: 3 },
      data: (list || []).filter(x => x.value > 0).map((x, i) => ({ name: x.name, value: x.value, itemStyle: { color: x.color || palette[i % palette.length] } }))
    }]
  }
}
function barOption(list) {
  const items = (list || []).filter(x => x.value > 0)
  return {
    tooltip: { trigger: 'axis' },
    grid: { left: 36, right: 16, top: 24, bottom: 56 },
    xAxis: { type: 'category', data: items.map(x => x.name), axisLabel: { rotate: 32, interval: 0 } },
    yAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#f1f5f9' } } },
    series: [{
      type: 'bar', data: items.map((x, i) => ({ value: x.value, itemStyle: { color: x.color || palette[i % palette.length], borderRadius: [6, 6, 0, 0] } })),
      barWidth: 26, label: { show: true, position: 'top' }
    }]
  }
}
const labOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  legend: { data: ['设备数', '借用次数'], top: 0 },
  grid: { left: 40, right: 20, top: 40, bottom: 56 },
  xAxis: { type: 'category', data: data.value.byLab.map(l => l.name), axisLabel: { rotate: 24, interval: 0 } },
  yAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#f1f5f9' } } },
  series: [
    { name: '设备数', type: 'bar', data: data.value.byLab.map(l => l.value), itemStyle: { color: '#4f46e5', borderRadius: [6, 6, 0, 0] } },
    { name: '借用次数', type: 'bar', data: data.value.byLab.map(l => l.borrowed), itemStyle: { color: '#06b6d4', borderRadius: [6, 6, 0, 0] } }
  ]
}))
async function exportData(kind) {
  exporting.value = kind
  try {
    if (!isDemo()) {
      const blob = kind === 'equipment' ? await realApi.exportEquipmentBlob() : await realApi.exportBorrowBlob()
      downloadBlob(kind === 'equipment' ? '设备台账.csv' : '借用记录.csv', blob)
    } else if (kind === 'equipment') {
      const list = await api.exportEquipment()
      exportCsv('设备台账.csv',
        ['设备编号', '设备名称', '分类', '品牌', '型号', '所属实验室', '购置日期', '原值', '状态'],
        list.map(e => [e.code, e.name, e.category, e.brand, e.model, e.labName, e.purchaseDate, e.originalValue, EQUIPMENT_STATUS[e.status]?.label || e.status]))
    } else {
      const list = await api.exportBorrow()
      exportCsv('借用记录.csv',
        ['设备编号', '设备名称', '实验室', '借用人', '申请时间', '应还时间', '实际归还', '用途', '状态'],
        list.map(b => [b.equipmentCode, b.equipmentName, b.labName, b.borrowerName, fmtDate(b.applyAt), fmtDate(b.expectedReturnAt), fmtDate(b.actualReturnAt), b.purpose, BORROW_STATUS[b.status]?.label || b.status]))
    }
    ElMessage.success('导出成功')
  } catch (e) { ElMessage.error(e.message || '导出失败') } finally { exporting.value = '' }
}
onMounted(async () => {
  try { data.value = await api.statsOverview() } catch { /* 已提示 */ } finally { loading.value = false }
})
</script>

<style scoped>.col-gap { margin-bottom: 16px; }</style>
