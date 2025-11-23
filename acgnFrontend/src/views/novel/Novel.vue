<!-- src/views/Novel.vue：轻小说首页 -->
<template>
  <!-- 背景改成和番剧类似的浅色 -->
  <div class="min-h-screen bg-gray-100 text-slate-900">
    <div class="max-w-6xl mx-auto px-4 py-6 space-y-6">
      <!-- 顶部标题 + 导航 -->
      <header class="space-y-3">
        <div class="flex items-center justify-between">
          <div>
            <h1 class="text-2xl font-semibold">小说</h1>
            <p class="mt-1 text-sm text-gray-500">
              轻小说 / 网文阅读专区，支持书架、最近更新、新作小说等功能。
            </p>
          </div>

          <!-- 简单入口按钮 -->
          <button
              type="button"
              class="hidden sm:inline-flex items-center rounded-full border border-gray-300
                   px-4 py-1.5 text-xs text-gray-700 bg-white hover:bg-gray-50 transition"
              @click="goAllNovel"
          >
            前往全部小说
          </button>
        </div>

        <!-- 模块导航提示 -->
        <nav
            class="flex flex-wrap items-center gap-2 rounded-full bg-white/90 px-3 py-2 text-xs text-gray-600 shadow-sm border border-gray-200"
        >
          <span class="text-gray-400">模块：</span>
          <button
              type="button"
              class="rounded-full bg-gray-900 text-white px-3 py-1"
          >
            我的书架
          </button>
          <button
              type="button"
              class="rounded-full bg-gray-100 px-3 py-1 text-gray-700"
          >
            最近更新
          </button>
          <button
              type="button"
              class="rounded-full bg-gray-100 px-3 py-1 text-gray-700"
          >
            新作小说
          </button>
          <button
              type="button"
              class="rounded-full bg-gray-100 px-3 py-1 text-gray-700"
              @click="goAllNovel"
          >
            全部小说
          </button>
        </nav>
      </header>

      <!-- 内容区：三块模块 -->

      <!-- 1. 我的小说书架 -->
      <section
          class="rounded-2xl bg-white p-4 shadow-sm border border-gray-200"
      >
        <FollowNovel @enter="goNovelDetail" />
      </section>

      <!-- 2. 最近更新小说 -->
      <section
          class="rounded-2xl bg-white p-4 shadow-sm border border-gray-200"
      >
        <RecentUpdateNovel
            @enter="goNovelDetail"
            @range-change="handleRecentRangeChange"
        />
      </section>

      <!-- 3. 新作小说 / 新书上架 -->
      <section
          class="rounded-2xl bg-white p-4 shadow-sm border border-gray-200"
      >
        <NewSeasonNovel
            @enter="goNovelDetail"
            @more="goNewNovelPage"
            @season-change="handleSeasonChange"
            @series-type-change="handleSeriesTypeChange"
        />
      </section>

      <!-- 全部小说入口（移动端显式按钮） -->
      <div class="flex justify-center pt-2 sm:hidden">
        <button
            type="button"
            class="rounded-full bg-blue-500 px-6 py-2 text-sm font-medium text-white
                 hover:bg-blue-600 active:bg-blue-700 transition"
            @click="goAllNovel"
        >
          查看全部小说
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'
import FollowNovel from '@/components/novel/FollowNovel.vue'
import RecentUpdateNovel from '@/components/novel/RecentUpdateNovel.vue'
import NewSeasonNovel from '@/components/novel/NewSeasonNovel.vue'

const router = useRouter()

// 跳转小说详情 / 阅读页面
const goNovelDetail = (id) => {
  if (!id) return
  router.push(`/novel/${id}`)
}

// 前往全部小说列表页面
const goAllNovel = () => {
  router.push('/novel/all')
}

// 前往新作小说更多页面（示例：跳到全部小说并携带参数）
const goNewNovelPage = (payload) => {
  const query = {}
  if (payload?.season) query.season = payload.season
  if (payload?.seriesType && payload.seriesType !== 'all') {
    query.seriesType = payload.seriesType
  }
  router.push({ path: '/novel/all', query })
}

// 下面这些回调先预留，后面接后端接口可以在这里触发请求

const handleRecentRangeChange = (range) => {
  // TODO: 根据 range 请求最近更新接口
}

const handleSeasonChange = (season) => {
  // TODO: 根据季节请求新作小说接口
}

const handleSeriesTypeChange = (type) => {
  // TODO: 根据新作 / 续作刷新新作列表
}
</script>
