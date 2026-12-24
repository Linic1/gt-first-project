<template>
  <div class="page">
    <div class="page-head">
      <div><h1 class="page-title">借用管理</h1><div class="page-sub">申请 → 审批 → 领用 → 归还验收 → 续借，全流程状态流转</div></div>
      <el-button type="primary" @click="applyVisible = true"><el-icon><Plus /></el-icon>申请借用</el-button>
    </div>

    <el-card shadow="never">
      <el-tabs v-model="tab" @tab-change="search">
        <el-tab-pane label="我的借用" name="my" />
        <el-tab-pane v-if="auth.canManage" label="借用审批" name="approval" />
        <el-tab-pane v-if="auth.canManage" label="全部记录" name="all" />
      </el-tabs>
      <div class="toolbar">
        <el-input v-model="query.keyword" placeholder="搜索设备 / 编号 / 借用人" clearable style="width:250px" @keyup.enter="search" @clear="search">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-select v-if="tab !== 'approval'" v-model="query.status" placeholder="借用状态" clearable style="width:170px" @change="search">
          <el-option v-for="(v, k) in BORROW_STATUS" :key="k" :label="v.label" :value="k" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <div class="spacer" />
        <el-tag type="info" round>共 {{ total }} 条</el-tag>
      </div>

      <div class="table-wrap" style="margin-top:14px">
        <el-table v-loading="loading" :data="rows" stripe :row-class-name="rowClass">
          <el-table-column label="设备" min-width="190">
            <template #default="{ row }">
              <div class="bold">{{ row.equipmentName }}</div>
              <div class="muted">{{ row.equipmentCode }} · {{ row.labName }}</div>
            </template>
          </el-table-column>
          <el-table-column v-if="tab !== 'my'" prop="borrowerName" label="借用人" width="110" />
          <el-table-column label="申请时间" width="150"><template #default="{ row }">{{ fmtDate(row.applyAt) }}</template></el-table-column>
          <el-table-column label="应还时间" width="170">
            <template #default="{ row }">
              <span :class="{ 'overdue-text': row.status === 'OVERDUE' }">{{ fmtDate(row.expectedReturnAt) }}</span>
              <el-tag v-if="row.status === 'OVERDUE'" type="danger" size="small" round style="margin-left:6px">逾期 {{ overdueDays(row) }} 天</el-tag>
              <div v-if="row.renewExpectedReturnAt" class="muted">拟续借至 {{ fmtDate(row.renewExpectedReturnAt) }}</div>
            </template>
          </el-table-column>
          <el-table-column prop="purpose" label="用途" min-width="170" show-overflow-tooltip />
          <el-table-column label="状态" width="140"><template #default="{ row }"><StatusTag :map="BORROW_STATUS" :code="row.status" /></template></el-table-column>
          <el-table-column label="操作" width="320" fixed="right">
            <template #default="{ row }">
              <!-- 管理员审批 -->
              <template v-if="auth.canManage">
                <el-button v-if="row.status === 'PENDING_APPROVAL'" text type="success" @click="act(row, 'approve', '审批通过该借用申请？设备将被锁定为待领用。')">通过</el-button>
                <el-button v-if="row.status === 'PENDING_APPROVAL'" text type="danger" @click="reject(row)">驳回</el-button>
                <el-button v-if="row.status === 'APPROVED_PENDING_PICKUP'" text type="primary" @click="act(row, 'pickup', '确认借用人已领用设备？')">确认领用</el-button>
                <el-button v-if="row.status === 'RETURN_PENDING'" text type="primary" @click="openAccept(row)">归还验收</el-button>
                <el-button v-if="row.status === 'RENEW_PENDING'" text type="success" @click="act(row, 'renew-approve', '通过续借申请？应还时间将更新。')">续借通过</el-button>
                <el-button v-if="row.status === 'RENEW_PENDING'" text type="danger" @click="act(row, 'renew-reject', '驳回续借申请？')">续借驳回</el-button>
              </template>
              <!-- 借用人本人 -->
              <template v-if="row.borrowerId === auth.user.id">
                <el-button v-if="row.status === 'APPROVED_PENDING_PICKUP' && !auth.canManage" text type="primary" @click="act(row, 'pickup', '确认已领用设备？')">确认领用</el-button>
                <el-button v-if="['BORROWED', 'OVERDUE'].includes(row.status)" text type="primary" @click="act(row, 'return-apply', '登记归还后等待管理员验收，确认提交？')">归还登记</el-button>
                <el-button v-if="['BORROWED', 'OVERDUE'].includes(row.status)" text type="warning" @click="openRenew(row)">续借申请</el-button>
                <el-button v-if="['PENDING_APPROVAL', 'APPROVED_PENDING_PICKUP'].includes(row.status)" text type="danger" @click="act(row, 'cancel', '确定取消该借用申请？')">取消</el-button>
              </template>
              <el-button text @click="detail = row; detailVisible = true">详情</el-button>
            </template>
          </el-table-column>
          <template #empty><el-empty :description="tab === 'approval' ? '暂无待审批申请' : '暂无借用记录'" /></template>
        </el-table>
      </div>
      <div class="pager">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
          layout="total, sizes, prev, pager, next" :page-sizes="[10, 20, 50]" @change="load" />
      </div>
    </el-card>

    <!-- 申请借用（选设备） -->
    <el-dialog v-model="applyVisible" title="申请借用" width="540px" destroy-on-close @open="loadAvailable">
      <el-form ref="applyRef" :model="applyForm" :rules="applyRules" label-width="96px">
        <el-form-item label="可借设备" prop="equipmentId">
          <el-select v-model="applyForm.equipmentId" filterable placeholder="选择可借设备" style="width:100%">
            <el-option v-for="e in available" :key="e.id" :label="`${e.name}（${e.code}）· ${e.labName}`" :value="e.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="应还时间" prop="expectedReturnAt">
          <el-date-picker v-model="applyForm.expectedReturnAt" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" style="width:100%" placeholder="选择应还时间" />
        </el-form-item>
        <el-form-item label="借用用途" prop="purpose">
          <el-input v-model="applyForm.purpose" type="textarea" :rows="3" maxlength="200" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="applyVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitApply">提交申请</el-button>
      </template>
    </el-dialog>

    <!-- 归还验收 -->
    <el-dialog v-model="acceptVisible" title="归还验收" width="500px" destroy-on-close>
      <el-alert type="info" :closable="false" show-icon class="mb"
        :title="`${acceptRow?.borrowerName} 归还 ${acceptRow?.equipmentName}（${acceptRow?.equipmentCode}）。验收正常则设备恢复可借；损坏则转维修并自动生成维修工单。`" />
      <el-form label-width="96px">
        <el-form-item label="设备状况">
          <el-radio-group v-model="acceptForm.damaged">
            <el-radio :value="false">完好无损</el-radio>
            <el-radio :value="true">有损坏</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="验收备注">
          <el-input v-model="acceptForm.remark" type="textarea" :rows="3" :placeholder="acceptForm.damaged ? '请描述损坏情况（将写入维修工单）' : '可选'" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="acceptVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitAccept">确认验收</el-button>
      </template>
    </el-dialog>

    <!-- 续借 -->
    <el-dialog v-model="renewVisible" title="续借申请" width="460px" destroy-on-close>
      <el-form label-width="110px">
        <el-form-item label="当前应还">{{ fmtDate(renewRow?.expectedReturnAt) }}</el-form-item>
        <el-form-item label="新的应还时间">
          <el-date-picker v-model="renewDate" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" style="width:100%" placeholder="选择续借后的应还时间" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="renewVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitRenew">提交续借</el-button>
      </template>
    </el-dialog>

    <!-- 详情 -->
    <el-drawer v-model="detailVisible" title="借用详情" size="460px">
      <el-descriptions v-if="detail" :column="1" border>
        <el-descriptions-item label="设备">{{ detail.equipmentName }}（{{ detail.equipmentCode }}）</el-descriptions-item>
        <el-descriptions-item label="实验室">{{ detail.labName }}</el-descriptions-item>
        <el-descriptions-item label="借用人">{{ detail.borrowerName }}</el-descriptions-item>
        <el-descriptions-item label="状态"><StatusTag :map="BORROW_STATUS" :code="detail.status" /></el-descriptions-item>
        <el-descriptions-item label="申请时间">{{ fmtDate(detail.applyAt) }}</el-descriptions-item>
        <el-descriptions-item label="领用时间">{{ fmtDate(detail.pickupAt) }}</el-descriptions-item>
        <el-descriptions-item label="应还时间">{{ fmtDate(detail.expectedReturnAt) }}</el-descriptions-item>
        <el-descriptions-item label="实际归还">{{ fmtDate(detail.actualReturnAt) }}</el-descriptions-item>
        <el-descriptions-item label="续借次数">{{ detail.renewCount || 0 }} 次</el-descriptions-item>
        <el-descriptions-item label="审批人">{{ detail.approverName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="用途">{{ detail.purpose }}</el-descriptions-item>
        <el-descriptions-item label="备注">{{ detail.remark || '-' }}</el-descriptions-item>
      </el-descriptions>
      <el-steps v-if="detail" :active="stepActive(detail.status)" class="steps" align-center>
        <el-step title="提交申请" /><el-step title="审批" /><el-step title="领用" /><el-step title="归还验收" /><el-step title="完成" />
      </el-steps>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import { api } from '../api'
import { useAuthStore } from '../stores/auth'
import StatusTag from '../components/StatusTag.vue'
import { BORROW_STATUS, fmtDate } from '../utils/constants'

const auth = useAuthStore()
const tab = ref(auth.isBorrower ? 'my' : 'approval')
const loading = ref(false)
const submitting = ref(false)
const rows = ref([])
const total = ref(0)
const query = reactive({ page: 1, size: 10, keyword: '', status: '' })
const applyVisible = ref(false)
const available = ref([])
const applyRef = ref()
const applyForm = reactive({ equipmentId: null, expectedReturnAt: '', purpose: '' })
const applyRules = {
  equipmentId: [{ required: true, message: '请选择设备', trigger: 'change' }],
  expectedReturnAt: [{ required: true, message: '请选择应还时间', trigger: 'change' }],
  purpose: [{ required: true, message: '请填写用途', trigger: 'blur' }]
}
const acceptVisible = ref(false)
const acceptRow = ref(null)
const acceptForm = reactive({ damaged: false, remark: '' })
const renewVisible = ref(false)
const renewRow = ref(null)
const renewDate = ref('')
const detailVisible = ref(false)
const detail = ref(null)

function rowClass({ row }) { return row.status === 'OVERDUE' ? 'overdue-row' : '' }
function overdueDays(b) { return Math.max(1, Math.ceil((Date.now() - new Date(b.expectedReturnAt)) / 86400000)) }
function stepActive(s) {
  return { PENDING_APPROVAL: 1, REJECTED: 1, CANCELLED: 1, APPROVED_PENDING_PICKUP: 2, BORROWED: 3, OVERDUE: 3, RENEW_PENDING: 3, RETURN_PENDING: 4, RETURNED: 5 }[s] ?? 0
}
async function load() {
  loading.value = true
  try {
    let res
    if (tab.value === 'my') res = await api.borrowMy({ ...query, status: query.status || undefined })
    else if (tab.value === 'approval') {
      // 审批中心同时包含借用待审批与续借待审批
      const [a, b] = await Promise.all([
        api.borrowPage({ page: 1, size: 200, keyword: query.keyword, status: 'PENDING_APPROVAL' }),
        api.borrowPage({ page: 1, size: 200, keyword: query.keyword, status: 'RENEW_PENDING' })
      ])
      const all = [...(a.records || []), ...(b.records || [])].sort((x, y) => y.id - x.id)
      res = { records: all.slice((query.page - 1) * query.size, query.page * query.size), total: all.length }
    }
    else res = await api.borrowPage({ ...query, status: query.status || undefined })
    rows.value = Array.isArray(res) ? res : (res.records || [])
    total.value = Array.isArray(res) ? res.length : (res.total || 0)
  } catch { rows.value = [] } finally { loading.value = false }
}
function search() { query.page = 1; load() }
async function act(row, action, confirmText) {
  await ElMessageBox.confirm(confirmText, '操作确认', { type: 'warning' })
  try { await api.borrowAction(row.id, action); ElMessage.success('操作成功'); load() }
  catch (e) { ElMessage.error(e.message) }
}
async function reject(row) {
  const { value } = await ElMessageBox.prompt('请输入驳回原因', '驳回申请', { inputValidator: v => !!v?.trim() || '请填写驳回原因' })
  try { await api.borrowAction(row.id, 'reject', { remark: value }); ElMessage.success('已驳回'); load() }
  catch (e) { ElMessage.error(e.message) }
}
function openAccept(row) { acceptRow.value = row; acceptForm.damaged = false; acceptForm.remark = ''; acceptVisible.value = true }
async function submitAccept() {
  if (acceptForm.damaged && !acceptForm.remark.trim()) return ElMessage.warning('损坏验收请填写损坏描述')
  submitting.value = true
  try {
    await api.borrowAction(acceptRow.value.id, 'return-accept', { damaged: acceptForm.damaged, remark: acceptForm.remark })
    ElMessage.success(acceptForm.damaged ? '验收完成，设备已转维修并生成工单' : '验收完成，设备恢复可借')
    acceptVisible.value = false; load()
  } catch (e) { ElMessage.error(e.message) } finally { submitting.value = false }
}
function openRenew(row) {
  renewRow.value = row
  const d = new Date(new Date(row.expectedReturnAt).getTime() + 7 * 86400000)
  renewDate.value = d.toISOString().slice(0, 19)
  renewVisible.value = true
}
async function submitRenew() {
  if (!renewDate.value) return ElMessage.warning('请选择新的应还时间')
  submitting.value = true
  try {
    await api.borrowAction(renewRow.value.id, 'renew', { expectedReturnAt: renewDate.value })
    ElMessage.success('续借申请已提交，等待审批')
    renewVisible.value = false; load()
  } catch (e) { ElMessage.error(e.message) } finally { submitting.value = false }
}
async function loadAvailable() {
  const res = await api.equipmentPage({ page: 1, size: 200, status: 'AVAILABLE' }).catch(() => ({ records: [] }))
  available.value = res.records || []
  const d = new Date(Date.now() + 7 * 86400000); d.setHours(17, 0, 0, 0)
  applyForm.expectedReturnAt = d.toISOString().slice(0, 19)
}
async function submitApply() {
  await applyRef.value.validate()
  submitting.value = true
  try {
    await api.borrowApply({ ...applyForm })
    ElMessage.success('借用申请已提交，等待管理员审批')
    applyVisible.value = false
    tab.value = 'my'; search()
  } catch (e) { ElMessage.error(e.message) } finally { submitting.value = false }
}
onMounted(load)
</script>

<style scoped>
.bold { font-weight: 700; }
.overdue-text { color: #dc2626; font-weight: 700; }
.mb { margin-bottom: 16px; }
.steps { margin-top: 28px; }
</style>
