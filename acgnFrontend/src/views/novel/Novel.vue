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
              class="rounded-full bg-gray-900 text-white px-3 py-1 cursor-pointer transition
                     hover:bg-gray-800 hover:shadow-sm"
          >
            我的书架
          </button>
          <button
              type="button"
              class="rounded-full bg-gray-100 px-3 py-1 text-gray-700 cursor-pointer transition
                     hover:bg-gray-900 hover:text-white hover:shadow-sm"
          >
            最近更新
          </button>
          <button
              type="button"
              class="rounded-full bg-gray-100 px-3 py-1 text-gray-700 cursor-pointer transition
                     hover:bg-gray-900 hover:text-white hover:shadow-sm"
          >
            新作小说
          </button>
          <button
              type="button"
              class="rounded-full bg-gray-100 px-3 py-1 text-gray-700 cursor-pointer transition
                     hover:bg-gray-900 hover:text-white hover:shadow-sm"
              @click="goAllNovel"
          >
            全部小说
          </button>
        </nav>
        <p v-if="isLoading" class="text-xs text-gray-400">
          正在加载小说数据...
        </p>
        <p v-else-if="loadError" class="text-xs text-red-500">
          {{ loadError }}
        </p>
      </header>

      <!-- 内容区：三块模块 -->

      <!-- 1. 我的小说书架（仅登录后显示） -->
      <section
          v-if="isLoggedIn"
          class="rounded-2xl bg-white p-4 shadow-sm border border-gray-200"
      >
        <FollowNovel :list="followList" @enter="goNovelDetail" />
      </section>

      <!-- 2. 每周更新计划 -->
      <section class="rounded-2xl bg-white p-4 shadow-sm border border-gray-200">
        <div class="flex items-center justify-between flex-wrap gap-3 mb-4">
          <h2 class="text-lg font-semibold">每周更新计划</h2>
          <div class="flex flex-wrap gap-2">
            <button
                v-for="day in weekFilters"
                :key="day"
                type="button"
                class="rounded-full px-3 py-1 text-xs border transition"
                :class="day === currentDay ? 'bg-gray-900 text-white border-gray-900' : 'bg-white text-gray-600 border-gray-200 hover:border-gray-400'"
                @click="currentDay = day"
            >
              {{ day }}
            </button>
          </div>
        </div>
        <div v-if="paginatedWeeklySchedule.length" class="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          <div
              v-for="item in paginatedWeeklySchedule"
              :key="item.id + '-' + item.day"
              class="flex items-center gap-4 rounded-xl border border-gray-100 p-3 hover:shadow-sm transition cursor-pointer"
              @click="goNovelDetail(item.id)"
          >
            <img :src="item.cover" alt="" class="h-16 w-12 rounded-lg object-cover bg-gray-100" />
            <div class="flex-1">
              <div class="text-sm font-medium text-gray-900 line-clamp-1">{{ item.title }}</div>
              <div class="text-xs text-gray-500 mt-1">{{ item.day }} {{ item.timeOfDay || '' }}</div>
            </div>
          </div>
        </div>
        <div v-if="totalWeeklyCount > weeklyPageSize" class="mt-4 flex justify-center">
          <el-pagination
              v-model:current-page="weeklyPage"
              :page-size="weeklyPageSize"
              :total="totalWeeklyCount"
              layout="prev, pager, next, jumper"
          />
        </div>
        <div v-else-if="!filteredWeeklySchedule.length" class="text-sm text-gray-400">暂无更新计划</div>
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
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import FollowNovel from '@/components/novel/FollowNovel.vue'
import RecentUpdateNovel from '@/components/novel/RecentUpdateNovel.vue'
import NewSeasonNovel from '@/components/novel/NewSeasonNovel.vue'
import { getNovelPage, resolveCoverUrl } from '@/api/novelApi'
import { fetchMyFollowNovel } from '@/api/novelInteraction'
import { getWeeklySchedule } from '@/api/scheduleApi'
import { useUserStore } from '@/js/user.js'
import { isTokenValid } from '@/js/auth.js'

const router = useRouter()
const userStore = useUserStore()
const isLoggedIn = computed(() => userStore.isLoggedIn || isTokenValid())
const followList = ref([])
const recentUpdates = ref([])
const newSeasonList = ref([])
const weeklySchedule = ref([])
const isLoading = ref(false)
const loadError = ref('')

const statusLabelMap = {
  0: '连载',
  1: '完结',
  2: '下架'
}

const WEEKDAY_LABELS = ['周一', '周二', '周三', '周四', '周五', '周六', '周日']
const FALLBACK_DAY = '全部'
const weekFilters = [FALLBACK_DAY, ...WEEKDAY_LABELS]
const currentDay = ref(FALLBACK_DAY)
const filteredWeeklySchedule = computed(() =>
  currentDay.value === FALLBACK_DAY
    ? weeklySchedule.value
    : weeklySchedule.value.filter(item => item.day === currentDay.value)
)
const weeklyPageSize = 9
const weeklyPage = ref(1)
const totalWeeklyCount = computed(() => filteredWeeklySchedule.value.length)
const paginatedWeeklySchedule = computed(() => {
  const list = filteredWeeklySchedule.value
  const start = (weeklyPage.value - 1) * weeklyPageSize
  return list.slice(start, start + weeklyPageSize)
})
watch(currentDay, () => { weeklyPage.value = 1 })
watch(totalWeeklyCount, (total) => {
  const maxPage = Math.max(1, Math.ceil(total / weeklyPageSize))
  if (weeklyPage.value > maxPage) weeklyPage.value = 1
})

