<template>
  <div class="page">
    <div class="page-head">
      <div><h1 class="page-title">设备台账</h1><div class="page-sub">全部实验室设备资产、状态与借用入口</div></div>
      <el-button v-if="auth.canManage" type="primary" @click="openEdit()"><el-icon><Plus /></el-icon>新增设备</el-button>
    </div>

    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="query.keyword" placeholder="搜索名称 / 编号 / 品牌 / 型号" clearable style="width:260px" @keyup.enter="search" @clear="search">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-select v-model="query.status" placeholder="设备状态" clearable style="width:150px" @change="search">
          <el-option v-for="(v, k) in EQUIPMENT_STATUS" :key="k" :label="v.label" :value="k" />
        </el-select>
        <el-select v-model="query.labId" placeholder="所属实验室" clearable style="width:190px" @change="search">
          <el-option v-for="l in labs" :key="l.id" :label="l.name" :value="l.id" />
        </el-select>
        <el-select v-model="query.category" placeholder="设备分类" clearable style="width:150px" @change="search">
          <el-option v-for="c in CATEGORIES" :key="c" :label="c" :value="c" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="resetQuery">重置</el-button>
        <div class="spacer" />
        <el-tag type="info" round>共 {{ total }} 台</el-tag>
      </div>
    </el-card>

    <el-card shadow="never">
      <div class="table-wrap">
        <el-table v-loading="loading" :data="rows" stripe>
          <el-table-column prop="code" label="设备编号" width="140" />
          <el-table-column label="设备名称" min-width="170">
            <template #default="{ row }">
              <div class="eq-name">{{ row.name }}</div>
              <div class="muted">{{ row.brand }} {{ row.model }}</div>
            </template>
          </el-table-column>
          <el-table-column prop="category" label="分类" width="110" />
          <el-table-column prop="labName" label="所属实验室" min-width="150" />
          <el-table-column label="原值" width="120"><template #default="{ row }">{{ fmtMoney(row.originalValue) }}</template></el-table-column>
          <el-table-column label="状态" width="120"><template #default="{ row }"><StatusTag :map="EQUIPMENT_STATUS" :code="row.status" /></template></el-table-column>
          <el-table-column label="操作" width="330" fixed="right">
            <template #default="{ row }">
              <el-button text type="primary" @click="openDetail(row)">详情</el-button>
              <el-button v-if="row.status === 'AVAILABLE'" text type="success" @click="borrowRef.open(row)">申请借用</el-button>
              <el-button v-if="row.status !== 'SCRAPPED' && row.status !== 'MAINTENANCE'" text type="warning" @click="repairRef.open(row)">报修</el-button>
              <template v-if="auth.canManage">
                <el-button text type="primary" @click="openEdit(row)">编辑</el-button>
                <el-button text type="danger" @click="remove(row)">删除</el-button>
              </template>
            </template>
          </el-table-column>
          <template #empty><el-empty description="暂无符合条件的设备" /></template>
        </el-table>
      </div>
      <div class="pager">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
          layout="total, sizes, prev, pager, next" :page-sizes="[10, 20, 50]" @change="load" />
      </div>
    </el-card>

    <!-- 新增/编辑 -->
    <el-dialog v-model="editVisible" :title="form.id ? '编辑设备' : '新增设备'" width="620px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="96px">
        <el-row :gutter="14">
          <el-col :span="12"><el-form-item label="设备编号" prop="code"><el-input v-model="form.code" placeholder="如 EQ-2026-021" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="设备名称" prop="name"><el-input v-model="form.name" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="分类" prop="category">
            <el-select v-model="form.category" style="width:100%"><el-option v-for="c in CATEGORIES" :key="c" :label="c" :value="c" /></el-select>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="所属实验室" prop="labId">
            <el-select v-model="form.labId" style="width:100%"><el-option v-for="l in labs" :key="l.id" :label="l.name" :value="l.id" /></el-select>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="品牌"><el-input v-model="form.brand" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="型号"><el-input v-model="form.model" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="购置日期"><el-date-picker v-model="form.purchaseDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="原值(元)"><el-input-number v-model="form.originalValue" :min="0" :precision="2" style="width:100%" /></el-form-item></el-col>
          <el-col :span="12" v-if="form.id"><el-form-item label="状态">
            <el-select v-model="form.status" style="width:100%"><el-option v-for="(v, k) in EQUIPMENT_STATUS" :key="k" :label="v.label" :value="k" /></el-select>
          </el-form-item></el-col>
          <el-col :span="24"><el-form-item label="描述"><el-input v-model="form.description" type="textarea" :rows="2" /></el-form-item></el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <!-- 详情抽屉 -->
    <el-drawer v-model="detailVisible" title="设备详情" size="520px">
      <div v-if="detail">
        <div class="detail-head">
          <div class="qr-box">
            <div class="qr-grid">
              <span v-for="i in 81" :key="i" :class="{ on: qrOn(i, detail.code) }" />
            </div>
            <div class="muted">设备二维码（占位图形）</div>
            <div class="barcode"><span v-for="i in 42" :key="i" :style="{ width: barW(i, detail.code) + 'px' }" /></div>
            <div class="muted">{{ detail.code }}</div>
          </div>
          <div>
            <h2 class="detail-name">{{ detail.name }}</h2>
            <StatusTag :map="EQUIPMENT_STATUS" :code="detail.status" />
            <div class="detail-actions">
              <el-button v-if="detail.status === 'AVAILABLE'" type="primary" size="small" @click="borrowRef.open(detail)">申请借用</el-button>
              <el-button v-if="detail.status !== 'SCRAPPED' && detail.status !== 'MAINTENANCE'" size="small" @click="repairRef.open(detail)">报修</el-button>
            </div>
          </div>
        </div>
        <el-descriptions :column="2" border class="desc">
          <el-descriptions-item label="编号">{{ detail.code }}</el-descriptions-item>
          <el-descriptions-item label="分类">{{ detail.category }}</el-descriptions-item>
          <el-descriptions-item label="品牌">{{ detail.brand || '-' }}</el-descriptions-item>
          <el-descriptions-item label="型号">{{ detail.model || '-' }}</el-descriptions-item>
          <el-descriptions-item label="实验室">{{ detail.labName }}</el-descriptions-item>
          <el-descriptions-item label="原值">{{ fmtMoney(detail.originalValue) }}</el-descriptions-item>
          <el-descriptions-item label="购置日期">{{ fmtDay(detail.purchaseDate) }}</el-descriptions-item>
          <el-descriptions-item label="入库时间">{{ fmtDay(detail.createdAt) }}</el-descriptions-item>
          <el-descriptions-item label="描述" :span="2">{{ detail.description || '-' }}</el-descriptions-item>
        </el-descriptions>
        <h3 class="section-title">借用历史</h3>
        <el-empty v-if="!detail.borrowHistory?.length" description="暂无借用记录" :image-size="70" />
        <el-timeline v-else>
          <el-timeline-item v-for="b in detail.borrowHistory" :key="b.id" :timestamp="fmtDate(b.applyAt)" placement="top">
            <div class="history-row">
              <span><b>{{ b.borrowerName }}</b> · {{ b.purpose }}</span>
              <StatusTag :map="BORROW_STATUS" :code="b.status" />
            </div>
            <div class="muted">应还 {{ fmtDate(b.expectedReturnAt) }}<span v-if="b.actualReturnAt"> · 实还 {{ fmtDate(b.actualReturnAt) }}</span></div>
          </el-timeline-item>
        </el-timeline>
      </div>
    </el-drawer>

    <BorrowApplyDialog ref="borrowRef" @done="load" />
    <RepairDialog ref="repairRef" @done="load" />
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import { api } from '../api'
import { useAuthStore } from '../stores/auth'
import StatusTag from '../components/StatusTag.vue'
import BorrowApplyDialog from '../components/BorrowApplyDialog.vue'
import RepairDialog from '../components/RepairDialog.vue'
import { BORROW_STATUS, CATEGORIES, EQUIPMENT_STATUS, fmtDate, fmtDay, fmtMoney } from '../utils/constants'

