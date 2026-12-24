<template>
  <div class="page">
    <div class="page-head">
      <div><h1 class="page-title">用户与角色管理</h1><div class="page-sub">仅系统管理员可见 · 账号、角色与启停</div></div>
      <el-button type="primary" @click="openEdit()"><el-icon><Plus /></el-icon>新增用户</el-button>
    </div>

    <el-row :gutter="16">
      <el-col v-for="r in roleCards" :key="r.code" :xs="24" :sm="8" class="col-gap">
        <el-card shadow="hover" class="role-card">
          <div class="role-head">
            <div class="role-icon" :style="{ background: r.gradient }"><el-icon :size="20"><component :is="r.icon" /></el-icon></div>
            <div><div class="role-name">{{ r.name }}</div><div class="muted">{{ r.code }}</div></div>
            <el-tag round type="primary">{{ r.count }} 人</el-tag>
          </div>
          <div class="muted role-desc">{{ r.remark }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="query.keyword" placeholder="搜索用户名 / 姓名" clearable style="width:240px" @keyup.enter="search" @clear="search">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-select v-model="query.roleCode" placeholder="角色" clearable style="width:180px" @change="search">
          <el-option v-for="r in roles" :key="r.code" :label="r.name" :value="r.code" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <div class="spacer" /><el-tag type="info" round>共 {{ total }} 人</el-tag>
      </div>
      <div class="table-wrap" style="margin-top:14px">
        <el-table v-loading="loading" :data="rows" stripe>
          <el-table-column label="用户" min-width="180">
            <template #default="{ row }">
              <div class="user-cell">
                <el-avatar :size="34" class="avatar">{{ row.realName?.slice(0, 1) }}</el-avatar>
                <div><div class="bold">{{ row.realName }}</div><div class="muted">{{ row.username }}</div></div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="角色" width="160">
            <template #default="{ row }"><el-tag :type="roleType(row.roleCode)" round>{{ row.roleName || ROLES[row.roleCode] }}</el-tag></template>
          </el-table-column>
          <el-table-column prop="phone" label="手机号" width="140" />
          <el-table-column prop="email" label="邮箱" min-width="190" show-overflow-tooltip />
          <el-table-column label="状态" width="110">
            <template #default="{ row }">
              <el-switch :model-value="row.status === 'ENABLED'" :disabled="row.id === auth.user.id"
                active-text="启用" inactive-text="停用" inline-prompt @change="v => toggleStatus(row, v)" />
            </template>
          </el-table-column>
          <el-table-column label="创建时间" width="150"><template #default="{ row }">{{ fmtDay(row.createdAt) }}</template></el-table-column>
          <el-table-column label="操作" width="260" fixed="right">
            <template #default="{ row }">
              <el-button text type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button text type="warning" @click="resetPassword(row)">重置密码</el-button>
              <el-button text type="danger" :disabled="row.id === auth.user.id" @click="remove(row)">删除</el-button>
            </template>
          </el-table-column>
          <template #empty><el-empty description="暂无用户" /></template>
        </el-table>
      </div>
      <div class="pager">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
          layout="total, sizes, prev, pager, next" :page-sizes="[10, 20, 50]" @change="load" />
      </div>
    </el-card>

    <el-dialog v-model="visible" :title="form.id ? '编辑用户' : '新增用户'" width="560px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="96px">
        <el-row :gutter="14">
          <el-col :span="12"><el-form-item label="用户名" prop="username"><el-input v-model="form.username" :disabled="!!form.id" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="姓名" prop="realName"><el-input v-model="form.realName" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="角色" prop="roleCode">
            <el-select v-model="form.roleCode" style="width:100%"><el-option v-for="r in roles" :key="r.code" :label="r.name" :value="r.code" /></el-select>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="状态">
            <el-select v-model="form.status" style="width:100%"><el-option label="启用" value="ENABLED" /><el-option label="停用" value="DISABLED" /></el-select>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="手机号"><el-input v-model="form.phone" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="邮箱"><el-input v-model="form.email" /></el-form-item></el-col>
          <el-col :span="24" v-if="!form.id">
            <el-form-item label="初始密码"><el-input v-model="form.password" placeholder="默认 123456" show-password /></el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, Setting, Tools, User } from '@element-plus/icons-vue'
