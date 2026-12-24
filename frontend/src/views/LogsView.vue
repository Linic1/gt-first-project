<template>
  <div class="page">
    <div class="page-head">
      <div><h1 class="page-title">操作日志</h1><div class="page-sub">全部关键操作审计记录{{ auth.isDemo ? '（演示模式下本地记录）' : '' }}</div></div>
    </div>
    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="query.keyword" placeholder="搜索操作人 / 动作 / 详情" clearable style="width:270px" @keyup.enter="search" @clear="search">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-select v-model="query.module" placeholder="所属模块" clearable style="width:170px" @change="search">
          <el-option v-for="m in modules" :key="m" :label="m" :value="m" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <div class="spacer" /><el-tag type="info" round>共 {{ total }} 条</el-tag>
      </div>
      <div class="table-wrap" style="margin-top:14px">
        <el-table v-loading="loading" :data="rows" stripe>
          <el-table-column label="操作时间" width="170"><template #default="{ row }">{{ fmtDate(row.createdAt) }}</template></el-table-column>
          <el-table-column prop="operatorName" label="操作人" width="140" />
          <el-table-column label="模块" width="140"><template #default="{ row }"><el-tag type="primary" round>{{ row.module }}</el-tag></template></el-table-column>
          <el-table-column prop="action" label="动作" width="160" />
          <el-table-column prop="detail" label="详情" min-width="280" show-overflow-tooltip />
          <el-table-column prop="ip" label="IP" width="150" />
          <template #empty><el-empty description="暂无日志" /></template>
        </el-table>
      </div>
      <div class="pager">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
          layout="total, sizes, prev, pager, next" :page-sizes="[10, 20, 50]" @change="load" />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { Search } from '@element-plus/icons-vue'
import { api } from '../api'
import { useAuthStore } from '../stores/auth'
import { fmtDate } from '../utils/constants'

const auth = useAuthStore()
const loading = ref(false)
const rows = ref([])
const total = ref(0)
const modules = ['借用管理', '设备台账', '实验室管理', '维修管理', '耗材管理', '公告管理', '用户管理', '系统设置', '个人中心', '系统']
const query = reactive({ page: 1, size: 10, keyword: '', module: '' })
async function load() {
  loading.value = true
  try {
    const res = await api.logsPage({ ...query, module: query.module || undefined })
    rows.value = res.records || []; total.value = res.total || 0
  } catch { rows.value = [] } finally { loading.value = false }
}
function search() { query.page = 1; load() }
onMounted(load)
</script>
