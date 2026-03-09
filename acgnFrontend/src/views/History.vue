<template>
  <main class="w-full flex justify-center pt-6 pb-12 bg-gray-50 dark:bg-gray-950">
    <div class="max-w-6xl w-full px-4 lg:px-6 xl:px-8">
      <div class="flex flex-col gap-2">
        <div class="flex items-start justify-between gap-4">
          <div class="flex-1 min-w-0">
            <h1 class="text-3xl font-bold tracking-tight text-gray-900 dark:text-gray-100">瑙傜湅璁板綍</h1>
            <p v-if="activeType !== 'all'" class="mt-1 text-sm text-gray-500">
              褰撳墠绛涢€夛細{{ activeTypeLabel }}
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
        <div class="flex-1 min-w-0">
          <div class="relative min-h-[1000px]">
            <div
              v-if="isEmpty"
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
                  {{ loadingMore ? '正在加载...' : '加载更多' }}
                </button>
                <p v-else class="text-sm text-gray-500" v-if="initialized">没有更多了</p>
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
import {
  clearHistory as clearHistoryApi,
  deleteHistoryItem,
  fetchHistory as fetchHistoryApi,
  getHistoryStatus,
  pauseHistory,
  resumeHistory,
  setHistoryPreference,
} from '@/api/historyApi'
import HistoryFilterTabs from '@/components/history/HistoryFilterTabs.vue'
import HistoryToolbar from '@/components/history/HistoryToolbar.vue'
import HistoryDateGroup from '@/components/history/HistoryDateGroup.vue'
import type { HistoryGroup, HistoryRecord } from '@/types/history'
import { toIdString } from '@/js/id'

type HistoryType = 'all' | 'anime' | 'comic' | 'novel' | 'music' | 'game'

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
const fetchError = ref<boolean>(false)

const activeTypeLabel = computed(() => {
  const map: Record<HistoryType, string> = {
    all: '鍏ㄩ儴',
    anime: '鐣墽',
    comic: '婕敾',
    novel: '灏忚',
    music: '闊充箰',
    game: '娓告垙',
  }
  return map[activeType.value]
})

const isEmpty = computed(() => !loading.value && !fetchError.value && groups.value.length === 0)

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
    const resp = await getHistoryStatus()
    if (resp?.paused != null) {
      paused.value = !!resp?.paused
      setHistoryPreference(paused.value)
    } else {
      paused.value = false
      setHistoryPreference(false)
    }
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
    fetchError.value = false
    const resp = await fetchHistoryApi({
      type: activeType.value,
      keyword: keyword.value || undefined,
      page: page.value,
      size: size.value,
    })

    if (resp?.code != null && resp.code !== 200) {
      fetchError.value = true
      ElMessage.error(resp?.message || '获取历史记录失败')
      if (!reset) {
        page.value = Math.max(1, page.value - 1)
      }
      return
    }

    const payload = resp?.data ?? resp
    const incoming = payload?.groups ?? []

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

    hasMore.value = !!payload?.hasMore
  } catch (error) {
    fetchError.value = true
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
    await clearHistoryApi()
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
      await resumeHistory()
    } else {
      await pauseHistory()
    }
    paused.value = !paused.value
    setHistoryPreference(paused.value)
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
  const contentId = toIdString(record.contentId)
  if (!contentId) return

  if (record.contentType === 6) {
    router.push({ name: 'musicAlbumDetail', params: { id: contentId } })
    return
  }
  if (record.contentType === 5) {
    router.push({ name: 'GameDetail', params: { id: contentId } })
    return
  }
  if (record.contentType === 3) {
    const query: Record<string, string | number> = {}
    if (record.chapterId !== undefined && record.chapterId !== null) {
      query.chapterId = toIdString(record.chapterId)
    }
    if (record.pageNo !== undefined && record.pageNo !== null) {
      query.page = record.pageNo
    }
    router.push({ name: 'ReaderModule', params: { id: contentId }, query })
    return
  }
  if (record.contentType === 4) {
    const query: Record<string, string> = {}
    if (record.chapterId !== undefined && record.chapterId !== null) {
      query.chapterId = toIdString(record.chapterId)
    }
    router.push({ name: 'NovelReader', params: { id: contentId }, query })
    return
  }

  const query: Record<string, string> = {}
  if (record.episodeId !== undefined && record.episodeId !== null) {
    query.episodeId = toIdString(record.episodeId)
  }
  router.push({ name: 'Player', params: { id: contentId }, query })
}

const handleRemoveItem = async (record: HistoryRecord) => {
  try {
    await deleteHistoryItem(toIdString(record.contentId), record.contentType)
    const updated: HistoryGroup[] = []
    groups.value.forEach((group) => {
      const filteredItems = group.items.filter((item) => item.historyId !== record.historyId)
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

