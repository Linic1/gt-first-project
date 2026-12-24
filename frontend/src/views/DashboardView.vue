<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="page-title">{{ greeting }}，{{ auth.user?.realName }} <span class="gradient-text">· {{ auth.user?.roleName }}</span></h1>
        <div class="page-sub">{{ todayText }} · {{ auth.isDemo ? '演示模式数据（本地）' : '真实后端数据' }} · 设备利用率 {{ stats.utilization || 0 }}%</div>
      </div>
      <el-button type="primary" @click="load"><el-icon><Refresh /></el-icon>刷新数据</el-button>
    </div>

    <el-skeleton v-if="loading" :rows="6" animated />
    <template v-else>
      <el-row :gutter="16">
        <el-col :xs="12" :sm="12" :lg="6" v-for="c in cards" :key="c.label" class="col-gap">
          <StatCard v-bind="c" />
        </el-col>
      </el-row>

      <el-row :gutter="16">
        <el-col :xs="24" :lg="16" class="col-gap">
          <el-card shadow="hover">
            <template #header><div class="card-head"><span>近 14 天借用趋势</span><el-tag type="primary" round>申请 / 归还</el-tag></div></template>
            <EChart :option="trendOption" height="320px" />
          </el-card>
        </el-col>
        <el-col :xs="24" :lg="8" class="col-gap">
          <el-card shadow="hover">
            <template #header><div class="card-head"><span>设备状态分布</span></div></template>
            <EChart :option="pieOption" height="320px" />
          </el-card>
        </el-col>
      </el-row>

      <el-row :gutter="16">
        <el-col :xs="24" :lg="8" class="col-gap">
          <el-card shadow="hover">
            <template #header><div class="card-head"><span>实验室利用率</span></div></template>
            <EChart :option="labOption" height="280px" />
          </el-card>
        </el-col>
        <el-col :xs="24" :lg="8" class="col-gap">
          <el-card shadow="hover">
            <template #header><div class="card-head"><span>热门设备排行</span><el-button text type="primary" @click="$router.push('/equipment')">设备台账</el-button></div></template>
            <el-empty v-if="!charts.hot?.length" description="暂无借用数据" :image-size="70" />
            <div v-for="(h, i) in charts.hot" :key="h.name" class="rank-row">
              <span class="rank" :class="{ top: i < 3 }">{{ i + 1 }}</span>
              <span class="rank-name">{{ h.name }}</span>
              <el-progress :percentage="hotPercent(h.value)" :stroke-width="8" class="rank-bar" />
              <span class="rank-val">{{ h.value }} 次</span>
            </div>
          </el-card>
        </el-col>
        <el-col :xs="24" :lg="8" class="col-gap">
          <el-card shadow="hover">
            <template #header><div class="card-head"><span>待办事项</span><el-badge :value="todos.length || undefined" /></div></template>
            <el-empty v-if="!todos.length" description="暂无待办，状态良好" :image-size="70" />
            <div v-for="t in todos" :key="t.key" class="todo-row" @click="$router.push(t.path)">
              <el-icon :color="t.color" :size="18"><component :is="t.icon" /></el-icon>
              <span class="todo-text">{{ t.text }}</span>
              <el-tag :type="t.type" round>{{ t.count }}</el-tag>
            </div>
          </el-card>
        </el-col>
      </el-row>

      <el-row :gutter="16">
        <el-col :xs="24" :lg="12" class="col-gap">
          <el-card shadow="hover">
            <template #header><div class="card-head"><span>最新公告</span><el-button text type="primary" @click="$router.push('/announcements')">全部公告</el-button></div></template>
            <el-empty v-if="!announcements.length" description="暂无公告" :image-size="70" />
            <div v-for="a in announcements.slice(0, 5)" :key="a.id" class="notice-row">
              <el-tag v-if="a.pinned" type="danger" size="small" round>置顶</el-tag>
              <div class="notice-main">
                <div class="notice-title">{{ a.title }}</div>
                <div class="muted notice-content">{{ a.content }}</div>
              </div>
              <span class="muted">{{ fmtDay(a.createdAt) }}</span>
            </div>
          </el-card>
        </el-col>
        <el-col :xs="24" :lg="12" class="col-gap">
          <el-card shadow="hover">
            <template #header><div class="card-head"><span>逾期提醒</span><el-button text type="primary" @click="$router.push('/borrow')">借用管理</el-button></div></template>
            <el-empty v-if="!overdueList.length" description="暂无逾期记录" :image-size="70" />
            <el-alert v-for="b in overdueList" :key="b.id" type="error" :closable="false" show-icon class="overdue-alert"
              :title="`${b.equipmentName}（${b.equipmentCode}）— ${b.borrowerName} 应还 ${fmtDate(b.expectedReturnAt)}，已逾期 ${overdueDays(b)} 天`" />
          </el-card>
        </el-col>
      </el-row>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { AlarmClock, Box, Monitor, Refresh, Switch, Tools, Warning } from '@element-plus/icons-vue'
