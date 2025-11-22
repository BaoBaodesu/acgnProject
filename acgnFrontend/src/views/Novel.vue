<!-- src/views/Novel.vue：轻小说首页 -->
<template>
  <div class="min-h-screen bg-slate-950 text-gray-100">
    <div class="max-w-6xl mx-auto px-4 py-6 space-y-6">
      <!-- 顶部标题 + 导航 -->
      <header class="space-y-3">
        <div class="flex items-center justify-between">
          <div>
            <h1 class="text-2xl font-semibold">小说</h1>
            <p class="mt-1 text-sm text-gray-400">
              轻小说 / 网文阅读专区，支持书架、最近更新、新作小说等功能。
            </p>
          </div>

          <!-- 简单入口按钮 -->
          <button
              type="button"
              class="hidden sm:inline-flex items-center rounded-full border border-gray-500/60
                   px-4 py-1.5 text-xs text-gray-100 hover:bg-gray-800 transition"
              @click="goAllNovel"
          >
            前往全部小说
          </button>
        </div>

        <!-- 模块导航提示（非必须，可删掉） -->
        <nav
            class="flex flex-wrap items-center gap-2 rounded-full bg-slate-900/70 px-3 py-2 text-xs text-gray-300"
        >
          <span class="text-gray-500">模块：</span>
          <button
              type="button"
              class="rounded-full bg-slate-800 px-3 py-1"
          >
            我的书架
          </button>
          <button
              type="button"
              class="rounded-full bg-slate-800 px-3 py-1"
          >
            最近更新
          </button>
          <button
              type="button"
              class="rounded-full bg-slate-800 px-3 py-1"
          >
            新作小说
          </button>
          <button
              type="button"
              class="rounded-full bg-slate-800 px-3 py-1"
              @click="goAllNovel"
          >
            全部小说
          </button>
        </nav>
      </header>

      <!-- 内容区：三块模块 -->

      <!-- 1. 我的小说书架 -->
      <section class="rounded-2xl bg-slate-900/80 p-4 shadow-sm border border-slate-800">
        <FollowNovel @enter="goNovelDetail" />
      </section>

      <!-- 2. 最近更新小说 -->
      <section class="rounded-2xl bg-slate-900/80 p-4 shadow-sm border border-slate-800">
        <RecentUpdateNovel @enter="goNovelDetail" @range-change="handleRecentRangeChange" />
      </section>

      <!-- 3. 新作小说 / 新书上架 -->
      <section class="rounded-2xl bg-slate-900/80 p-4 shadow-sm border border-slate-800">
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

// 前往新作小说更多页面（这里示例直接跳转到全部小说并带上查询参数）
const goNewNovelPage = (payload) => {
  const query = {}
  if (payload?.season) query.season = payload.season
  if (payload?.seriesType && payload.seriesType !== 'all') {
    query.seriesType = payload.seriesType
  }
  router.push({ path: '/novel/all', query })
}

// 下面这几个回调先预留出来，后端接入时可以在这里触发请求

// 切换最近更新的时间范围（近 7 日 / 近 30 日）
const handleRecentRangeChange = (range) => {
  // 例如：根据 range 去请求 /novel/recent?range=7d 或 30d
  // console.log('recent range change:', range)
}

// 新作小说切换季度
const handleSeasonChange = (season) => {
  // 例如：根据 season 请求 /novel/new-season?season=2025Q4
  // console.log('season change:', season)
}

// 新作小说切换新作 / 续作
const handleSeriesTypeChange = (type) => {
  // 例如：根据 type 刷新新作列表
  // console.log('series type change:', type)
}
</script>
