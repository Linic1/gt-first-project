<template>
  <div class="page">
    <div class="page-head"><div><h1 class="page-title">个人中心</h1><div class="page-sub">个人资料与账号安全</div></div></div>
    <el-row :gutter="16">
      <el-col :xs="24" :lg="8" class="col-gap">
        <el-card shadow="hover" class="profile-card">
          <el-avatar :size="88" class="big-avatar">{{ auth.user?.realName?.slice(0, 1) }}</el-avatar>
          <h2>{{ auth.user?.realName }}</h2>
          <el-tag type="primary" round>{{ auth.user?.roleName }}</el-tag>
          <el-tag :type="auth.isDemo ? 'warning' : 'success'" round style="margin-left:8px">{{ auth.isDemo ? '演示模式' : '真实后端' }}</el-tag>
          <el-descriptions :column="1" class="profile-desc">
            <el-descriptions-item label="用户名">{{ auth.user?.username }}</el-descriptions-item>
            <el-descriptions-item label="手机号">{{ auth.user?.phone || '-' }}</el-descriptions-item>
            <el-descriptions-item label="邮箱">{{ auth.user?.email || '-' }}</el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="16" class="col-gap">
        <el-card shadow="never">
          <template #header><b>修改资料</b></template>
          <el-form ref="profileRef" :model="profile" :rules="profileRules" label-width="96px">
            <el-form-item label="姓名" prop="realName"><el-input v-model="profile.realName" /></el-form-item>
            <el-form-item label="手机号"><el-input v-model="profile.phone" /></el-form-item>
            <el-form-item label="邮箱"><el-input v-model="profile.email" /></el-form-item>
            <el-form-item><el-button type="primary" :loading="saving" @click="saveProfile">保存资料</el-button></el-form-item>
          </el-form>
        </el-card>
        <el-card shadow="never" style="margin-top:16px">
          <template #header><b>修改密码</b></template>
          <el-form ref="pwdRef" :model="pwd" :rules="pwdRules" label-width="96px">
            <el-form-item label="原密码" prop="oldPassword"><el-input v-model="pwd.oldPassword" type="password" show-password /></el-form-item>
            <el-form-item label="新密码" prop="newPassword"><el-input v-model="pwd.newPassword" type="password" show-password placeholder="至少 6 位" /></el-form-item>
            <el-form-item label="确认密码" prop="confirm"><el-input v-model="pwd.confirm" type="password" show-password /></el-form-item>
            <el-form-item><el-button type="primary" :loading="savingPwd" @click="savePassword">修改密码</el-button></el-form-item>
          </el-form>
          <el-alert v-if="auth.isDemo" type="info" :closable="false" show-icon title="演示模式下密码修改保存在本地演示数据中；重置演示数据后恢复为 123456。" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { api } from '../api'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const saving = ref(false)
const savingPwd = ref(false)
const profileRef = ref()
const pwdRef = ref()
const profile = reactive({ realName: auth.user?.realName || '', phone: auth.user?.phone || '', email: auth.user?.email || '' })
const pwd = reactive({ oldPassword: '', newPassword: '', confirm: '' })
const profileRules = { realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }] }
const pwdRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [{ required: true, min: 6, message: '新密码至少 6 位', trigger: 'blur' }],
  confirm: [{
    validator: (_, v, cb) => (v === pwd.newPassword ? cb() : cb(new Error('两次输入的密码不一致'))), trigger: 'blur'
  }]
}
async function saveProfile() {
  await profileRef.value.validate()
  saving.value = true
  try {
    const user = await api.updateProfile({ ...profile })
    auth.updateUser(user || profile)
    ElMessage.success('资料已更新')
  } catch (e) { ElMessage.error(e.message) } finally { saving.value = false }
}
async function savePassword() {
  await pwdRef.value.validate()
  savingPwd.value = true
  try {
    await api.changePassword({ oldPassword: pwd.oldPassword, newPassword: pwd.newPassword })
    ElMessage.success('密码修改成功')
    pwd.oldPassword = pwd.newPassword = pwd.confirm = ''
  } catch (e) { ElMessage.error(e.message) } finally { savingPwd.value = false }
}
</script>

<style scoped>
.col-gap { margin-bottom: 16px; }
.profile-card { text-align: center; }
.profile-card h2 { margin: 16px 0 10px; }
.big-avatar { background: var(--gradient); color: #fff; font-size: 36px; font-weight: 800; }
.profile-desc { margin-top: 20px; text-align: left; }
</style>
