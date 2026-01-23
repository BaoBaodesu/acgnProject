<!-- src/views/Novel.vue：轻小说首页 -->
<template>
  <div class="min-h-screen bg-gray-100 text-slate-900">
    <div class="max-w-7xl mx-auto px-4 py-6 space-y-6">
      <!-- 顶部标题 + 导航 -->
      <header class="space-y-3">
        <div class="flex items-center justify-between">
          <div>
            <h1 class="text-2xl font-semibold">轻小说</h1>
            <p class="mt-1 text-sm text-gray-500">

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
        <FollowNovel :list="followList" @enter="goNovelDetail" />
      </section>

      <!-- 2. 最近更新小说 -->
      <section
          class="rounded-2xl bg-white p-4 shadow-sm border border-gray-200"
      >
        <RecentUpdateNovel
            :list="recentUpdates"
            @enter="goNovelDetail"
            @range-change="handleRecentRangeChange"
        />
      </section>

      <!-- 3. 新作小说 / 新书上架 -->
      <section
          class="rounded-2xl bg-white p-4 shadow-sm border border-gray-200"
      >
        <NewSeasonNovel
            :list="newSeasonList"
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
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import FollowNovel from '@/components/novel/FollowNovel.vue'
import RecentUpdateNovel from '@/components/novel/RecentUpdateNovel.vue'
import NewSeasonNovel from '@/components/novel/NewSeasonNovel.vue'
import { fetchMyFollowNovel } from '@/api/novelInteraction'
import { getNovelPage, toAbsoluteUrl } from '@/api/novelApi.js'

const router = useRouter()
const followList = ref([])
const recentUpdates = ref([])
const newSeasonList = ref([])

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

const formatDate = (val) => {
  if (!val) return ''
  const date = new Date(val)
  if (Number.isNaN(date.getTime())) return String(val)
  return date.toLocaleDateString()
}

const resolveGroupLabel = (val) => {
  if (!val) return { label: '更早', date: '' }
  const date = new Date(val)
  if (Number.isNaN(date.getTime())) return { label: '更早', date: '' }
  const now = new Date()
  const diffDays = Math.floor((now - date) / (24 * 60 * 60 * 1000))
  if (diffDays === 0) return { label: '今天', date: formatDate(val) }
  if (diffDays === 1) return { label: '昨天', date: formatDate(val) }
  return { label: '更早', date: formatDate(val) }
}

const loadFollowList = async () => {
  const res = await fetchMyFollowNovel(1, 12)
  if (res.code !== 200) return
  followList.value = (res.data?.items || []).map((item) => ({
    id: item.novelId || item.contentId,
    title: item.title || '',
    author: '',
    coverUrl: item.coverUrl || '',
    cover: item.coverUrl ? toAbsoluteUrl(item.coverUrl) : '',
    latestChapter: item.latestChapterIndex ? `第 ${item.latestChapterIndex} 章` : '',
    lastRead: item.lastReadChapterIndex ? `第 ${item.lastReadChapterIndex} 章` : '',
    updatedAt: item.lastUpdateTime ? formatDate(item.lastUpdateTime) : '',
    wordCount: 0,
    tags: [],
  }))
}

const loadRecentUpdates = async () => {
  const { items } = await getNovelPage({ page: 1, pageSize: 12, sortBy: 'latest' })
  recentUpdates.value = items.map((item) => {
    const info = resolveGroupLabel(item.latestUpdateTime || item.updateTime)
    return {
      id: item.id,
      title: item.title,
      latestChapter: item.latestChapter || '',
      updatedAt: formatDate(item.latestUpdateTime || item.updateTime),
      status: item.statusLabel || '',
      updateType: '',
      groupLabel: info.label,
      groupDate: info.date,
    }
  })
}

const resolveSeason = (val) => {
  if (!val) return '2025Q1'
  const date = new Date(val)
  const year = date.getFullYear()
  const quarter = Math.floor(date.getMonth() / 3) + 1
  return `${year}Q${quarter}`
}

const loadNewSeason = async () => {
  const { items } = await getNovelPage({ page: 1, pageSize: 12, sortBy: 'latest' })
  newSeasonList.value = items.map((item) => ({
    id: item.id,
    cover: item.cover || (item.coverUrl ? toAbsoluteUrl(item.coverUrl) : ''),
    title: item.title,
    author: item.author,
    status: item.statusLabel || '',
    latestChapter: item.latestChapter || '',
    lastRead: '',
    updatedAt: formatDate(item.latestUpdateTime || item.updateTime),
    wordCount: item.wordCount || 0,
    tags: item.tags || [],
    season: resolveSeason(item.createTime || item.updateTime),
    seriesType: 'new',
  }))
}

onMounted(() => {
  loadFollowList()
  loadRecentUpdates()
  loadNewSeason()
})
</script>
