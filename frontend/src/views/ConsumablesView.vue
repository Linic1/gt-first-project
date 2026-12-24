<template>
  <div class="page">
    <div class="page-head">
      <div><h1 class="page-title">耗材管理</h1><div class="page-sub">库存、出入库流水与低库存预警</div></div>
      <el-button v-if="auth.canManage" type="primary" @click="openEdit()"><el-icon><Plus /></el-icon>新增耗材</el-button>
    </div>

    <el-alert v-if="warnings.length" type="error" show-icon :closable="false" class="warn-banner"
      :title="`低库存预警：${warnings.map(w => `${w.name} 仅剩 ${w.stock}${w.unit}（阈值 ${w.warningThreshold}）`).join('；')}，请及时补货。`" />

    <el-card shadow="never">
      <el-tabs v-model="tab">
        <el-tab-pane label="库存台账" name="stock" />
        <el-tab-pane label="出入库流水" name="flows" />
      </el-tabs>

      <template v-if="tab === 'stock'">
        <div class="toolbar">
          <el-input v-model="query.keyword" placeholder="搜索耗材名称 / 规格" clearable style="width:250px" @keyup.enter="search" @clear="search">
            <template #prefix><el-icon><Search /></el-icon></template>
          </el-input>
          <el-select v-model="query.labId" placeholder="所属实验室" clearable style="width:190px" @change="search">
            <el-option v-for="l in labs" :key="l.id" :label="l.name" :value="l.id" />
          </el-select>
          <el-button type="primary" @click="search">查询</el-button>
          <div class="spacer" /><el-tag type="info" round>共 {{ total }} 种</el-tag>
        </div>
        <div class="table-wrap" style="margin-top:14px">
          <el-table v-loading="loading" :data="rows" stripe :row-class-name="({ row }) => row.stock <= row.warningThreshold ? 'overdue-row' : ''">
            <el-table-column prop="name" label="耗材名称" min-width="150" />
            <el-table-column prop="spec" label="规格" min-width="150" />
            <el-table-column prop="labName" label="所属实验室" min-width="150" />
            <el-table-column label="当前库存" width="170">
              <template #default="{ row }">
                <b :class="{ 'low-text': row.stock <= row.warningThreshold }">{{ row.stock }} {{ row.unit }}</b>
                <el-tag v-if="row.stock <= row.warningThreshold" type="danger" size="small" round style="margin-left:8px">低库存</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="预警阈值" width="110"><template #default="{ row }">{{ row.warningThreshold }} {{ row.unit }}</template></el-table-column>
            <el-table-column v-if="auth.canManage" label="操作" width="300" fixed="right">
              <template #default="{ row }">
                <el-button text type="success" @click="openFlow(row, 'in')">入库</el-button>
                <el-button text type="warning" @click="openFlow(row, 'out')">领用出库</el-button>
                <el-button text type="primary" @click="openEdit(row)">编辑</el-button>
                <el-button text type="danger" @click="remove(row)">删除</el-button>
              </template>
            </el-table-column>
            <template #empty><el-empty description="暂无耗材" /></template>
          </el-table>
        </div>
        <div class="pager">
          <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
            layout="total, sizes, prev, pager, next" :page-sizes="[10, 20, 50]" @change="load" />
        </div>
      </template>

      <template v-else>
        <div class="toolbar">
          <el-input v-model="flowQuery.keyword" placeholder="搜索耗材名称" clearable style="width:220px" @keyup.enter="loadFlows" @clear="loadFlows" />
          <el-select v-model="flowQuery.type" placeholder="流水类型" clearable style="width:140px" @change="loadFlows">
            <el-option label="入库" value="IN" /><el-option label="出库" value="OUT" />
          </el-select>
          <el-button type="primary" @click="loadFlows">查询</el-button>
        </div>
        <div class="table-wrap" style="margin-top:14px">
          <el-table v-loading="flowLoading" :data="flows" stripe>
            <el-table-column prop="consumableName" label="耗材" min-width="150" />
            <el-table-column label="类型" width="100">
              <template #default="{ row }"><el-tag :type="row.type === 'IN' ? 'success' : 'warning'" round>{{ row.type === 'IN' ? '入库' : '出库' }}</el-tag></template>
            </el-table-column>
            <el-table-column label="数量" width="100"><template #default="{ row }">{{ row.type === 'IN' ? '+' : '-' }}{{ row.quantity }}</template></el-table-column>
            <el-table-column label="库存变化" width="150"><template #default="{ row }">{{ row.beforeStock }} → {{ row.afterStock }}</template></el-table-column>
            <el-table-column prop="operatorName" label="操作人" width="120" />
            <el-table-column prop="remark" label="备注" min-width="180" show-overflow-tooltip />
            <el-table-column label="时间" width="160"><template #default="{ row }">{{ fmtDate(row.createdAt) }}</template></el-table-column>
            <template #empty><el-empty description="暂无流水记录" /></template>
          </el-table>
        </div>
        <div class="pager">
          <el-pagination v-model:current-page="flowQuery.page" v-model:page-size="flowQuery.size" :total="flowTotal"
            layout="total, prev, pager, next" @change="loadFlows" />
        </div>
      </template>
    </el-card>

    <el-dialog v-model="editVisible" :title="form.id ? '编辑耗材' : '新增耗材'" width="540px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="96px">
        <el-form-item label="名称" prop="name"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="规格"><el-input v-model="form.spec" placeholder="如 20cm 母对母" /></el-form-item>
        <el-row :gutter="14">
          <el-col :span="12"><el-form-item label="单位"><el-input v-model="form.unit" placeholder="包/盒/卷…" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="实验室" prop="labId">
            <el-select v-model="form.labId" style="width:100%"><el-option v-for="l in labs" :key="l.id" :label="l.name" :value="l.id" /></el-select>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="库存"><el-input-number v-model="form.stock" :min="0" style="width:100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="预警阈值"><el-input-number v-model="form.warningThreshold" :min="0" style="width:100%" /></el-form-item></el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="flowVisible" :title="flowType === 'in' ? '耗材入库' : '领用出库'" width="460px" destroy-on-close>
      <el-alert :type="flowType === 'in' ? 'success' : 'warning'" :closable="false" show-icon class="mb"
        :title="`${flowRow?.name}（${flowRow?.spec}）当前库存 ${flowRow?.stock} ${flowRow?.unit}`" />
      <el-form label-width="96px">
        <el-form-item label="数量"><el-input-number v-model="flowForm.quantity" :min="1" style="width:100%" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="flowForm.remark" :placeholder="flowType === 'in' ? '如：学期采购入库' : '如：模电实验领用'" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="flowVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitFlow">确认{{ flowType === 'in' ? '入库' : '出库' }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import { api } from '../api'
import { useAuthStore } from '../stores/auth'
import { fmtDate } from '../utils/constants'

const auth = useAuthStore()
const tab = ref('stock')
const loading = ref(false)
const flowLoading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const flows = ref([])
const flowTotal = ref(0)
const labs = ref([])
const warnings = ref([])
const query = reactive({ page: 1, size: 10, keyword: '', labId: null })
const flowQuery = reactive({ page: 1, size: 10, keyword: '', type: '' })
const editVisible = ref(false)
const flowVisible = ref(false)
const flowRow = ref(null)
const flowType = ref('in')
const flowForm = reactive({ quantity: 1, remark: '' })
const formRef = ref()
const form = reactive({})
const rules = {
  name: [{ required: true, message: '请输入耗材名称', trigger: 'blur' }],
  labId: [{ required: true, message: '请选择实验室', trigger: 'change' }]
}
async function load() {
  loading.value = true
  try {
    const [res, warn] = await Promise.all([
      api.consumables({ ...query, labId: query.labId || undefined }),
      api.consumableWarnings().catch(() => [])
    ])
    rows.value = res.records || res || []; total.value = res.total ?? rows.value.length
    warnings.value = warn || []
  } catch { rows.value = [] } finally { loading.value = false }
}
async function loadFlows() {
  flowLoading.value = true
  try {
    const res = await api.consumableFlows({ ...flowQuery, type: flowQuery.type || undefined })
    flows.value = res.records || []; flowTotal.value = res.total || 0
  } catch { flows.value = [] } finally { flowLoading.value = false }
}
function search() { query.page = 1; load() }
function openEdit(row) {
  Object.assign(form, row ? { ...row } : { id: null, name: '', spec: '', unit: '个', labId: labs.value[0]?.id, stock: 0, warningThreshold: 5 })
  editVisible.value = true
}
async function save() {
  await formRef.value.validate()
  saving.value = true
  try {
    if (form.id) await api.consumableUpdate(form.id, form)
    else await api.consumableCreate(form)
    ElMessage.success('保存成功'); editVisible.value = false; load()
  } catch (e) { ElMessage.error(e.message) } finally { saving.value = false }
}
async function remove(row) {
  await ElMessageBox.confirm(`确定删除耗材「${row.name}」吗？`, '删除确认', { type: 'warning' })
  try { await api.consumableDelete(row.id); ElMessage.success('已删除'); load() }
  catch (e) { ElMessage.error(e.message) }
}
function openFlow(row, type) {
  flowRow.value = row; flowType.value = type
  flowForm.quantity = 1; flowForm.remark = ''
  flowVisible.value = true
}
async function submitFlow() {
  saving.value = true
  try {
    const c = await api.consumableFlow(flowRow.value.id, flowType.value, { ...flowForm })
    ElMessage.success(`${flowType.value === 'in' ? '入库' : '出库'}成功，当前库存 ${c.stock} ${c.unit}`)
    flowVisible.value = false; load(); loadFlows()
  } catch (e) { ElMessage.error(e.message) } finally { saving.value = false }
}
onMounted(async () => {
  const res = await api.laboratories({}).catch(() => [])
  labs.value = Array.isArray(res) ? res : (res.records || [])
  load(); loadFlows()
})
</script>

<style scoped>
.warn-banner { border-radius: 14px; }
.low-text { color: #dc2626; }
.mb { margin-bottom: 16px; }
</style>
