<template>
  <main class="w-full flex justify-center pt-6 pb-12 bg-gray-50 dark:bg-gray-950">
    <div class="max-w-6xl w-full px-4 lg:px-6 xl:px-8">
      <div class="flex flex-col gap-2">
        <div class="flex items-start justify-between gap-4">
          <div class="flex-1 min-w-0">
            <h1 class="text-3xl font-bold tracking-tight text-gray-900 dark:text-gray-100">内容排行</h1>
            <p class="mt-1 text-sm text-gray-500">
              {{ periodLabel }} · {{ metricLabel }} · {{ orderLabel }}
            </p>
          </div>
        </div>

        <div class="flex justify-between items-center mt-4 gap-4">
          <div class="flex-1 min-w-0">
            <RankingFilterTabs v-model="activeType" @update:modelValue="handleTypeChange" />
          </div>
          <div class="w-72 lg:hidden">
            <RankingToolbar
              :period="activePeriod"
              :metric="activeMetric"
              :order="activeOrder"
              @update:period="handlePeriodChange"
              @update:metric="handleMetricChange"
              @update:order="handleOrderChange"
            />
          </div>
        </div>
      </div>

      <div class="mt-6 flex flex-col lg:flex-row gap-8">
        <div class="flex-1 min-w-0">
          <div class="relative min-h-[1000px]">
            <div
              v-if="error"
              class="rounded-xl border border-dashed border-gray-200 dark:border-gray-700 bg-white dark:bg-gray-900 p-8 text-center space-y-3"
            >
              <p class="text-lg font-medium text-gray-900 dark:text-gray-100">加载失败</p>
              <p class="text-sm text-gray-500">{{ error }}</p>
              <button
                type="button"
                class="px-4 py-2 text-sm font-medium text-white bg-blue-600 rounded-lg hover:bg-blue-700"
                @click="fetchData"
              >
                重试
              </button>
            </div>

            <div
              v-else-if="isEmpty"
              class="rounded-xl border border-dashed border-gray-200 dark:border-gray-700 bg-white dark:bg-gray-900 p-8 text-center space-y-3"
            >
              <p class="text-lg font-medium text-gray-900 dark:text-gray-100">暂无排行数据</p>
              <p class="text-sm text-gray-500">该时间段内还没有足够的数据生成排行榜</p>
            </div>

            <template v-else>
              <RankingList :items="items" :metric="activeMetric" @itemClick="handleItemClick" />
              <div class="mt-4 flex items-center justify-between text-sm text-gray-600 dark:text-gray-300">
                <button
                  type="button"
                  class="px-3 py-1 rounded border border-gray-300 dark:border-gray-600 hover:bg-gray-100 dark:hover:bg-gray-800 disabled:opacity-50 disabled:cursor-not-allowed"
                  :disabled="currentPage <= 1 || loading"
                  @click="goPrevPage"
                >
                  上一页
                </button>
                <p>第 {{ currentPage }} / {{ totalPages }} 页 · 共 {{ total }} 条</p>
                <button
                  type="button"
                  class="px-3 py-1 rounded border border-gray-300 dark:border-gray-600 hover:bg-gray-100 dark:hover:bg-gray-800 disabled:opacity-50 disabled:cursor-not-allowed"
                  :disabled="currentPage >= totalPages || loading"
                  @click="goNextPage"
                >
                  下一页
                </button>
              </div>
            </template>

            <div
              v-if="loading"
              class="absolute inset-0 flex items-center justify-center rounded-xl bg-white/70 dark:bg-gray-900/60 backdrop-blur-[1px] text-gray-500"
              aria-live="polite"
            >
              正在加载...
            </div>
          </div>
        </div>

        <div class="w-72 shrink-0 hidden lg:block">
          <RankingToolbar
            :period="activePeriod"
            :metric="activeMetric"
            :order="activeOrder"
            @update:period="handlePeriodChange"
            @update:metric="handleMetricChange"
            @update:order="handleOrderChange"
          />
        </div>
      </div>
    </div>
  </main>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { fetchRankings } from '@/api/rankingApi'
import { fetchTrackDetail } from '@/api/musicApi'
import RankingFilterTabs from '@/components/ranking/RankingFilterTabs.vue'
import RankingToolbar from '@/components/ranking/RankingToolbar.vue'
import RankingList from '@/components/ranking/RankingList.vue'
import { toIdString } from '@/js/id'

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
  albumId?: number | string
  albumContentId?: number | string
}

const router = useRouter()
const route = useRoute()

const activeType = ref<string>('all')
const activePeriod = ref<string>('7d')
const activeMetric = ref<string>('score')
const activeOrder = ref<string>('desc')
const items = ref<RankingItem[]>([])
const loading = ref<boolean>(false)
const error = ref<string>('')
const currentPage = ref<number>(1)
const pageSize = ref<number>(10)
const total = ref<number>(0)

const periodLabel = computed(() => {
  const map: Record<string, string> = {
    '24h': '24小时',
    '7d': '7天',
    '30d': '30天',
    '180d': '180天',
    'all': '全部',
  }
  return map[activePeriod.value] || '7天'
})