const unwrap = (res) => {
  if (res && typeof res === 'object' && 'code' in res) {
    if (res.code !== 200) throw new Error(res.message || '请求失败')
    return res.data
  }
  return res
}

const formatDateTime = (value) => {
  if (!value) return ''
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return ''
  const pad = (n) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(
      date.getHours()
  )}:${pad(date.getMinutes())}`
}

const formatDate = (value) => {
  if (!value) return ''
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return ''
  const pad = (n) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

const buildChapterLabel = (index) => {
  if (index == null) return ''
  return `第 ${index} 章`
}

const resolveSeason = (value) => {
  if (!value) return ''
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return ''
  const year = date.getFullYear()
  const month = date.getMonth() + 1
  const quarter = Math.ceil(month / 3)
  return `${year}Q${quarter}`
}

const mapNovelCard = (record) => ({
  id: record.id ?? record.novelId,
  cover: resolveCoverUrl(record.coverUrl ?? record.cover ?? ''),
  title: record.title ?? '',
  author: record.author ?? '',
  status: record.status != null ? statusLabelMap[record.status] || '' : '',
  latestChapter: record.latestChapterTitle ?? record.latestChapter ?? '',
  lastRead: record.lastRead ?? '',
  updatedAt: formatDateTime(record.latestUpdateTime ?? record.updateTime),
  wordCount: record.wordCount ?? 0,
  tags: record.tags ?? []
})

const buildGroupLabel = (value) => {
  if (!value) return '更早'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return '更早'
  const today = new Date()
  const startOfToday = new Date(today.getFullYear(), today.getMonth(), today.getDate())
  const startOfYesterday = new Date(startOfToday)
  startOfYesterday.setDate(startOfToday.getDate() - 1)
  if (date >= startOfToday) return '今天'
  if (date >= startOfYesterday) return '昨天'
  return '更早'
}

const loadFollowList = async () => {
  try {
    const res = await fetchMyFollowNovel()
    const data = unwrap(res)
    const items = Array.isArray(data?.items) ? data.items : []
    followList.value = items.map((item) => ({
      id: item.contentId || item.novelId,
      cover: resolveCoverUrl(item.coverUrl ?? ''),
      title: item.title ?? '',
      latestChapter: item.latestChapterIndex ? buildChapterLabel(item.latestChapterIndex) : '',
      lastRead: item.lastReadChapterIndex ? buildChapterLabel(item.lastReadChapterIndex) : '',
      updatedAt: formatDateTime(item.lastUpdateTime)
    }))
  } catch (error) {
    const status = error?.response?.status
    // 未登录用户访问书架：视为空列表，不影响整个轻小说首页加载
    if (status === 401) {
      followList.value = []
      return
    }
    throw error
  }
}

const loadRecentUpdates = async (range = '7d') => {
  const pageSize = range === '30d' ? 30 : 12
  const { items } = await getNovelPage({ page: 1, pageSize, sort: 'latest' })
  recentUpdates.value = items.map((item) => {
    const updateTime = item.latestUpdateTime ?? item.updateTime
    return {
      id: item.id ?? item.novelId,
      title: item.title ?? '',
      latestChapter: item.latestChapterTitle ?? '',
      updatedAt: formatDateTime(updateTime),
      status: item.status != null ? statusLabelMap[item.status] || '' : '',
      updateType: '',
      groupLabel: buildGroupLabel(updateTime),
      groupDate: formatDate(updateTime)
    }
  })
}

const loadNewSeason = async () => {
  const { items } = await getNovelPage({ page: 1, pageSize: 20, sort: 'new' })
  newSeasonList.value = items.map((item) => ({
    ...mapNovelCard(item),
    season: resolveSeason(item.createTime ?? item.latestUpdateTime ?? item.updateTime),
    seriesType: 'new'
  }))
}

const loadWeeklySchedule = async () => {
  const list = await getWeeklySchedule({ type: 'novel' })
  weeklySchedule.value = (Array.isArray(list) ? list : []).map(item => ({
    id: item.contentId || item.id,
    title: item.title || '',
    cover: resolveCoverUrl(item.coverUrl || ''),
    day: WEEKDAY_LABELS[item.weekday] || FALLBACK_DAY,
    timeOfDay: item.timeOfDay || '',
  }))
}

const loadAll = async () => {
  isLoading.value = true
  loadError.value = ''
  try {
    await Promise.all([loadFollowList(), loadRecentUpdates(), loadNewSeason(), loadWeeklySchedule()])
  } catch (error) {
    loadError.value = error?.message || '轻小说数据加载失败'
  } finally {
    isLoading.value = false
  }
}

onMounted(loadAll)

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

const handleRecentRangeChange = (range) => {
  loadRecentUpdates(range)
}

const handleSeasonChange = () => {
  // 目前季节由前端基于更新时间推导
}

const handleSeriesTypeChange = () => {
  // 目前新作/续作由前端字段控制
}
</script>
