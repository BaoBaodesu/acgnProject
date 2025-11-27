<template>
  <div class="flex flex-wrap items-center gap-2">
    <button
        v-for="tab in tabs"
        :key="tab.value"
        type="button"
        class="px-3 py-2 rounded-full text-sm font-medium transition-colors border"
        :class="tab.value === modelValue
        ? 'bg-blue-600 text-white border-blue-600 shadow'
        : 'bg-white dark:bg-gray-800 text-gray-700 dark:text-gray-200 border-gray-200 dark:border-gray-700 hover:bg-gray-100 dark:hover:bg-gray-700'"
        @click="selectTab(tab.value)"
    >
      {{ tab.label }}
    </button>
  </div>
</template>

<script setup lang="ts">
import { computed, toRefs } from 'vue'

const props = defineProps<{ modelValue: HistoryType }>()
const emit = defineEmits<{ (e: 'update:modelValue', value: HistoryType): void }>()

type HistoryType = 'all' | 'anime' | 'comic' | 'novel' | 'music' | 'game'

const { modelValue } = toRefs(props)

const tabs = computed(() => ([
  { value: 'all', label: '全部' },
  { value: 'anime', label: '番剧' },
  { value: 'comic', label: '漫画' },
  { value: 'novel', label: '小说' },
  { value: 'music', label: '音乐' },
  { value: 'game', label: '游戏' },
]))

const selectTab = (value: HistoryType) => {
  if (value !== modelValue.value) {
    emit('update:modelValue', value)
  }
}
</script>