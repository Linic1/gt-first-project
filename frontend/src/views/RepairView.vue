<template>
  <div class="page">
    <div class="page-head">
      <div><h1 class="page-title">维修工单</h1><div class="page-sub">报修 → 派单 → 维修 → 完成 / 报废审批</div></div>
      <el-button type="primary" @click="repairRef.open()"><el-icon><Plus /></el-icon>提交报修</el-button>
    </div>

    <el-row :gutter="16">
      <el-col v-for="c in cards" :key="c.label" :xs="12" :lg="6" class="col-gap"><StatCard v-bind="c" /></el-col>
    </el-row>

    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="query.keyword" placeholder="搜索设备 / 报修人" clearable style="width:240px" @keyup.enter="search" @clear="search">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-select v-model="query.status" placeholder="工单状态" clearable style="width:170px" @change="search">
          <el-option v-for="(v, k) in REPAIR_STATUS" :key="k" :label="v.label" :value="k" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <div class="spacer" /><el-tag type="info" round>共 {{ total }} 条</el-tag>
      </div>
      <div class="table-wrap" style="margin-top:14px">
        <el-table v-loading="loading" :data="rows" stripe>
          <el-table-column label="设备" min-width="190">
            <template #default="{ row }">
              <div class="bold">{{ row.equipmentName }}</div>
              <div class="muted">{{ row.equipmentCode }} · {{ row.labName }}</div>
            </template>
          </el-table-column>
          <el-table-column prop="faultDescription" label="故障描述" min-width="220" show-overflow-tooltip />
          <el-table-column prop="reporterName" label="报修人" width="110" />
          <el-table-column label="维修人" width="110"><template #default="{ row }">{{ row.assigneeName || '待派单' }}</template></el-table-column>
          <el-table-column label="报修时间" width="150"><template #default="{ row }">{{ fmtDate(row.createdAt) }}</template></el-table-column>
          <el-table-column label="状态" width="140"><template #default="{ row }"><StatusTag :map="REPAIR_STATUS" :code="row.status" /></template></el-table-column>
          <el-table-column label="操作" width="330" fixed="right">
            <template #default="{ row }">
              <template v-if="auth.canManage">
                <el-button v-if="['PENDING', 'PROCESSING'].includes(row.status)" text type="primary" @click="openAssign(row)">派单</el-button>
                <el-button v-if="['PENDING', 'PROCESSING'].includes(row.status)" text type="success" @click="finish(row)">完成维修</el-button>
                <el-button v-if="['PENDING', 'PROCESSING'].includes(row.status)" text type="danger" @click="act(row, 'scrap-apply', '提交报废申请？需系统管理员审批。')">报废申请</el-button>
                <el-button v-if="row.status === 'SCRAP_PENDING' && auth.isAdmin" text type="danger" @click="act(row, 'scrap-approve', '审批通过报废？设备将变为已报废。')">报废审批通过</el-button>
                <el-button v-if="row.status === 'SCRAP_PENDING' && auth.isAdmin" text @click="act(row, 'scrap-reject', '驳回报废申请，工单回到维修中？')">驳回</el-button>
                <el-tag v-if="row.status === 'SCRAP_PENDING' && !auth.isAdmin" type="warning" size="small" round>待系统管理员审批</el-tag>
              </template>
              <el-button text @click="detail = row; detailVisible = true">详情</el-button>
            </template>
          </el-table-column>
          <template #empty><el-empty description="暂无维修工单" /></template>
        </el-table>
      </div>
      <div class="pager">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
          layout="total, sizes, prev, pager, next" :page-sizes="[10, 20, 50]" @change="load" />
      </div>
    </el-card>

    <el-dialog v-model="assignVisible" title="维修派单" width="460px" destroy-on-close>
      <el-form label-width="96px">
        <el-form-item label="设备">{{ assignRow?.equipmentName }}（{{ assignRow?.equipmentCode }}）</el-form-item>
        <el-form-item label="维修人员">
          <el-select v-model="assigneeId" placeholder="选择实验室管理员" style="width:100%">
            <el-option v-for="u in admins" :key="u.id" :label="`${u.realName}（${u.roleName}）`" :value="u.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="assignVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitAssign">确认派单</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="detailVisible" title="维修工单详情" size="460px">
      <el-descriptions v-if="detail" :column="1" border>
        <el-descriptions-item label="设备">{{ detail.equipmentName }}（{{ detail.equipmentCode }}）</el-descriptions-item>
        <el-descriptions-item label="实验室">{{ detail.labName }}</el-descriptions-item>
        <el-descriptions-item label="状态"><StatusTag :map="REPAIR_STATUS" :code="detail.status" /></el-descriptions-item>
        <el-descriptions-item label="报修人">{{ detail.reporterName }}</el-descriptions-item>
        <el-descriptions-item label="维修人">{{ detail.assigneeName || '待派单' }}</el-descriptions-item>
        <el-descriptions-item label="故障描述">{{ detail.faultDescription }}</el-descriptions-item>
        <el-descriptions-item label="处理结果">{{ detail.result || '-' }}</el-descriptions-item>
        <el-descriptions-item label="报修时间">{{ fmtDate(detail.createdAt) }}</el-descriptions-item>
        <el-descriptions-item label="完成时间">{{ fmtDate(detail.finishedAt) }}</el-descriptions-item>
      </el-descriptions>
      <el-steps v-if="detail" :active="stepActive(detail.status)" class="steps" align-center>
        <el-step title="报修" /><el-step title="派单维修" /><el-step title="完成/报废" />
      </el-steps>
    </el-drawer>

    <RepairDialog ref="repairRef" @done="load" />
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { CircleCheck, Plus, Search, Tools, Warning } from '@element-plus/icons-vue'
import { api } from '../api'
import { useAuthStore } from '../stores/auth'
import StatusTag from '../components/StatusTag.vue'
import StatCard from '../components/StatCard.vue'
import RepairDialog from '../components/RepairDialog.vue'
import { REPAIR_STATUS, fmtDate } from '../utils/constants'