import { api } from '../api'
import { useAuthStore } from '../stores/auth'
import { ROLES, fmtDay } from '../utils/constants'

const auth = useAuthStore()
const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const roles = ref([])
const allUsers = ref([])
const query = reactive({ page: 1, size: 10, keyword: '', roleCode: '' })
const visible = ref(false)
const formRef = ref()
const form = reactive({})
const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  roleCode: [{ required: true, message: '请选择角色', trigger: 'change' }]
}
const roleMeta = {
  SYSTEM_ADMIN: { icon: Setting, gradient: 'linear-gradient(135deg,#4f46e5,#7c3aed)' },
  LAB_ADMIN: { icon: Tools, gradient: 'linear-gradient(135deg,#0284c7,#06b6d4)' },
  BORROWER: { icon: User, gradient: 'linear-gradient(135deg,#059669,#22c55e)' }
}
const roleCards = computed(() => roles.value.map(r => ({
  ...r, ...roleMeta[r.code], count: allUsers.value.filter(u => u.roleCode === r.code).length
})))
function roleType(code) { return { SYSTEM_ADMIN: 'danger', LAB_ADMIN: 'primary', BORROWER: 'success' }[code] || 'info' }
async function load() {
  loading.value = true
  try {
    const [res, all] = await Promise.all([
      api.users({ ...query, roleCode: query.roleCode || undefined }),
      api.users({ page: 1, size: 500 })
    ])
    rows.value = res.records || []; total.value = res.total || 0
    allUsers.value = all.records || []
  } catch { rows.value = [] } finally { loading.value = false }
}
function search() { query.page = 1; load() }
function openEdit(row) {
  Object.assign(form, row ? { ...row, password: '' } : { id: null, username: '', realName: '', roleCode: 'BORROWER', status: 'ENABLED', phone: '', email: '', password: '123456' })
  visible.value = true
}
async function save() {
  await formRef.value.validate()
  saving.value = true
  try {
    if (form.id) await api.userUpdate(form.id, form)
    else await api.userCreate(form)
    ElMessage.success('保存成功'); visible.value = false; load()
  } catch (e) { ElMessage.error(e.message) } finally { saving.value = false }
}
async function toggleStatus(row, enabled) {
  try {
    await api.userUpdate(row.id, { ...row, status: enabled ? 'ENABLED' : 'DISABLED' })
    ElMessage.success(enabled ? '账号已启用' : '账号已停用'); load()
  } catch (e) { ElMessage.error(e.message); load() }
}
async function resetPassword(row) {
  await ElMessageBox.confirm(`将 ${row.realName}（${row.username}）的密码重置为初始密码 123456？`, '重置密码', { type: 'warning' })
  try { await api.userResetPassword(row.id); ElMessage.success('密码已重置为 123456，请提醒用户及时修改') }
  catch (e) { ElMessage.error(e.message) }
}
async function remove(row) {
  await ElMessageBox.confirm(`确定删除用户「${row.realName}（${row.username}）」吗？`, '删除确认', { type: 'warning' })
  try { await api.userDelete(row.id); ElMessage.success('已删除'); load() }
  catch (e) { ElMessage.error(e.message) }
}
onMounted(async () => {
  roles.value = await api.roles().catch(() => Object.entries(ROLES).map(([code, name]) => ({ code, name, remark: '' })))
  load()
})
</script>

<style scoped>
.col-gap { margin-bottom: 16px; }
.role-head { display: flex; align-items: center; gap: 12px; }
.role-icon { width: 46px; height: 46px; border-radius: 13px; color: #fff; display: flex; align-items: center; justify-content: center; }
.role-name { font-weight: 800; font-size: 16px; }
.role-head .el-tag { margin-left: auto; }
.role-desc { margin-top: 12px; line-height: 1.6; }
.user-cell { display: flex; align-items: center; gap: 10px; }
.avatar { background: var(--gradient); color: #fff; font-weight: 700; flex-shrink: 0; }
.bold { font-weight: 700; }
</style>
