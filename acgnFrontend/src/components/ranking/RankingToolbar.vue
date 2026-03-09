<template>
  <div class="rounded-xl border border-gray-200 dark:border-gray-700 bg-white dark:bg-gray-900 shadow-sm p-4 space-y-4">
    <div class="space-y-2">
      <h3 class="text-sm font-semibold text-gray-900 dark:text-gray-100">时间范围</h3>
      <div class="flex flex-col gap-1">
        <button
          v-for="p in periods"
          :key="p.value"
          type="button"
          class="w-full px-3 py-2 text-sm rounded-lg border transition-colors text-left"
          :class="p.value === period
            ? 'bg-blue-600 text-white border-blue-600'
            : 'bg-white dark:bg-gray-800 text-gray-700 dark:text-gray-200 border-gray-200 dark:border-gray-700 hover:bg-gray-50 dark:hover:bg-gray-700'"
          @click="emitPeriodChange(p.value)"
        >
          {{ p.label }}
        </button>
      </div>
    </div>

    <div class="space-y-2">
      <h3 class="text-sm font-semibold text-gray-900 dark:text-gray-100">排序指标</h3>
      <div class="flex flex-col gap-1">
        <button
          v-for="m in metrics"
          :key="m.value"
          type="button"
          class="w-full px-3 py-2 text-sm rounded-lg border transition-colors text-left"
          :class="m.value === metric
            ? 'bg-blue-600 text-white border-blue-600'
            : 'bg-white dark:bg-gray-800 text-gray-700 dark:text-gray-200 border-gray-200 dark:border-gray-700 hover:bg-gray-50 dark:hover:bg-gray-700'"
          @click="emitMetricChange(m.value)"
        >
          {{ m.label }}
        </button>
      </div>
    </div>

    <div class="space-y-2">
      <h3 class="text-sm font-semibold text-gray-900 dark:text-gray-100">排序方向</h3>
      <div class="flex gap-1">
        <button
          type="button"
          class="flex-1 px-3 py-2 text-sm rounded-lg border transition-colors"
          :class="order === 'desc'
            ? 'bg-blue-600 text-white border-blue-600'
            : 'bg-white dark:bg-gray-800 text-gray-700 dark:text-gray-200 border-gray-200 dark:border-gray-700 hover:bg-gray-50 dark:hover:bg-gray-700'"
          @click="emitOrderChange('desc')"
        >
          降序
        </button>
        <button
          type="button"
          class="flex-1 px-3 py-2 text-sm rounded-lg border transition-colors"
          :class="order === 'asc'
            ? 'bg-blue-600 text-white border-blue-600'
            : 'bg-white dark:bg-gray-800 text-gray-700 dark:text-gray-200 border-gray-200 dark:border-gray-700 hover:bg-gray-50 dark:hover:bg-gray-700'"
          @click="emitOrderChange('asc')"
        >
          升序
        </button>
      </div>
    </div>

    <div class="pt-2 border-t border-gray-200 dark:border-gray-700">
      <p class="text-xs text-gray-500">
        综合得分基于播放、点赞、收藏、评论、分享等行为计算，并结合时间衰减；不同内容类型采用不同权重。
      </p>
    </div>
  </div>
</template>

<script setup lang="ts">
import { toRefs } from 'vue'

const props = defineProps<{ period: string; metric: string; order: string }>()
const emit = defineEmits<{
  (e: 'update:period', value: string): void
  (e: 'update:metric', value: string): void
  (e: 'update:order', value: string): void
}>()

const { period, metric, order } = toRefs(props)

const periods = [
  { value: '24h', label: '24小时' },
  { value: '7d', label: '7天' },
  { value: '30d', label: '30天' },
  { value: '180d', label: '180天' },
  { value: 'all', label: '全部' },
]

const metrics = [
  { value: 'score', label: '综合得分' },
  { value: 'view', label: '播放量' },
  { value: 'like', label: '点赞数' },
  { value: 'collect', label: '收藏数' },
  { value: 'comment', label: '评论数' },
  { value: 'share', label: '分享数' },
]

const emitPeriodChange = (value: string) => emit('update:period', value)
const emitMetricChange = (value: string) => emit('update:metric', value)
const emitOrderChange = (value: string) => emit('update:order', value)
</script>
