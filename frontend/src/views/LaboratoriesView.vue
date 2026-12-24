<template>
  <div class="page">
    <div class="page-head">
      <div><h1 class="page-title">实验室管理</h1><div class="page-sub">实验室空间、负责人与设备分布</div></div>
      <el-button v-if="auth.canManage" type="primary" @click="openEdit()"><el-icon><Plus /></el-icon>新增实验室</el-button>
    </div>

    <el-skeleton v-if="loading" :rows="5" animated />
    <template v-else>
      <el-row :gutter="16">
        <el-col v-for="(l, i) in labs" :key="l.id" :xs="24" :sm="12" :lg="6" class="col-gap">
          <el-card shadow="hover" class="lab-card">
            <div class="lab-banner" :style="{ background: gradients[i % gradients.length] }">
              <el-icon :size="30"><OfficeBuilding /></el-icon>
              <div>
                <div class="lab-name">{{ l.name }}</div>
                <div class="lab-loc"><el-icon><Location /></el-icon> {{ l.location }}</div>
              </div>
            </div>
            <div class="lab-body">
              <div class="lab-stats">
                <div><b>{{ l.equipmentCount ?? '-' }}</b><span>设备总数</span></div>
                <div><b class="green">{{ l.availableCount ?? '-' }}</b><span>可借</span></div>
                <div><b class="blue">{{ l.borrowedCount ?? '-' }}</b><span>借出</span></div>
                <div><b>{{ l.capacity ?? '-' }}</b><span>容纳人数</span></div>
              </div>
              <el-progress :percentage="usage(l)" :stroke-width="8" />
              <div class="muted lab-desc">{{ l.description || '暂无描述' }}</div>
              <div class="lab-foot">
                <span class="muted">负责人：{{ l.adminName || '未指定' }}</span>
                <el-button text type="primary" @click="$router.push({ path: '/equipment', query: { labId: l.id } })">查看设备</el-button>
              </div>
            </div>
          </el-card>
        </el-col>
      </el-row>

      <el-card shadow="never">
        <template #header><b>实验室列表</b></template>
        <div class="table-wrap">
          <el-table :data="labs" stripe>
            <el-table-column prop="name" label="实验室名称" min-width="180" />
            <el-table-column prop="location" label="位置" width="150" />
            <el-table-column prop="adminName" label="负责人" width="130" />
            <el-table-column prop="capacity" label="容纳人数" width="110" />
            <el-table-column label="设备数" width="110"><template #default="{ row }"><el-tag type="primary" round>{{ row.equipmentCount ?? '-' }} 台</el-tag></template></el-table-column>
            <el-table-column prop="description" label="描述" min-width="220" show-overflow-tooltip />
            <el-table-column v-if="auth.canManage" label="操作" width="160" fixed="right">
              <template #default="{ row }">
                <el-button text type="primary" @click="openEdit(row)">编辑</el-button>
                <el-button text type="danger" @click="remove(row)">删除</el-button>
              </template>
            </el-table-column>
            <template #empty><el-empty description="暂无实验室" /></template>
          </el-table>
        </div>
      </el-card>
    </template>

    <el-dialog v-model="visible" :title="form.id ? '编辑实验室' : '新增实验室'" width="540px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="96px">
        <el-form-item label="名称" prop="name"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="位置" prop="location"><el-input v-model="form.location" placeholder="如 实验楼 301" /></el-form-item>
        <el-form-item label="负责人">
          <el-select v-model="form.adminId" clearable placeholder="选择实验室管理员" style="width:100%">
            <el-option v-for="u in admins" :key="u.id" :label="`${u.realName}（${u.username}）`" :value="u.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="容纳人数"><el-input-number v-model="form.capacity" :min="0" style="width:100%" /></el-form-item>
        <el-form-item label="描述"><el-input v-model="form.description" type="textarea" :rows="3" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Location, OfficeBuilding, Plus } from '@element-plus/icons-vue'
import { api } from '../api'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const loading = ref(true)
const saving = ref(false)
const labs = ref([])
const admins = ref([])
const visible = ref(false)
const formRef = ref()
const form = reactive({})
const gradients = [
  'linear-gradient(135deg,#4f46e5,#7c3aed)', 'linear-gradient(135deg,#0284c7,#06b6d4)',
  'linear-gradient(135deg,#db2777,#f97316)', 'linear-gradient(135deg,#059669,#22c55e)'
]
const rules = {
  name: [{ required: true, message: '请输入实验室名称', trigger: 'blur' }],
  location: [{ required: true, message: '请输入位置', trigger: 'blur' }]
}
function usage(l) { return l.equipmentCount ? Math.round((l.borrowedCount || 0) / l.equipmentCount * 100) : 0 }
async function load() {
  loading.value = true
  try {
    const res = await api.laboratories({})
    labs.value = Array.isArray(res) ? res : (res.records || [])
  } catch { labs.value = [] } finally { loading.value = false }
}
function openEdit(row) {
  Object.assign(form, row ? { ...row } : { id: null, name: '', location: '', adminId: null, capacity: 40, description: '' })
  visible.value = true
}
async function save() {
  await formRef.value.validate()
  saving.value = true
  try {
    if (form.id) await api.laboratoryUpdate(form.id, form)
    else await api.laboratoryCreate(form)
    ElMessage.success('保存成功'); visible.value = false; load()
  } catch (e) { ElMessage.error(e.message) } finally { saving.value = false }
}
async function remove(row) {
  await ElMessageBox.confirm(`确定删除实验室「${row.name}」吗？`, '删除确认', { type: 'warning' })
  try { await api.laboratoryDelete(row.id); ElMessage.success('已删除'); load() }
  catch (e) { ElMessage.error(e.message) }
}
onMounted(async () => {
  load()
  if (auth.canManage) {
    const res = await api.users({ page: 1, size: 100 }).catch(() => ({ records: [] }))
    admins.value = (res.records || res || []).filter(u => u.roleCode !== 'BORROWER')
  }
})
</script>

<style scoped>
.col-gap { margin-bottom: 16px; }
.lab-card :deep(.el-card__body) { padding: 0; overflow: hidden; }
.lab-banner { color: #fff; padding: 20px; display: flex; gap: 14px; align-items: center; }
.lab-name { font-size: 18px; font-weight: 800; }
.lab-loc { font-size: 13px; opacity: .9; margin-top: 4px; display: flex; align-items: center; gap: 4px; }
.lab-body { padding: 18px 20px; }
.lab-stats { display: grid; grid-template-columns: repeat(4, 1fr); text-align: center; margin-bottom: 14px; }
.lab-stats b { display: block; font-size: 22px; }
.lab-stats span { font-size: 12px; color: #94a3b8; }
.green { color: #16a34a; } .blue { color: #0284c7; }
.lab-desc { margin: 12px 0; min-height: 20px; }
.lab-foot { display: flex; justify-content: space-between; align-items: center; }
</style>
