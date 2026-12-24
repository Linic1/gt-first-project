<template>
  <el-dialog v-model="visible" title="设备报修" width="520px" destroy-on-close>
    <el-form ref="formRef" :model="form" :rules="rules" label-width="96px">
      <el-form-item v-if="!preset" label="故障设备" prop="equipmentId">
        <el-select v-model="form.equipmentId" filterable placeholder="选择设备" style="width:100%">
          <el-option v-for="e in equipments" :key="e.id" :label="`${e.name}（${e.code}）· ${e.labName}`" :value="e.id" :disabled="e.status === 'SCRAPPED'" />
        </el-select>
      </el-form-item>
      <el-alert v-else type="warning" :closable="false" show-icon class="mb"
        :title="`设备：${preset.name}（${preset.code}）。报修后设备将转为维修中状态。`" />
      <el-form-item label="故障描述" prop="faultDescription">
        <el-input v-model="form.faultDescription" type="textarea" :rows="4" placeholder="请描述故障现象，如：上电无反应、指示灯不亮" maxlength="300" show-word-limit />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="submit">提交报修</el-button>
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
const preset = ref(null)
const equipments = ref([])
const formRef = ref()
const form = reactive({ equipmentId: null, faultDescription: '' })
const rules = {
  equipmentId: [{ required: true, message: '请选择设备', trigger: 'change' }],
  faultDescription: [{ required: true, message: '请描述故障', trigger: 'blur' }]
}
async function open(eq) {
  preset.value = eq || null
  form.equipmentId = eq?.id || null
  form.faultDescription = ''
  visible.value = true
  if (!eq) {
    const res = await api.equipmentPage({ page: 1, size: 200 })
    equipments.value = res.records || []
  }
}
async function submit() {
  await formRef.value.validate()
  submitting.value = true
  try {
    await api.repairCreate({ equipmentId: form.equipmentId, faultDescription: form.faultDescription })
    ElMessage.success('报修已提交，设备已转为维修中')
    visible.value = false
    emit('done')
  } catch (e) { ElMessage.error(e.message) } finally { submitting.value = false }
}
defineExpose({ open })
</script>
<style scoped>.mb { margin-bottom: 16px; }</style>
