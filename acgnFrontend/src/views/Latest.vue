<!-- 最近更新页面：按周分组展示番剧/漫画/小说更新 -->
<template>
  <div class="min-h-screen bg-gray-50 font-sans text-gray-800">
    <main class="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      <div class="mb-6">
        <h1 class="text-2xl font-bold text-gray-900">最近更新</h1>
        <p class="mt-1 text-sm text-gray-500">番剧、漫画、轻小说的最新更新，按时间排序</p>
      </div>

      <div v-if="loading" class="flex justify-center py-16">
        <div class="inline-block w-10 h-10 border-4 border-blue-500 border-t-transparent rounded-full animate-spin"></div>
      </div>

      <div v-else-if="loadError" class="rounded-xl bg-red-50 border border-red-200 p-4 text-red-700 text-sm">
        {{ loadError }}
      </div>

      <div v-else class="space-y-8">
        <p v-if="!groupedList.length" class="py-16 text-center text-gray-500">
          暂无更新记录，稍后再来看看吧。
        </p>

        <section
          v-for="group in groupedList"
          :key="group.label"
          class="bg-white rounded-2xl shadow-sm border border-gray-100 overflow-hidden"
        >
          <div class="px-5 py-3 border-b border-gray-100 flex items-center justify-between">
            <span class="text-base font-semibold text-gray-900">{{ group.label }}</span>
            <span class="text-xs text-gray-400">共 {{ group.items.length }} 项更新</span>
          </div>
          <div class="p-4 grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-5 xl:grid-cols-6 gap-4">
            <div
              v-for="item in group.items"
              :key="(item.contentId || item.id) + '-' + (item.updateTime || '')"
              class="group cursor-pointer transform transition-transform duration-200 hover:scale-[1.02]"
              @click="goToContent(item)"
            >
              <div class="aspect-video rounded-lg overflow-hidden mb-2 shadow-inner bg-gray-100">
                <img
                  :src="item.cover || item.coverUrl"
                  class="w-full h-full object-cover"
                  alt=""
                />
              </div>
              <p class="text-xs text-gray-500 mb-0.5">{{ formatContentType(item) }}</p>
              <h3 class="text-sm font-bold text-gray-800 truncate" :title="item.title">
                {{ item.title }}
              </h3>
              <p v-if="item.updateLabel" class="text-xs text-blue-600 mt-0.5">
                {{ item.updateLabel }}
              </p>
              <p class="text-[11px] text-gray-400 mt-0.5">
                {{ formatUpdateTime(item.updateTime) }}
              </p>
            </div>
          </div>
        </section>
      </div>
    </main>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getLatestUpdates } from '@/api/latestApi'
import { toAbsoluteUrl } from '@/api/animeApi'

const router = useRouter()
const list = ref([])
const loading = ref(true)
const loadError = ref('')

const resolveContentId = (item) => item?.contentId ?? item?.id ?? item?.content_id
const resolveChapterId = (item) => item?.chapterId ?? item?.chapter_id
const resolveEpisodeId = (item) => item?.episodeId ?? item?.episode_id
const resolveContentType = (item) => item?.contentType ?? item?.content_type ?? item?.type
const normalizeContentType = (rawType) => {
  if (rawType == null || rawType === '') return null
  const n = Number(rawType)
  if (!Number.isNaN(n)) return n
  const m = { anime: 1, video: 2, comic: 3, novel: 4, game: 5, music: 6 }
  return m[String(rawType).toLowerCase()] ?? null
}
const formatContentType = (item) => {
  const t = normalizeContentType(resolveContentType(item))
  const map = { 1: '番剧', 2: '视频', 3: '漫画', 4: '轻小说', 5: '游戏', 6: '音乐' }
  return map[t] ?? '未知'
}
const formatUpdateTime = (raw) => {
  if (!raw) return ''
  const d = new Date(raw)
  if (Number.isNaN(d.getTime())) return ''
  return d.toLocaleDateString('zh-CN', { month: 'numeric', day: 'numeric', hour: '2-digit', minute: '2-digit' })
}

