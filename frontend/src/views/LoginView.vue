<template>
  <div class="login-page">
    <el-card class="login-card">
      <h2 class="title">实验室设备管理系统</h2>
      <el-form :model="form" :rules="rules" ref="formRef" label-width="0">
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="用户名" clearable />
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="form.password" type="password" placeholder="密码" show-password
                    @keyup.enter="onSubmit" />
        </el-form-item>
        <el-button type="primary" class="submit" :loading="loading" @click="onSubmit">
          登录
        </el-button>
      </el-form>
      <p class="hint">学生 / 实验室管理员 / 系统管理员使用同一登录入口，系统按角色分配菜单与权限。</p>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'

const router = useRouter()
const formRef = ref()
const loading = ref(false)
const form = reactive({ username: '', password: '' })
const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

async function onSubmit() {
  await formRef.value.validate()
  loading.value = true
  try {
    // TODO: 调用后端登录接口，保存 token 与角色信息
    ElMessage.warning('登录接口尚未接入（项目骨架阶段），先进入仪表盘预览')
    router.push('/dashboard')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
}
.login-card { width: 380px; padding: 12px 8px; }
.title { text-align: center; margin: 8px 0 24px; }
.submit { width: 100%; }
.hint { color: #909399; font-size: 12px; text-align: center; margin-top: 16px; }
</style>