import { api } from '../api'
import { useAuthStore } from '../stores/auth'
import EChart from '../components/EChart.vue'
import StatCard from '../components/StatCard.vue'
import { fmtDate, fmtDay } from '../utils/constants'

const auth = useAuthStore()
const loading = ref(true)
const stats = ref({})
const charts = ref({ trend: { days: [], counts: [], returns: [] }, statusDist: [], labUsage: [], hot: [] })
const announcements = ref([])
const overdueList = ref([])

const hour = new Date().getHours()
const greeting = hour < 12 ? '上午好' : hour < 18 ? '下午好' : '晚上好'
const todayText = new Date().toLocaleDateString('zh-CN', { year: 'numeric', month: 'long', day: 'numeric', weekday: 'long' })

const trend = computed(() => {
  const { borrowThisWeek: a = 0, borrowLastWeek: b = 0 } = stats.value
  return b === 0 ? (a > 0 ? 100 : 0) : Math.round((a - b) / b * 100)
})
const cards = computed(() => [
  { label: '设备总数', value: stats.value.equipmentTotal ?? '-', icon: Monitor, gradient: 'linear-gradient(135deg,#4f46e5,#7c3aed)', hint: `共 ${stats.value.labTotal ?? '-'} 个实验室` },
  { label: '当前可借', value: stats.value.available ?? '-', icon: Switch, gradient: 'linear-gradient(135deg,#16a34a,#22c55e)', trend: trend.value },
  { label: '借出中', value: stats.value.borrowed ?? '-', icon: AlarmClock, gradient: 'linear-gradient(135deg,#0284c7,#06b6d4)', hint: `待审批 ${stats.value.pendingApproval ?? 0} 条` },
  { label: '逾期未还', value: stats.value.overdue ?? '-', icon: Warning, gradient: 'linear-gradient(135deg,#dc2626,#f97316)', hint: `维修中 ${stats.value.maintenance ?? 0} 台 · 低库存耗材 ${stats.value.lowStock ?? 0} 种` }
])
const todos = computed(() => {
  const list = []
  if (auth.canManage && stats.value.pendingApproval) list.push({ key: 'approve', text: '借用申请待审批', count: stats.value.pendingApproval, path: '/borrow', icon: Switch, color: '#f59e0b', type: 'warning' })
  if (stats.value.overdue) list.push({ key: 'overdue', text: '设备逾期未归还', count: stats.value.overdue, path: '/borrow', icon: Warning, color: '#dc2626', type: 'danger' })
  if (auth.canManage && stats.value.repairPending) list.push({ key: 'repair', text: '维修工单待处理', count: stats.value.repairPending, path: '/repair', icon: Tools, color: '#3b82f6', type: 'primary' })
  if (stats.value.lowStock) list.push({ key: 'stock', text: '耗材低库存预警', count: stats.value.lowStock, path: '/consumables', icon: Box, color: '#f97316', type: 'warning' })
  return list
})
const trendOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  legend: { data: ['借用申请', '归还完成'], top: 0 },
  grid: { left: 36, right: 20, top: 40, bottom: 30 },
  xAxis: { type: 'category', data: charts.value.trend.days, axisLine: { lineStyle: { color: '#cbd5e1' } } },
  yAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#f1f5f9' } } },
  series: [
    { name: '借用申请', type: 'bar', data: charts.value.trend.counts, barWidth: 14, itemStyle: { borderRadius: [6, 6, 0, 0], color: { type: 'linear', x: 0, y: 0, x2: 0, y2: 1, colorStops: [{ offset: 0, color: '#7c3aed' }, { offset: 1, color: '#4f46e5' }] } } },
    { name: '归还完成', type: 'line', smooth: true, data: charts.value.trend.returns, symbolSize: 8, lineStyle: { width: 3, color: '#06b6d4' }, itemStyle: { color: '#06b6d4' }, areaStyle: { color: 'rgba(6,182,212,.12)' } }
  ]
}))
const pieOption = computed(() => ({
  tooltip: { trigger: 'item', formatter: '{b}：{c} 台（{d}%）' },
  legend: { bottom: 0 },
  series: [{
    type: 'pie', radius: ['48%', '72%'], center: ['50%', '44%'],
    itemStyle: { borderRadius: 8, borderColor: '#fff', borderWidth: 3 },
    label: { formatter: '{b} {c}' },
    data: charts.value.statusDist.map(s => ({ name: s.name, value: s.value, itemStyle: { color: s.color } }))
  }]
}))
const labOption = computed(() => ({
  tooltip: { trigger: 'axis', formatter: p => `${p[0].name}<br/>利用率 ${p[0].value}%` },
  grid: { left: 110, right: 40, top: 16, bottom: 24 },
  xAxis: { type: 'value', max: 100, axisLabel: { formatter: '{value}%' }, splitLine: { lineStyle: { color: '#f1f5f9' } } },
  yAxis: { type: 'category', inverse: true, data: charts.value.labUsage.map(l => l.name) },
  series: [{
    type: 'bar', data: charts.value.labUsage.map(l => l.rate), barWidth: 16,
    itemStyle: { borderRadius: [0, 8, 8, 0], color: { type: 'linear', x: 0, y: 0, x2: 1, y2: 0, colorStops: [{ offset: 0, color: '#4f46e5' }, { offset: 1, color: '#06b6d4' }] } },
    label: { show: true, position: 'right', formatter: '{c}%' }
  }]
}))
function hotPercent(v) {
  const max = Math.max(...(charts.value.hot || []).map(h => h.value), 1)
  return Math.round(v / max * 100)
}
function overdueDays(b) { return Math.max(1, Math.ceil((Date.now() - new Date(b.expectedReturnAt)) / 86400000)) }
async function load() {
  loading.value = true
  try {
    const [s, c, ann, borrows] = await Promise.all([
      api.dashboardStats(), api.dashboardCharts(), api.announcements({}),
      auth.canManage ? api.borrowPage({ page: 1, size: 50, status: 'OVERDUE' }) : api.borrowMy({ status: 'OVERDUE' })
    ])
    stats.value = s; charts.value = c
    announcements.value = Array.isArray(ann) ? ann : (ann.records || [])
    overdueList.value = Array.isArray(borrows) ? borrows : (borrows.records || [])
  } catch { /* 错误已由请求层提示 */ } finally { loading.value = false }
}
onMounted(load)
</script>

