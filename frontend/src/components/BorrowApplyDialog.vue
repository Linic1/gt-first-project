<template>
  <el-dialog v-model="visible" title="申请借用设备" width="520px" destroy-on-close>
    <el-alert type="info" :closable="false" show-icon class="mb"
      :title="`设备：${equipment?.name}（${equipment?.code}）· ${equipment?.labName}。提交后待管理员审批，审批通过后请及时领用。`" />
    <el-form ref="formRef" :model="form" :rules="rules" label-width="96px">
      <el-form-item label="应还时间" prop="expectedReturnAt">
        <el-date-picker v-model="form.expectedReturnAt" type="datetime" placeholder="选择应还时间" style="width:100%"
          value-format="YYYY-MM-DDTHH:mm:ss" :disabled-date="d => d.getTime() < Date.now() - 86400000" />
      </el-form-item>
      <el-form-item label="借用用途" prop="purpose">
        <el-input v-model="form.purpose" type="textarea" :rows="3" placeholder="如：数字电路课程设计波形测量" maxlength="200" show-word-limit />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="submit">提交申请</el-button>
    </template>
  </el-dialog>
</template>
<script setup>
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { api } from '../api'
const emit = defineEmits(['done'])
const visible = ref(false)
const submitting = ref(false)
const equipment = ref(null)
const formRef = ref()
const form = reactive({ expectedReturnAt: '', purpose: '' })
const rules = {
  expectedReturnAt: [{ required: true, message: '请选择应还时间', trigger: 'change' }],
  purpose: [{ required: true, message: '请填写借用用途', trigger: 'blur' }]
}
function open(eq) {
  equipment.value = eq
  const d = new Date(Date.now() + 7 * 86400000); d.setHours(17, 0, 0, 0)
  form.expectedReturnAt = d.toISOString().slice(0, 19)
  form.purpose = ''
  visible.value = true
}
async function submit() {
  await formRef.value.validate()
  submitting.value = true
  try {
    await api.borrowApply({ equipmentId: equipment.value.id, expectedReturnAt: form.expectedReturnAt, purpose: form.purpose })
    ElMessage.success('借用申请已提交，等待管理员审批')
    visible.value = false
    emit('done')
  } catch (e) { ElMessage.error(e.message) } finally { submitting.value = false }
}
defineExpose({ open })
</script>
<style scoped>.mb { margin-bottom: 16px; }</style>