const metricLabel = computed(() => {
  const map: Record<string, string> = {
    score: '综合得分',
    view: '播放量',
    like: '点赞数',
    collect: '收藏数',
    comment: '评论数',
    share: '分享数',
  }
  return map[activeMetric.value] || '综合得分'
})

const orderLabel = computed(() => activeOrder.value === 'asc' ? '升序' : '降序')

const isEmpty = computed(() => !loading.value && !error.value && items.value.length === 0)

const totalPages = computed(() => {
  if (total.value <= 0 || pageSize.value <= 0) return 1
  return Math.max(1, Math.ceil(total.value / pageSize.value))
})

onMounted(() => {
  const typeFromQuery = (route.query.type as string) || 'all'
  const periodFromQuery = (route.query.period as string) || '7d'
  const metricFromQuery = (route.query.metric as string) || 'score'
  const orderFromQuery = (route.query.order as string) || 'desc'

  if (['all', 'anime', 'comic', 'novel', 'game', 'music'].includes(typeFromQuery)) {
    activeType.value = typeFromQuery
  }
  if (['24h', '7d', '30d', '180d', 'all'].includes(periodFromQuery)) {
    activePeriod.value = periodFromQuery
  }
  if (['score', 'view', 'like', 'collect', 'comment', 'share'].includes(metricFromQuery)) {
    activeMetric.value = metricFromQuery
  }
  if (['asc', 'desc'].includes(orderFromQuery)) {
    activeOrder.value = orderFromQuery
  }

  fetchData()
})

const syncQuery = () => {
  router.replace({
    query: {
      type: activeType.value !== 'all' ? activeType.value : undefined,
      period: activePeriod.value !== '7d' ? activePeriod.value : undefined,
      metric: activeMetric.value !== 'score' ? activeMetric.value : undefined,
      order: activeOrder.value !== 'desc' ? activeOrder.value : undefined,
    },
  })
}

const fetchData = async () => {
  loading.value = true
  error.value = ''

  try {
    const resp = await fetchRankings({
      type: activeType.value,
      period: activePeriod.value,
      metric: activeMetric.value,
      order: activeOrder.value,
      page: currentPage.value,
      size: pageSize.value,
    })

    if (resp?.code && resp.code !== 200) {
      error.value = resp?.message || '获取排行榜失败'
      items.value = []
      total.value = 0
      return
    }

    const payload = resp?.data ?? resp
    items.value = payload?.items || []
    if (typeof payload?.page === 'number') {
      currentPage.value = payload.page
    }
    if (typeof payload?.size === 'number') {
      pageSize.value = payload.size
    }
    if (typeof payload?.total === 'number') {
      total.value = payload.total
    } else {
      total.value = items.value.length
    }
  } catch (err: any) {
    error.value = err?.message || '网络请求失败'
    items.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

const handleTypeChange = (value: string) => {
  activeType.value = value
  currentPage.value = 1
  syncQuery()
  fetchData()
}

const handlePeriodChange = (value: string) => {
  activePeriod.value = value
  currentPage.value = 1
  syncQuery()
  fetchData()
}

const handleMetricChange = (value: string) => {
  activeMetric.value = value
  currentPage.value = 1
  syncQuery()
  fetchData()
}

const handleOrderChange = (value: string) => {
  activeOrder.value = value
  currentPage.value = 1
  syncQuery()
  fetchData()
}

const goPrevPage = () => {
  if (currentPage.value <= 1 || loading.value) return
  currentPage.value -= 1
  fetchData()
}

const goNextPage = () => {
  if (currentPage.value >= totalPages.value || loading.value) return
  currentPage.value += 1
  fetchData()
}

const resolvePayload = (response: any) => response?.data?.data ?? response?.data ?? response

const resolveMusicAlbumId = async (item: RankingItem): Promise<string> => {
  const fromItem = toIdString(item.albumContentId ?? item.albumId)
  if (fromItem) return fromItem

  const trackId = toIdString(item.contentId)
  if (!trackId) return ''

  try {
    const response = await fetchTrackDetail(trackId)
    const detail = resolvePayload(response)
    return toIdString(detail?.albumContentId ?? detail?.albumId) || trackId
  } catch {
    return trackId
  }
}

const handleItemClick = async (item: RankingItem) => {
  const id = toIdString(item.contentId)
  if (!id) return

  if (item.contentType === 'music') {
    const albumId = await resolveMusicAlbumId(item)
    if (!albumId) return
    router.push({
      name: 'musicAlbumDetail',
      params: { id: albumId },
    })
    return
  }

  const routeNameMap: Record<string, string> = {
    anime: 'AnimeDetail',
    comic: 'ComicDetail',
    novel: 'NovelDetail',
    game: 'GameDetail',
  }

  const routeName = routeNameMap[item.contentType]
  if (routeName) {
    router.push({ name: routeName, params: { id } })
    return
  }

  router.push(`/player/${id}`)
}
</script>
