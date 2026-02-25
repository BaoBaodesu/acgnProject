<template>
  <main class="w-full flex justify-center pt-6 pb-12 bg-gray-50 dark:bg-gray-950">
    <div class="max-w-6xl w-full px-4 lg:px-6 xl:px-8">
      <div class="flex flex-col gap-2">
        <div class="flex items-start justify-between gap-4">
          <div class="flex-1 min-w-0">
            <h1 class="text-3xl font-bold tracking-tight text-gray-900 dark:text-gray-100">内容排行</h1>
            <p class="mt-1 text-sm text-gray-500">
              {{ periodLabel }} · {{ metricLabel }}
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
                @update:period="handlePeriodChange"
                @update:metric="handleMetricChange"
            />
          </div>
        </div>
      </div>

      <div class="mt-6 flex flex-col lg:flex-row gap-8">
        <div class="flex-1 min-w-0 space-y-6">
          <div v-if="loading" class="text-center text-gray-500 py-8">正在加载...</div>

          <div
              v-else-if="error"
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
          </template>
        </div>

        <div class="w-72 shrink-0 hidden lg:block">
          <RankingToolbar
              :period="activePeriod"
              :metric="activeMetric"
              @update:period="handlePeriodChange"
              @update:metric="handleMetricChange"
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
}

const router = useRouter()
const route = useRoute()

const activeType = ref<string>('all')
const activePeriod = ref<string>('7d')
const activeMetric = ref<string>('score')
const items = ref<RankingItem[]>([])
const loading = ref<boolean>(false)
const error = ref<string>('')

const periodLabel = computed(() => {
  const map: Record<string, string> = {
    '24h': '24小时',
    '7d': '7天',
    '30d': '30天',
    '180d': '180天',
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

const isEmpty = computed(() => !loading.value && !error.value && items.value.length === 0)

onMounted(() => {
  const typeFromQuery = (route.query.type as string) || 'all'
  const periodFromQuery = (route.query.period as string) || '7d'
  const metricFromQuery = (route.query.metric as string) || 'score'

  if (['all', 'anime', 'comic', 'novel', 'music'].includes(typeFromQuery)) {
    activeType.value = typeFromQuery
  }
  if (['24h', '7d', '30d', '180d'].includes(periodFromQuery)) {
    activePeriod.value = periodFromQuery
  }
  if (['score', 'view', 'like', 'collect', 'comment', 'share'].includes(metricFromQuery)) {
    activeMetric.value = metricFromQuery
  }

  fetchData()
})

const syncQuery = () => {
  router.replace({
    query: {
      type: activeType.value !== 'all' ? activeType.value : undefined,
      period: activePeriod.value !== '7d' ? activePeriod.value : undefined,
      metric: activeMetric.value !== 'score' ? activeMetric.value : undefined,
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
      limit: 100,
    })

    if (resp?.code && resp.code !== 200) {
      error.value = resp?.message || '获取排行榜失败'
      items.value = []
      return
    }

    const payload = resp?.data ?? resp
    items.value = payload?.items || []
  } catch (err: any) {
    error.value = err?.message || '网络请求失败'
    items.value = []
  } finally {
    loading.value = false
  }
}

const handleTypeChange = (value: string) => {
  activeType.value = value
  syncQuery()
  fetchData()
}

const handlePeriodChange = (value: string) => {
  activePeriod.value = value
  syncQuery()
  fetchData()
}

const handleMetricChange = (value: string) => {
  activeMetric.value = value
  syncQuery()
  fetchData()
}

const handleItemClick = (item: RankingItem) => {
  const id = toIdString(item.contentId)
  if (!id) return

  // 音乐：统一跳转到专辑详情页
  if (item.contentType === 'music') {
    router.push({
      name: 'musicAlbumDetail',
      params: { id },
      query: item.title ? { title: item.title } : undefined,
    })
    return
  }

  const typeMap: Record<string, string> = {
    anime: '/player',
    comic: '/comic',
    novel: '/novel',
  }
  const basePath = typeMap[item.contentType] || '/player'
  router.push(`${basePath}/${id}`)
}
</script>