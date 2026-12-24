<template>
  <div class="page">
    <div class="page-head">
      <div><h1 class="page-title">公告管理</h1><div class="page-sub">系统通知、实验室开放与归还提醒</div></div>
      <el-button v-if="auth.canManage" type="primary" @click="openEdit()"><el-icon><Plus /></el-icon>发布公告</el-button>
    </div>

    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="query.keyword" placeholder="搜索公告标题" clearable style="width:260px" @keyup.enter="search" @clear="search">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-button type="primary" @click="search">查询</el-button>
        <div class="spacer" /><el-tag type="info" round>共 {{ total }} 条</el-tag>
      </div>
      <el-skeleton v-if="loading" :rows="5" animated style="margin-top:16px" />
      <el-empty v-else-if="!rows.length" description="暂无公告" />
      <div v-else class="ann-list">
        <article v-for="a in rows" :key="a.id" class="ann-item" :class="{ pinned: a.pinned }">
          <div class="ann-icon"><el-icon :size="20"><Bell /></el-icon></div>
          <div class="ann-main" @click="detail = a; detailVisible = true">
            <div class="ann-title">
              <el-tag v-if="a.pinned" type="danger" size="small" round>置顶</el-tag>
              {{ a.title }}
            </div>
            <div class="muted ann-content">{{ a.content }}</div>
            <div class="muted ann-meta">{{ a.publisherName }} · {{ fmtDate(a.createdAt) }}</div>
          </div>
          <div v-if="auth.canManage" class="ann-actions">
            <el-button text type="warning" @click="togglePin(a)">{{ a.pinned ? '取消置顶' : '置顶' }}</el-button>
            <el-button text type="primary" @click="openEdit(a)">编辑</el-button>
            <el-button text type="danger" @click="remove(a)">删除</el-button>
          </div>
        </article>
      </div>
      <div class="pager">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
          layout="total, prev, pager, next" @change="load" />
      </div>
    </el-card>

    <el-dialog v-model="visible" :title="form.id ? '编辑公告' : '发布公告'" width="580px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="标题" prop="title"><el-input v-model="form.title" maxlength="80" show-word-limit /></el-form-item>
        <el-form-item label="内容" prop="content"><el-input v-model="form.content" type="textarea" :rows="6" maxlength="1000" show-word-limit /></el-form-item>
        <el-form-item label="置顶"><el-switch v-model="form.pinned" active-text="置顶显示" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">发布</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="detailVisible" :title="detail?.title" width="620px">
      <div class="muted detail-meta">
        <el-tag v-if="detail?.pinned" type="danger" size="small" round>置顶</el-tag>
        {{ detail?.publisherName }} · {{ fmtDate(detail?.createdAt) }}
      </div>
      <p class="detail-content">{{ detail?.content }}</p>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Bell, Plus, Search } from '@element-plus/icons-vue'
import { api } from '../api'
import { useAuthStore } from '../stores/auth'
import { fmtDate } from '../utils/constants'

const auth = useAuthStore()
const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const query = reactive({ page: 1, size: 10, keyword: '' })
const visible = ref(false)
const detailVisible = ref(false)
const detail = ref(null)
const formRef = ref()
const form = reactive({})
const rules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  content: [{ required: true, message: '请输入内容', trigger: 'blur' }]
}
async function load() {
  loading.value = true
  try {
    const res = await api.announcements({ ...query })
    rows.value = Array.isArray(res) ? res : (res.records || [])
    total.value = Array.isArray(res) ? res.length : (res.total || 0)
  } catch { rows.value = [] } finally { loading.value = false }
}
function search() { query.page = 1; load() }
function openEdit(row) {
  Object.assign(form, row ? { ...row } : { id: null, title: '', content: '', pinned: false })
  visible.value = true
}
async function save() {
  await formRef.value.validate()
  saving.value = true
  try {
    if (form.id) await api.announcementUpdate(form.id, form)
    else await api.announcementCreate(form)
    ElMessage.success('公告已发布'); visible.value = false; load()
  } catch (e) { ElMessage.error(e.message) } finally { saving.value = false }
}
async function togglePin(a) {
  try { await api.announcementUpdate(a.id, { ...a, pinned: !a.pinned }); ElMessage.success(a.pinned ? '已取消置顶' : '已置顶'); load() }
  catch (e) { ElMessage.error(e.message) }
}
async function remove(a) {
  await ElMessageBox.confirm(`确定删除公告《${a.title}》吗？`, '删除确认', { type: 'warning' })
  try { await api.announcementDelete(a.id); ElMessage.success('已删除'); load() }
  catch (e) { ElMessage.error(e.message) }
}
onMounted(load)
</script>

<style scoped>
.ann-list { margin-top: 8px; }
.ann-item { display: flex; gap: 14px; padding: 16px 12px; border-bottom: 1px solid #f1f5f9; border-radius: 12px; align-items: flex-start; }
.ann-item:hover { background: #f8fafc; }
.ann-item.pinned { background: #fff7ed; }
.ann-icon { width: 44px; height: 44px; border-radius: 13px; background: var(--gradient); color: #fff; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.ann-main { flex: 1; min-width: 0; cursor: pointer; }
.ann-title { font-weight: 800; font-size: 16px; display: flex; gap: 8px; align-items: center; }
.ann-content { margin: 6px 0; line-height: 1.7; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.ann-actions { flex-shrink: 0; }
.detail-meta { display: flex; gap: 8px; align-items: center; }
.detail-content { line-height: 2; white-space: pre-wrap; font-size: 15px; }
</style>
