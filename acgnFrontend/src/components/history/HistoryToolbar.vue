<template>
  <div class="rounded-xl border border-gray-200 dark:border-gray-700 bg-white dark:bg-gray-900 shadow-sm p-4 space-y-4">
    <div class="flex items-center gap-2">
      <input
          v-model="searchInput"
          type="text"
          placeholder="搜索观看记录"
          class="flex-1 px-3 py-2 text-sm rounded-lg border border-gray-200 dark:border-gray-700 bg-white dark:bg-gray-800 text-gray-800 dark:text-gray-100 focus:outline-none focus:ring-2 focus:ring-blue-500"
          @keyup.enter="emitSearch"
      />
      <button
          type="button"
          class="px-3 py-2 text-sm font-medium text-white bg-blue-600 rounded-lg hover:bg-blue-700"
          @click="emitSearch"
      >
        搜索
      </button>
    </div>

    <div class="space-y-2 text-sm text-gray-700 dark:text-gray-200">
      <button
          type="button"
          class="w-full flex items-center justify-between px-3 py-2 rounded-lg border border-gray-200 dark:border-gray-700 hover:bg-gray-50 dark:hover:bg-gray-800"
          @click="emitTogglePause"
      >
        <span>{{ paused ? '已暂停历史记录' : '正在记录历史' }}</span>
        <span class="text-blue-600 text-xs">{{ paused ? '恢复' : '暂停' }}</span>
      </button>

      <button
          type="button"
          class="w-full flex items-center justify-between px-3 py-2 rounded-lg border border-gray-200 dark:border-gray-700 hover:bg-gray-50 dark:hover:bg-gray-800 text-red-600"
          @click="emitClearAll"
      >
        <span>清空所有历史</span>
        <span class="text-xs">删除</span>
      </button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, toRefs } from 'vue'

const props = defineProps<{ paused: boolean }>()
const emit = defineEmits<{ (e: 'search', keyword: string): void; (e: 'clearAll'): void; (e: 'togglePause'): void }>()

const { paused } = toRefs(props)

const searchInput = ref('')

const emitSearch = () => {
  emit('search', searchInput.value.trim())
}

const emitClearAll = () => emit('clearAll')
const emitTogglePause = () => emit('togglePause')
</script>