function getWeekLabel(dateStr) {
  if (!dateStr) return '更早'
  const d = new Date(dateStr)
  if (Number.isNaN(d.getTime())) return '更早'
  const now = new Date()
  const startOfToday = new Date(now.getFullYear(), now.getMonth(), now.getDate())
  const startOfWeek = new Date(startOfToday)
  startOfWeek.setDate(startOfToday.getDate() - startOfToday.getDay() + (startOfToday.getDay() === 0 ? -6 : 1))
  const endOfWeek = new Date(startOfWeek)
  endOfWeek.setDate(startOfWeek.getDate() + 6)
  endOfWeek.setHours(23, 59, 59, 999)

  const itemDate = new Date(d.getFullYear(), d.getMonth(), d.getDate())
  if (itemDate >= startOfWeek && itemDate <= endOfWeek) return '本周'
  const lastWeekStart = new Date(startOfWeek)
  lastWeekStart.setDate(startOfWeek.getDate() - 7)
  const lastWeekEnd = new Date(lastWeekStart)
  lastWeekEnd.setDate(lastWeekStart.getDate() + 6)
  lastWeekEnd.setHours(23, 59, 59, 999)
  if (itemDate >= lastWeekStart && itemDate <= lastWeekEnd) return '上周'
  const twoWeeksStart = new Date(lastWeekStart)
  twoWeeksStart.setDate(lastWeekStart.getDate() - 7)
  const twoWeeksEnd = new Date(twoWeeksStart)
  twoWeeksEnd.setDate(twoWeeksStart.getDate() + 6)
  twoWeeksEnd.setHours(23, 59, 59, 999)
  if (itemDate >= twoWeeksStart && itemDate <= twoWeeksEnd) return '上上周'
  return '更早'
}

const groupedList = computed(() => {
  const groups = new Map()
  const order = ['本周', '上周', '上上周', '更早']
  for (const item of list.value) {
    const label = getWeekLabel(item.updateTime)
    if (!groups.has(label)) {
      groups.set(label, { label, items: [] })
    }
    const normalized = {
      ...item,
      coverUrl: item.coverUrl ? toAbsoluteUrl(item.coverUrl) : item.cover
    }
    groups.get(label).items.push(normalized)
  }
  const result = []
  for (const key of order) {
    if (groups.has(key)) result.push(groups.get(key))
  }
  return result
})

const goToContent = (item) => {
  if (!item) return
  const contentId = resolveContentId(item)
  const contentType = normalizeContentType(resolveContentType(item))
  const chapterId = resolveChapterId(item)
  const episodeId = resolveEpisodeId(item)
  switch (contentType) {
    case 1: {
      if (!contentId) return
      if (episodeId) {
        router.push({
          name: 'Player',
          params: { id: String(contentId) },
          query: { episodeId: String(episodeId) }
        })
      } else {
        ElMessage.warning?.('该番剧暂时没有可播放的资源')
      }
      break
    }
    case 2:
      if (contentId) router.push(`/player/${contentId}`)
      break
    case 3: {
      if (!contentId) return
      if (chapterId) {
        router.push({
          name: 'ReaderModule',
          params: { id: String(contentId) },
          query: { chapterId: String(chapterId) }
        })
      } else {
        ElMessage.warning?.('该漫画暂时没有可阅读的章节')
      }
      break
    }
    case 4:
      if (contentId) {
        if (chapterId) {
          router.push({ name: 'NovelReader', params: { id: String(contentId) }, query: { chapterId: String(chapterId) } })
        } else {
          router.push(`/novel/${contentId}`)
        }
      }
      break
    case 5:
      if (contentId) router.push(`/game/${contentId}`)
      break
    default:
      if (contentId) router.push(`/anime/${contentId}`)
  }
}

const load = async () => {
  loading.value = true
  loadError.value = ''
  try {
    const res = await getLatestUpdates(1, 100)
    const data = res?.data ?? res
    const items = data?.items ?? []
    list.value = items.map((it) => ({
      ...it,
      contentId: it.contentId ?? it.id,
      id: it.contentId ?? it.id
    }))
  } catch (e) {
    loadError.value = e?.message || '加载失败'
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>
