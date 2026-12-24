<template>
  <el-tag :type="meta.type" effect="light" round>
    <span class="dot" :style="{ background: meta.color }" />{{ meta.label }}
  </el-tag>
</template>
<script setup>
import { computed } from 'vue'
import { statusMeta } from '../utils/constants'
const props = defineProps({ map: { type: Object, required: true }, code: { type: String, default: '' } })
const meta = computed(() => statusMeta(props.map, props.code))
</script>
<style scoped>
.dot { display: inline-block; width: 7px; height: 7px; border-radius: 50%; margin-right: 6px; vertical-align: 1px; }
</style>
