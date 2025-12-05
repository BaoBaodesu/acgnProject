<template>
  <section class="w-full py-8">
    <!-- 标题 + Tab + 查看全部 -->
    <div
        class="mb-6 flex flex-col gap-4 px-4 md:flex-row md:items-end md:justify-between md:px-0"
    >
      <div class="flex-1">
        <div class="flex items-center gap-3">
          <div class="h-8 w-1.5 rounded-full bg-red-600" />
          <div>
            <h2 class="text-2xl font-extrabold tracking-tight text-gray-900">
              {{ title }}
            </h2>
            <p
                v-if="subtitle"
                class="mt-0.5 text-sm font-medium text-gray-500"
            >
              {{ subtitle }}
            </p>
          </div>
        </div>
      </div>

      <div
          v-if="tabs && tabs.length > 0"
          class="flex overflow-x-auto pb-1 scrollbar-hide md:pb-0"
      >
        <div class="flex gap-2 rounded-full bg-gray-100 p-1">
          <button
              v-for="tab in tabs"
              :key="tab.value"
              @click="handleTabClick(tab.value)"
              class="whitespace-nowrap rounded-full px-4 py-1.5 text-sm font-bold transition-all duration-200"
              :class="[
              activeTab === tab.value
                ? 'bg-white text-red-600 shadow-sm ring-1 ring-black/5'
                : 'text-gray-500 hover:text-gray-800',
            ]"
          >
            {{ tab.label }}
          </button>
        </div>
      </div>

      <div v-if="moreLink" class="hidden md:block">
        <RouterLink
            :to="moreLink"
            class="group flex items-center gap-1 text-sm font-bold text-red-600 transition-opacity hover:opacity-80"
        >
          查看全部
          <ArrowRightIcon
              class="h-4 w-4 transition-transform group-hover:translate-x-1"
          />
        </RouterLink>
      </div>
    </div>

    <!-- 滚动区 -->
    <div class="group/section relative">
      <!-- 左箭头 -->
      <button
          @click="scroll('left')"
          class="absolute left-0 top-1/2 z-10 hidden -translate-y-1/2 -translate-x-1/2 items-center justify-center rounded-full bg-white/90 p-3 text-gray-800 shadow-lg backdrop-blur-sm transition-all hover:bg-red-600 hover:text-white group-hover/section:flex md:-left-4"
          aria-label="Scroll Left"
      >
        <ChevronLeftIcon class="h-5 w-5" />
      </button>

      <div
          ref="scrollContainer"
          class="flex gap-4 overflow-x-auto px-4 pb-8 pt-2 scrollbar-hide snap-x snap-mandatory md:gap-6 md:px-1"
          style="scroll-behavior: smooth;"
      >
        <!-- 骨架屏 -->
        <template v-if="loading">
          <div
              v-for="i in 5"
              :key="i"
              class="w-[200px] shrink-0 md:w-[260px]"
          >
            <div class="animate-pulse">
              <div class="mb-3 aspect-[3/4] rounded-2xl bg-gray-200" />
              <div class="mb-2 h-4 w-3/4 rounded bg-gray-200" />
              <div class="h-3 w-1/2 rounded bg-gray-200" />
            </div>
          </div>
        </template>

        <!-- 实际内容 -->
        <template v-else>
          <div
              v-for="game in games"
              :key="game.id"
              class="w-[200px] shrink-0 snap-start md:w-[260px]"
          >
            <GameCard
                :game="game"
                layout="grid"
                :show-favorite="true"
                @click="handleCardClick"
                @favorite-toggle="handleFavoriteToggle"
            />
          </div>

          <!-- 查看更多卡片 -->
          <div
              v-if="moreLink"
              class="flex w-[120px] shrink-0 snap-start flex-col items-center justify-center rounded-2xl bg-gray-50 text-gray-400 transition-colors hover:bg-gray-100 md:w-[150px]"
          >
            <RouterLink
                :to="moreLink"
                class="flex h-full w-full flex-col items-center justify-center p-4 text-center"
            >
              <div
                  class="mb-2 rounded-full border-2 border-gray-300 p-3 text-gray-400"
              >
                <ArrowRightIcon class="h-6 w-6" />
              </div>
              <span class="text-sm font-bold text-gray-700">查看更多</span>
            </RouterLink>
          </div>
        </template>

        <!-- 无数据提示 -->
        <div
            v-if="!loading && games.length === 0"
            class="flex h-[300px] w-full items-center justify-center rounded-xl bg-gray-50 text-gray-400"
        >
          <p>暂无相关游戏</p>
        </div>
      </div>

      <!-- 右箭头 -->
      <button
          @click="scroll('right')"
          class="absolute right-0 top-1/2 z-10 hidden -translate-y-1/2 translate-x-1/2 items-center justify-center rounded-full bg-white/90 p-3 text-gray-800 shadow-lg backdrop-blur-sm transition-all hover:bg-red-600 hover:text-white group-hover/section:flex md:-right-4"
          aria-label="Scroll Right"
      >
        <ChevronRightIcon class="h-5 w-5" />
      </button>
    </div>

    <!-- 移动端“查看全部” -->
    <div v-if="moreLink" class="mt-4 text-center md:hidden">
      <RouterLink
          :to="moreLink"
          class="inline-flex items-center gap-1 rounded-full bg-gray-100 px-6 py-2 text-sm font-bold text-gray-700"
      >
        查看全部 {{ title }}
      </RouterLink>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import GameCard from './GameCard.vue'
import {
  ArrowRightIcon,
  ChevronLeftIcon,
  ChevronRightIcon,
} from '@heroicons/vue/24/solid'

// --- 类型定义 ---
interface Platform {
  code: string
  name: string
}

interface GameStats {
  views?: number
  favorites?: number
}

interface GameBrief {
  id: number
  title: string
  coverUrl: string
  releaseDate?: string
  platforms?: Platform[]
  tags?: string[]
  stats?: GameStats
  isFavorited?: boolean
}

interface TabItem {
  label: string
  value: string
}

// --- Props ---
const props = withDefaults(
    defineProps<{
      title: string
      subtitle?: string
      tabs?: TabItem[]
      activeTab?: string
      games: GameBrief[]
      loading?: boolean
      moreLink?: string
    }>(),
    {
      tabs: () => [],
      loading: false,
    },
)

// --- Emits ---
const emit = defineEmits<{
  (e: 'update:activeTab', value: string): void
  (e: 'card-click', id: number): void
  (e: 'favorite-toggle', payload: { id: number; value: boolean }): void
}>()

// --- 滚动逻辑 ---
const scrollContainer = ref<HTMLElement | null>(null)

const scroll = (direction: 'left' | 'right') => {
  if (!scrollContainer.value) return
  const base = scrollContainer.value.clientWidth || 900
  const amount = base * 0.9
  scrollContainer.value.scrollBy({
    left: direction === 'left' ? -amount : amount,
    behavior: 'smooth',
  })
}

// --- 事件处理 ---
const handleTabClick = (value: string) => {
  emit('update:activeTab', value)
}

const handleCardClick = (id: number) => {
  emit('card-click', id)
}

const handleFavoriteToggle = (id: number, value: boolean) => {
  emit('favorite-toggle', { id, value })
}
</script>

<style scoped>
/* 隐藏横向滚动条但保留滚动功能 */
.scrollbar-hide::-webkit-scrollbar {
  display: none;
}
.scrollbar-hide {
  -ms-overflow-style: none;
  scrollbar-width: none;
}
</style>
