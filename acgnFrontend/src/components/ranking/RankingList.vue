<template>
  <div class="space-y-3">
    <article
      v-for="item in items"
      :key="item.contentId"
      class="cursor-pointer rounded-lg border border-gray-200 bg-white p-3 transition hover:bg-gray-50 dark:border-gray-700 dark:bg-gray-900 dark:hover:bg-gray-800"
      role="button"
      tabindex="0"
      @click="emitItemClick(item)"
      @keydown.enter.prevent="emitItemClick(item)"
      @keydown.space.prevent="emitItemClick(item)"
    >
      <div class="flex items-center gap-3">
        <div class="flex h-8 w-8 flex-shrink-0 items-center justify-center">
          <span
            class="text-lg font-bold"
            :class="{
              'text-yellow-500': item.rank === 1,
              'text-gray-400': item.rank === 2,
              'text-orange-600': item.rank === 3,
              'text-gray-600 dark:text-gray-400': item.rank > 3
            }"
          >
            {{ item.rank }}
          </span>
        </div>

        <div class="h-16 w-28 flex-shrink-0 overflow-hidden rounded bg-gray-100 dark:bg-gray-800">
          <img
            :src="resolveCoverUrl(item.coverUrl)"
            :alt="item.title"
            class="h-full w-full object-cover"
          />
        </div>

        <div class="min-w-0 flex-1">
          <p class="truncate text-base font-medium text-gray-900 dark:text-gray-100">{{ item.title }}</p>
          <p class="mt-1 text-sm text-gray-500">{{ item.subTitle || '点击查看详情' }}</p>
          <div class="mt-1 flex gap-3 text-xs text-gray-500">
            <span v-if="item.stat?.view">播放 {{ formatNumber(item.stat.view) }}</span>
            <span v-if="item.stat?.like">点赞 {{ formatNumber(item.stat.like) }}</span>
            <span v-if="item.stat?.collect">收藏 {{ formatNumber(item.stat.collect) }}</span>
            <span v-if="item.stat?.comment">评论 {{ formatNumber(item.stat.comment) }}</span>
          </div>
        </div>

        <div class="flex flex-shrink-0 flex-col items-end gap-1">
          <span class="text-sm font-semibold text-blue-600">{{ formatHighlightValue(item) }}</span>
          <span
            v-if="item.deltaRank !== 0"
            class="text-xs"
            :class="item.deltaRank > 0 ? 'text-green-600' : 'text-red-600'"
          >
            {{ item.deltaRank > 0 ? `↑${item.deltaRank}` : `↓${Math.abs(item.deltaRank)}` }}
          </span>
        </div>
      </div>
    </article>
  </div>
</template>

<script setup lang="ts">
import { defineEmits, defineProps, toRefs } from 'vue'
import { BASE_URL } from '@/api/request'
import { formatHotScoreInt } from '@/utils/hotScore'

interface RankingStat {
  view: number
  like: number
  collect: number
  comment: number
  share: number
}

interface RankingItem {
  rank: number
  contentId: number
  contentType: string
  title: string
  coverUrl: string
  subTitle: string
  stat: RankingStat
  score: number
  deltaRank: number
}

const props = defineProps<{ items: RankingItem[]; metric: string }>()
const emit = defineEmits<{ (e: 'itemClick', item: RankingItem): void }>()

const { items, metric } = toRefs(props)

const emitItemClick = (item: RankingItem) => emit('itemClick', item)

const formatNumber = (num: number): string => {
  const n = Number(num)
  if (Number.isNaN(n) || n < 0) return '0'
  if (n >= 10000) return `${(n / 10000).toFixed(1)}万`
  return String(n)
}

const getHighlightValue = (item: RankingItem): number => {
  if (metric.value === 'score') {
    const score = (item as { score?: number; hotScore?: number }).hotScore ?? item.score
    return Number(score) || 0
  }
  if (metric.value === 'view') return item.stat?.view ?? 0
  if (metric.value === 'like') return item.stat?.like ?? 0
  if (metric.value === 'collect') return item.stat?.collect ?? 0
  if (metric.value === 'comment') return item.stat?.comment ?? 0
  if (metric.value === 'share') return item.stat?.share ?? 0
  const score = (item as { score?: number; hotScore?: number }).hotScore ?? item.score
  return Number(score) || 0
}

const formatHighlightValue = (item: RankingItem): string => {
  const value = getHighlightValue(item)
  if (metric.value === 'score') return formatHotScoreInt(value)
  return value != null && value > 0 ? formatNumber(value) : '0'
}

const resolveCoverUrl = (url: string): string => {
  if (!url) return '/cover/demo.jpg'
  return /^https?:\/\//i.test(url) ? url : `${BASE_URL}${url}`
}
</script>