const auth = useAuthStore()
const loading = ref(false)
const submitting = ref(false)
const rows = ref([])
const total = ref(0)
const allRows = ref([])
const admins = ref([])
const query = reactive({ page: 1, size: 10, keyword: '', status: '' })
const assignVisible = ref(false)
const assignRow = ref(null)
const assigneeId = ref(null)
const detailVisible = ref(false)
const detail = ref(null)
const repairRef = ref()

const cards = computed(() => [
  { label: '待派单', value: allRows.value.filter(r => r.status === 'PENDING').length, icon: Warning, gradient: 'linear-gradient(135deg,#f59e0b,#f97316)' },
  { label: '维修中', value: allRows.value.filter(r => r.status === 'PROCESSING').length, icon: Tools, gradient: 'linear-gradient(135deg,#0284c7,#06b6d4)' },
  { label: '已完成', value: allRows.value.filter(r => r.status === 'FINISHED').length, icon: CircleCheck, gradient: 'linear-gradient(135deg,#16a34a,#22c55e)' },
  { label: '报废待审批', value: allRows.value.filter(r => r.status === 'SCRAP_PENDING').length, icon: Warning, gradient: 'linear-gradient(135deg,#dc2626,#f97316)' }
])
function stepActive(s) { return { PENDING: 1, PROCESSING: 2, SCRAP_PENDING: 2, FINISHED: 3, SCRAPPED: 3 }[s] ?? 0 }
async function load() {
  loading.value = true
  try {
    const [res, all] = await Promise.all([
      api.repairPage({ ...query, status: query.status || undefined }),
      api.repairPage({ page: 1, size: 500 })
    ])
    rows.value = res.records || []; total.value = res.total || 0
    allRows.value = all.records || []
  } catch { rows.value = [] } finally { loading.value = false }
}
function search() { query.page = 1; load() }
async function act(row, action, text) {
  await ElMessageBox.confirm(text, '操作确认', { type: 'warning' })
  try { await api.repairAction(row.id, action); ElMessage.success('操作成功'); load() }
  catch (e) { ElMessage.error(e.message) }
}
async function finish(row) {
  const { value } = await ElMessageBox.prompt('请输入维修结果', '完成维修', { inputValue: '维修完成，设备恢复正常', inputValidator: v => !!v?.trim() || '请填写维修结果' })
  try { await api.repairAction(row.id, 'finish', { result: value }); ElMessage.success('维修完成，设备已恢复可借'); load() }
  catch (e) { ElMessage.error(e.message) }
}
function openAssign(row) { assignRow.value = row; assigneeId.value = row.assigneeId || admins.value[0]?.id || null; assignVisible.value = true }
async function submitAssign() {
  if (!assigneeId.value) return ElMessage.warning('请选择维修人员')
  submitting.value = true
  try {
    await api.repairAction(assignRow.value.id, 'assign', { assigneeId: assigneeId.value })
    ElMessage.success('派单成功'); assignVisible.value = false; load()
  } catch (e) { ElMessage.error(e.message) } finally { submitting.value = false }
}
onMounted(async () => {
  load()
  if (auth.canManage) {
    const res = await api.users({ page: 1, size: 100 }).catch(() => ({ records: [] }))
    admins.value = (res.records || []).filter(u => u.roleCode !== 'BORROWER')
  }
})
</script>

<style scoped>
.col-gap { margin-bottom: 16px; }
.bold { font-weight: 700; }
.steps { margin-top: 28px; }
</style>
