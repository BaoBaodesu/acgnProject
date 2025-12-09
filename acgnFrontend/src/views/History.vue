<template>
  <main class="w-full flex justify-center pt-6 pb-12 bg-gray-50 dark:bg-gray-950">
    <div class="max-w-6xl w-full px-4 lg:px-6 xl:px-8">
      <div class="flex flex-col gap-2">
        <div class="flex items-start justify-between gap-4">
          <div class="flex-1 min-w-0">
            <h1 class="text-3xl font-bold tracking-tight text-gray-900 dark:text-gray-100">观看记录</h1>
            <p v-if="activeType !== 'all'" class="mt-1 text-sm text-gray-500">
              当前筛选：{{ activeTypeLabel }}
            </p>
          </div>
        </div>

        <div class="flex justify-between items-center mt-4 gap-4">
          <div class="flex-1 min-w-0">
            <HistoryFilterTabs v-model="activeType" @update:modelValue="handleTypeChange" />
          </div>
          <div class="w-72 lg:hidden">
            <HistoryToolbar
                :paused="paused"
                @search="handleSearch"
                @clearAll="handleClearAll"
                @togglePause="handleTogglePause"
            />
          </div>
        </div>
      </div>

      <div class="mt-6 flex flex-col lg:flex-row gap-8">
        <div class="flex-1 min-w-0 space-y-6">
          <div v-if="loading" class="text-center text-gray-500 py-8">正在加载...</div>

          <div
              v-else-if="isEmpty"
              class="rounded-xl border border-dashed border-gray-200 dark:border-gray-700 bg-white dark:bg-gray-900 p-8 text-center space-y-3"
          >
            <p class="text-lg font-medium text-gray-900 dark:text-gray-100">还没有任何观看记录</p>
            <p class="text-sm text-gray-500">去首页或推荐页看看，开始你的探索</p>
            <button
                type="button"
                class="px-4 py-2 text-sm font-medium text-white bg-blue-600 rounded-lg hover:bg-blue-700"
                @click="goHome"
            >
              返回首页
            </button>
          </div>

          <template v-else>
            <HistoryDateGroup
                v-for="group in groups"
                :key="group.date"
                :date="group.date"
                :display-label="group.displayLabel"
                :items="group.items"
                @itemClick="handleItemClick"
                @removeItem="handleRemoveItem"
            />

            <div class="flex justify-center">
              <button
                  v-if="hasMore"
                  type="button"
                  class="px-5 py-2 rounded-lg bg-blue-600 text-white font-medium hover:bg-blue-700 disabled:opacity-60"
                  :disabled="loadingMore"
                  @click="handleLoadMore"
              >
                {{ loadingMore ? '正在加载…' : '加载更多' }}
              </button>
              <p v-else class="text-sm text-gray-500" v-if="initialized">没有更多了</p>
            </div>
          </template>
        </div>

        <div class="w-72 shrink-0 hidden lg:block">
          <HistoryToolbar
              :paused="paused"
              @search="handleSearch"
              @clearAll="handleClearAll"
              @togglePause="handleTogglePause"
          />
        </div>
      </div>
    </div>
  </main>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/api/request'
import HistoryFilterTabs from '@/components/history/HistoryFilterTabs.vue'
import HistoryToolbar from '@/components/history/HistoryToolbar.vue'
import HistoryDateGroup from '@/components/history/HistoryDateGroup.vue'
import type { HistoryGroup, HistoryRecord, HistoryResponse } from '@/types/history'

type HistoryType = 'all' | 'anime' | 'comic' | 'novel' | 'music' | 'game'

const CONTENT_TYPE_ROUTE: Record<number, string> = {
  1: '/video',
  2: '/comic',
  3: '/novel',
  4: '/game',
  5: '/music',
  6: '/video',
}

const router = useRouter()
const route = useRoute()

const activeType = ref<HistoryType>('all')
const keyword = ref<string>('')
const groups = ref<HistoryGroup[]>([])
const loading = ref<boolean>(false)
const loadingMore = ref<boolean>(false)
const hasMore = ref<boolean>(false)
const page = ref<number>(1)
const size = ref<number>(20)
const paused = ref<boolean>(false)
const initialized = ref<boolean>(false)

const activeTypeLabel = computed(() => {
  const map: Record<HistoryType, string> = {
    all: '全部',
    anime: '番剧',
    comic: '漫画',
    novel: '小说',
    music: '音乐',
    game: '游戏',
  }
  return map[activeType.value]
})

const isEmpty = computed(() => !loading.value && groups.value.length === 0)