const auth = useAuthStore()
const route = useRoute()
const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const labs = ref([])
const query = reactive({ page: 1, size: 10, keyword: route.query.keyword || '', status: '', labId: null, category: '' })
const editVisible = ref(false)
const detailVisible = ref(false)
const detail = ref(null)
const formRef = ref()
const borrowRef = ref()
const repairRef = ref()
const form = reactive({})
const rules = {
  code: [{ required: true, message: '请输入设备编号', trigger: 'blur' }],
  name: [{ required: true, message: '请输入设备名称', trigger: 'blur' }],
  category: [{ required: true, message: '请选择分类', trigger: 'change' }],
  labId: [{ required: true, message: '请选择实验室', trigger: 'change' }]
}
async function load() {
  loading.value = true
  try {
    const res = await api.equipmentPage({ ...query, labId: query.labId || undefined, status: query.status || undefined, category: query.category || undefined })
    rows.value = res.records || []; total.value = res.total || 0
  } catch { rows.value = [] } finally { loading.value = false }
}
function search() { query.page = 1; load() }
function resetQuery() { Object.assign(query, { page: 1, keyword: '', status: '', labId: null, category: '' }); load() }
function openEdit(row) {
  Object.assign(form, row ? { ...row } : { id: null, code: '', name: '', category: '电子测量', brand: '', model: '', labId: labs.value[0]?.id, purchaseDate: new Date().toISOString().slice(0, 10), originalValue: 0, status: 'AVAILABLE', description: '' })
  editVisible.value = true
}
async function save() {
  await formRef.value.validate()
  saving.value = true
  try {
    if (form.id) await api.equipmentUpdate(form.id, form)
    else await api.equipmentCreate(form)
    ElMessage.success(form.id ? '设备已更新' : '设备已新增')
    editVisible.value = false; load()
  } catch (e) { ElMessage.error(e.message) } finally { saving.value = false }
}
async function remove(row) {
  await ElMessageBox.confirm(`确定删除设备「${row.name}（${row.code}）」吗？此操作不可恢复。`, '删除确认', { type: 'warning' })
  try { await api.equipmentDelete(row.id); ElMessage.success('设备已删除'); load() }
  catch (e) { ElMessage.error(e.message) }
}
async function openDetail(row) {
  detail.value = await api.equipmentDetail(row.id).catch(() => ({ ...row, borrowHistory: [] }))
  detailVisible.value = true
}
// 二维码/条码占位图形：由编号哈希生成稳定图案（非真实编码）
function hash(code, i) { let h = 0; const s = String(code) + i; for (const c of s) h = (h * 31 + c.charCodeAt(0)) % 997; return h }
function qrOn(i, code) {
  const r = Math.floor((i - 1) / 9), c = (i - 1) % 9
  if ((r < 3 && c < 3) || (r < 3 && c > 5) || (r > 5 && c < 3)) return !(r === 1 && c === 1) && !(r === 1 && c === 7) && !(r === 7 && c === 1)
  return hash(code, i) % 2 === 0
}
function barW(i, code) { return (hash(code, i) % 3) + 1 }
onMounted(async () => {
  const res = await api.laboratories({}).catch(() => [])
  labs.value = Array.isArray(res) ? res : (res.records || [])
  load()
})
</script>

<style scoped>
.eq-name { font-weight: 700; }
.detail-head { display: flex; gap: 20px; align-items: flex-start; }
.qr-box { text-align: center; width: 150px; flex-shrink: 0; }
.qr-grid { display: grid; grid-template-columns: repeat(9, 1fr); width: 126px; height: 126px; margin: 0 auto 8px; padding: 8px; background: #fff; border: 1px solid #e2e8f0; border-radius: 12px; }
.qr-grid span { border-radius: 2px; }
.qr-grid span.on { background: #0f172a; }
.barcode { display: flex; gap: 2px; height: 36px; align-items: stretch; justify-content: center; margin: 10px 0 4px; }
.barcode span { background: #0f172a; display: block; }
.detail-name { margin: 4px 0 12px; font-size: 24px; }
.detail-actions { margin-top: 16px; display: flex; gap: 8px; }
.desc { margin-top: 20px; }
.section-title { margin: 24px 0 14px; }
.history-row { display: flex; justify-content: space-between; gap: 10px; align-items: center; }
</style>
