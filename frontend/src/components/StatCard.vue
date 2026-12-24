<template>
  <el-card shadow="hover" class="stat-card" :body-style="{ padding: '20px' }">
    <div class="row">
      <div class="icon" :style="{ background: gradient }"><el-icon :size="22"><component :is="icon" /></el-icon></div>
      <div class="meta">
        <div class="label">{{ label }}</div>
        <div class="value">{{ value }}<span v-if="unit" class="unit">{{ unit }}</span></div>
      </div>
    </div>
    <div v-if="trend !== undefined && trend !== null" class="trend">
      <span :class="trend >= 0 ? 'up' : 'down'">{{ trend >= 0 ? '▲' : '▼' }} {{ Math.abs(trend) }}%</span>
      <span class="muted"> 较上周</span>
    </div>
    <div v-else-if="hint" class="trend muted">{{ hint }}</div>
  </el-card>
</template>
<script setup>
defineProps({
  label: String, value: [String, Number], unit: String, hint: String,
  trend: { type: Number, default: null },
  icon: { type: Object, required: true },
  gradient: { type: String, default: 'linear-gradient(135deg,#4f46e5,#06b6d4)' }
})
</script>
<style scoped>
.row { display: flex; align-items: center; gap: 14px; }
.icon { width: 52px; height: 52px; border-radius: 14px; color: #fff; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.label { color: #64748b; font-size: 13px; }
.value { font-size: 28px; font-weight: 800; line-height: 1.2; }
.unit { font-size: 13px; color: #94a3b8; margin-left: 4px; font-weight: 500; }
.trend { margin-top: 10px; font-size: 12px; }
.up { color: #16a34a; font-weight: 700; }
.down { color: #dc2626; font-weight: 700; }
</style>