onMounted(() => {
  const typeFromQuery = (route.query.type as HistoryType) || 'all'
  if (['all', 'anime', 'comic', 'novel', 'music', 'game'].includes(typeFromQuery)) {
    activeType.value = typeFromQuery
  }
  if (typeof route.query.keyword === 'string') {
    keyword.value = route.query.keyword
  }
  fetchStatus()
  fetchHistory(true)
})

const syncQuery = () => {
  router.replace({
    query: {
      ...route.query,
      type: activeType.value !== 'all' ? activeType.value : undefined,
      keyword: keyword.value || undefined,
    },
  })
}

const fetchStatus = async () => {
  try {
    const resp = await request.get<{ paused: boolean }>('/history/status')
    paused.value = !!resp?.paused
  } catch (error) {
    paused.value = false
  }
}

const fetchHistory = async (reset = false) => {
  if (loading.value || loadingMore.value) return
  if (reset) {
    page.value = 1
    groups.value = []
    hasMore.value = false
    loading.value = true
  } else {
    loadingMore.value = true
  }

  try {
    const resp = await request.get<HistoryResponse>('/history', {
      params: {
        type: activeType.value,
        keyword: keyword.value || undefined,
        page: page.value,
        size: size.value,
      },
    })

    const incoming = resp?.groups ?? []

    if (reset) {
      groups.value = incoming
    } else if (incoming.length) {
      const merged = [...groups.value]
      const lastGroup = merged[merged.length - 1]
      const firstIncoming = incoming[0]

      if (lastGroup && lastGroup.date === firstIncoming.date) {
        merged[merged.length - 1] = {
          ...lastGroup,
          items: [...lastGroup.items, ...firstIncoming.items],
        }
        merged.push(...incoming.slice(1))
      } else {
        merged.push(...incoming)
      }

      groups.value = merged
    }

    hasMore.value = !!resp?.hasMore
  } catch (error) {
    ElMessage.error('获取历史记录失败')
    if (!reset) {
      page.value = Math.max(1, page.value - 1)
    }
  } finally {
    loading.value = false
    loadingMore.value = false
    initialized.value = true
  }
}

const handleTypeChange = (value: HistoryType) => {
  activeType.value = value
  syncQuery()
  fetchHistory(true)
}

const handleSearch = (value: string) => {
  keyword.value = value
  syncQuery()
  fetchHistory(true)
}

const handleClearAll = async () => {
  try {
    await ElMessageBox.confirm('确定清空所有历史记录吗？此操作不可恢复。', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await request.delete('/history/clear')
    groups.value = []
    hasMore.value = false
    ElMessage.success('历史记录已清空')
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('清空历史记录失败')
    }
  }
}

const handleTogglePause = async () => {
  try {
    if (paused.value) {
      await request.post('/history/resume')
    } else {
      await request.post('/history/pause')
    }
    paused.value = !paused.value
    ElMessage.success(paused.value ? '已暂停记录历史' : '已恢复记录历史')
  } catch (error) {
    ElMessage.error('操作失败，请稍后重试')
  }
}

const handleLoadMore = async () => {
  if (loading.value || loadingMore.value || !hasMore.value) return
  page.value += 1
  await fetchHistory(false)
}

const handleItemClick = (record: HistoryRecord) => {
  const preferVideoRoute = record.contentType === 6 || record.extra?.episodeNo !== undefined
  const basePath = preferVideoRoute ? '/video' : CONTENT_TYPE_ROUTE[record.contentType] || '/video'
  if (!basePath) return
  const query: Record<string, string | number> = {}
  if (record.extra?.episodeNo !== undefined) query.episode = record.extra.episodeNo
  if (record.extra?.chapterTitle) query.chapter = record.extra.chapterTitle
  if (record.extra?.pageNo !== undefined) query.page = record.extra.pageNo
  if (record.extra?.artist) query.artist = record.extra.artist
  if (record.extra?.gamePlatform?.length) query.platform = record.extra.gamePlatform.join(',')

  router.push({ path: `${basePath}/${record.contentId}`, query })
}

const handleRemoveItem = async (historyId: number) => {
  try {
    await request.delete(`/history/${historyId}`)
    const updated: HistoryGroup[] = []
    groups.value.forEach((group) => {
      const filteredItems = group.items.filter((item) => item.historyId !== historyId)
      if (filteredItems.length) {
        updated.push({ ...group, items: filteredItems })
      }
    })
    groups.value = updated
    ElMessage.success('已删除该条历史')
  } catch (error) {
    ElMessage.error('删除失败，请稍后重试')
  }
}

const goHome = () => router.push('/home')
</script>
