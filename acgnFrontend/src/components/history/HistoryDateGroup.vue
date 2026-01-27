<template>
  <section class="space-y-3">
    <div class="flex items-center gap-2">
      <h3 class="text-xl font-semibold text-gray-900 dark:text-gray-100">{{ displayLabel }}</h3>
      <span class="text-sm text-gray-500">{{ date }}</span>
    </div>

    <div class="space-y-3">
      <article
          v-for="item in items"
          :key="item.historyId"
          class="p-3 rounded-lg border border-gray-200 dark:border-gray-700 bg-white dark:bg-gray-900
         hover:bg-gray-50 dark:hover:bg-gray-800 transition cursor-pointer"
          role="button"
          tabindex="0"
          @click="emitItemClick(item)"
          @keydown.enter.prevent="emitItemClick(item)"
          @keydown.space.prevent="emitItemClick(item)"
      >
        <div class="flex gap-3 items-center">
          <div class="w-28 h-16 rounded overflow-hidden bg-gray-100 dark:bg-gray-800 flex-shrink-0">
            <img
                :src="item.coverUrl || '/covers/demo.jpg'"
                :alt="item.title"
                class="w-full h-full object-cover"
            />
          </div>

          <div class="flex-1 min-w-0">
            <p class="text-base font-medium text-gray-900 dark:text-gray-100 truncate">{{ item.title }}</p>
            <p class="text-sm text-gray-500 mt-1">上次观看：{{ formatTime(item.lastViewedAt) }}</p>
            <div v-if="progressText(item)" class="text-xs text-gray-500 mt-1">
              {{ progressText(item) }}
            </div>
          </div>

          <button
              type="button"
              class="text-sm text-red-600 hover:text-red-700 px-2 py-1 cursor-pointer"
              @click.stop="emitRemove(item)"
          >
            删除
          </button>
        </div>
      </article>
    </div>
  </section>
</template>

<script setup lang="ts">
import { defineProps, defineEmits, toRefs } from 'vue'
import type { HistoryRecord } from '@/types/history'

const props = defineProps<{ date: string; displayLabel: string; items: HistoryRecord[] }>()
const emit = defineEmits<{ (e: 'itemClick', record: HistoryRecord): void; (e: 'removeItem', record: HistoryRecord): void }>()

const { date, displayLabel, items } = toRefs(props)

const emitItemClick = (record: HistoryRecord) => emit('itemClick', record)
const emitRemove = (record: HistoryRecord) => emit('removeItem', record)

const progressText = (record: HistoryRecord) => {
  if (record.totalPages && record.pageNo != null) {
    return `进度：第 ${record.pageNo} 页 / 共 ${record.totalPages} 页`
  }
  if (record.episodeNo != null) {
    return `进度：第 ${record.episodeNo} 集${record.episodeTitle ? ` · ${record.episodeTitle}` : ''}`
  }
  if (record.chapterTitle) {
    return `阅读到：${record.chapterTitle}`
  }
  if (record.chapterIndex != null) {
    return `阅读到第 ${record.chapterIndex} 章`
  }
  if (record.progressValue != null) {
    return `进度值：${record.progressValue}`
  }
  return ''
}

const formatTime = (time: string) => new Date(time).toLocaleString()
</script>
