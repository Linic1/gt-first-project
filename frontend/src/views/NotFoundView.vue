<template>
  <div class="not-found">
    <div class="code gradient-text">404</div>
    <h1>页面不存在</h1>
    <p class="muted">你访问的页面可能已被移动或删除。</p>
    <div class="actions">
      <el-button type="primary" size="large" @click="$router.push('/dashboard')">返回仪表盘</el-button>
      <el-button size="large" @click="$router.back()">返回上一页</el-button>
    </div>
  </div>
</template>
<style scoped>
.not-found { min-height: 100vh; display: flex; flex-direction: column; align-items: center; justify-content: center; background: var(--bg); padding: 24px; text-align: center; }
.code { font-size: 120px; font-weight: 900; line-height: 1; }
h1 { margin: 12px 0 6px; }
.actions { margin-top: 24px; display: flex; gap: 12px; }
</style>