<style scoped>
.col-gap { margin-bottom: 16px; }
.card-head { display: flex; justify-content: space-between; align-items: center; font-weight: 700; }
.rank-row { display: flex; align-items: center; gap: 12px; padding: 9px 0; border-bottom: 1px dashed #e2e8f0; }
.rank-row:last-child { border-bottom: none; }
.rank { width: 26px; height: 26px; border-radius: 8px; background: #f1f5f9; color: #64748b; display: flex; align-items: center; justify-content: center; font-weight: 800; flex-shrink: 0; }
.rank.top { background: var(--gradient); color: #fff; }
.rank-name { width: 110px; font-weight: 600; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.rank-bar { flex: 1; }
.rank-val { color: #64748b; font-size: 13px; width: 44px; text-align: right; }
.todo-row { display: flex; align-items: center; gap: 12px; padding: 13px 12px; border-radius: 12px; cursor: pointer; background: #f8fafc; margin-bottom: 10px; transition: all .2s; }
.todo-row:hover { background: #eef2ff; transform: translateX(3px); }
.todo-text { flex: 1; font-weight: 600; }
.notice-row { display: flex; gap: 12px; align-items: flex-start; padding: 11px 0; border-bottom: 1px dashed #e2e8f0; }
.notice-row:last-child { border-bottom: none; }
.notice-main { flex: 1; min-width: 0; }
.notice-title { font-weight: 700; }
.notice-content { white-space: nowrap; overflow: hidden; text-overflow: ellipsis; margin-top: 3px; }
.overdue-alert { margin-bottom: 10px; }
</style>
