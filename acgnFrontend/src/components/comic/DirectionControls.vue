<template>
  <div class="py-2 px-4 bg-gray-100 rounded-md flex items-center gap-2">
    <label class="text-sm font-medium">阅读方向：</label>
    <select v-model="localDirection" @change="emitChange" class="border rounded px-2 py-1">
      <option value="VERTICAL">纵向滚动</option>
      <option value="LTR">左 → 右</option>
      <option value="RTL">右 → 左</option>
    </select>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'

const props = defineProps({
  modelValue: { type: String, default: 'RTL' }
})
const emit = defineEmits(['update:modelValue'])

const localDirection = ref(props.modelValue)

watch(() => props.modelValue, val => {
  localDirection.value = val
})

function emitChange() {
  emit('update:modelValue', localDirection.value)
}
</script>

<style scoped>
/* 无需额外样式，Tailwind 已覆盖 */
</style>
