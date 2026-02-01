<template>
  <div class="space-y-3">
    <article
        v-for="item in items"
        :key="item.contentId"
        class="p-3 rounded-lg border border-gray-200 dark:border-gray-700 bg-white dark:bg-gray-900
       hover:bg-gray-50 dark:hover:bg-gray-800 transition cursor-pointer"
        role="button"
        tabindex="0"
        @click="emitItemClick(item)"
        @keydown.enter.prevent="emitItemClick(item)"
        @keydown.space.prevent="emitItemClick(item)"
    >
      <div class="flex gap-3 items-center">
        <div class="flex items-center justify-center w-8 h-8 flex-shrink-0">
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

        <div class="w-28 h-16 rounded overflow-hidden bg-gray-100 dark:bg-gray-800 flex-shrink-0">
          <img
              :src="resolveCoverUrl(item.coverUrl)"
              :alt="item.title"
              class="w-full h-full object-cover"
          />
        </div>

        <div class="flex-1 min-w-0">
          <p class="text-base font-medium text-gray-900 dark:text-gray-100 truncate">{{ item.title }}</p>
          <p class="text-sm text-gray-500 mt-1">{{ item.subTitle || '点击查看详情' }}</p>
          <div class="flex gap-3 mt-1 text-xs text-gray-500">
            <span v-if="item.stat.view">播放 {{ formatNumber(item.stat.view) }}</span>
            <span v-if="item.stat.like">点赞 {{ formatNumber(item.stat.like) }}</span>
            <span v-if="item.stat.collect">收藏 {{ formatNumber(item.stat.collect) }}</span>
            <span v-if="item.stat.comment">评论 {{ formatNumber(item.stat.comment) }}</span>
          </div>
        </div>

        <div class="flex flex-col items-end gap-1 flex-shrink-0">
          <span class="text-sm font-semibold text-blue-600">{{ formatNumber(getHighlightValue(item)) }}</span>
          <span v-if="item.deltaRank !== 0" class="text-xs" :class="item.deltaRank > 0 ? 'text-green-600' : 'text-red-600'">
            {{ item.deltaRank > 0 ? `↑${item.deltaRank}` : `↓${Math.abs(item.deltaRank)}` }}
          </span>
        </div>
      </div>
    </article>
  </div>
</template>

<script setup lang="ts">
import { defineProps, defineEmits, toRefs } from 'vue'
import { BASE_URL } from '@/api/request'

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
  if (num >= 10000) return `${(num / 10000).toFixed(1)}万`
  return num.toString()
}

const getHighlightValue = (item: RankingItem): number => {
  if (metric.value === 'score') return item.score
  if (metric.value === 'view') return item.stat.view
  if (metric.value === 'like') return item.stat.like
  if (metric.value === 'collect') return item.stat.collect
  if (metric.value === 'comment') return item.stat.comment
  if (metric.value === 'share') return item.stat.share
  return item.score
}

// 封面完整地址：支持 http/https 或相对路径拼接 BASE_URL
const resolveCoverUrl = (url: string): string => {
  if (!url) return '/covers/demo.jpg'
  return /^https?:\/\//i.test(url) ? url : `${BASE_URL}${url}`
}
</script>