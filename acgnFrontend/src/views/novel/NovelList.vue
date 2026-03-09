<!-- src/views/NovelList.vue：全部小说 / 小说库页面 -->
<template>
  <div class="max-w-6xl mx-auto px-4 py-6 space-y-6">
    <!-- 标题 -->
    <header class="flex flex-col gap-1">
      <h1 class="text-2xl font-semibold text-gray-900">全部小说</h1>
      <p class="text-sm text-gray-500">
        浏览站内所有轻小说 / 网文，可按标签、字数、状态和排序条件进行筛选。
      </p>
    </header>

    <!-- 筛选区 -->
    <section
        class="bg-white/95 rounded-2xl border border-gray-100 shadow-sm px-4 py-4 space-y-4"
    >
      <!-- 搜索 + 排序 -->
      <div
          class="flex flex-col gap-3 md:flex-row md:items-center md:justify-between"
      >
        <!-- 搜索 -->
        <div class="flex-1 flex items-center gap-2">
          <input
              v-model.trim="keyword"
              type="text"
              placeholder="搜索小说名称 / 关键字…"
              class="flex-1 rounded-lg border border-gray-200 px-3 py-2 text-sm
                   focus:outline-none focus:ring-2 focus:ring-blue-500 focus:border-blue-500"
              @keyup.enter="handleSearch"
          />
          <button
              type="button"
              class="rounded-lg bg-blue-500 px-3 py-2 text-sm font-medium text-white
                   hover:bg-blue-600 active:bg-blue-700 transition"
              @click="handleSearch"
          >
            搜索
          </button>
          <button
              type="button"
              class="rounded-lg border border-gray-200 px-3 py-2 text-sm text-gray-700
                   hover:bg-gray-50 transition"
              @click="resetFilters"
          >
            重置
          </button>
        </div>

        <!-- 排序 -->
        <div class="flex items-center gap-2 text-xs md:text-sm">
          <span class="text-gray-500">排序：</span>
          <select
              v-model="sortBy"
              class="rounded-lg border border-gray-200 px-2.5 py-1.5 text-xs md:text-sm
                   bg-white focus:outline-none focus:ring-2 focus:ring-blue-500 focus:border-blue-500"
          >
            <option value="latest">最新更新</option>
            <option value="popular">人气最高</option>
            <option value="favorite">收藏最多</option>
            <option value="word_count">字数最多</option>
          </select>
        </div>
      </div>

      <!-- 标签筛选 -->
      <div class="flex flex-col gap-2 text-xs md:text-sm">
        <div class="flex items-center gap-2">
          <span class="w-14 text-gray-500 shrink-0">标签：</span>
          <div class="flex flex-wrap gap-2">
            <button
                type="button"
                class="px-2.5 py-1 rounded-full border transition hover:border-blue-400 hover:text-blue-600"
                :class="
                activeTags.length === 0
                  ? 'bg-blue-50 text-blue-600 border-blue-400'
                  : 'bg-gray-50 text-gray-700 border-gray-200'
              "
                @click="clearActiveTags"
            >
              全部
            </button>
            <button
                v-for="tag in availableTags"
                :key="tag"
                type="button"
                class="px-2.5 py-1 rounded-full border transition hover:border-blue-400 hover:text-blue-600"
                :class="
                activeTags.includes(tag)
                  ? 'bg-blue-50 text-blue-600 border-blue-400'
                  : 'bg-gray-50 text-gray-700 border-gray-200'
              "
                @click="toggleTag(tag)"
            >
              {{ tag }}
            </button>
          </div>
        </div>
      </div>

      <!-- 字数段 -->
      <div class="flex flex-col gap-2 text-xs md:text-sm">
        <div class="flex items-center gap-2">
          <span class="w-14 text-gray-500 shrink-0">字数：</span>
          <div class="flex flex-wrap gap-2">
            <button
                v-for="w in wordRangeOptions"
                :key="w.value"
                type="button"
                class="px-2.5 py-1 rounded-full border transition
                     hover:border-blue-400 hover:text-blue-600"
                :class="
                activeWordRange === w.value
                  ? 'bg-blue-50 text-blue-600 border-blue-400'
                  : 'bg-gray-50 text-gray-700 border-gray-200'
              "
                @click="selectWordRange(w.value)"
            >
              {{ w.label }}
            </button>
          </div>
        </div>
      </div>

      <!-- 状态 -->
      <div class="flex flex-col gap-2 text-xs md:text-sm">
        <div class="flex items-center gap-2">
          <span class="w-14 text-gray-500 shrink-0">状态：</span>
          <div class="flex flex-wrap gap-2">
            <button
                v-for="s in statusOptions"
                :key="s.value"
                type="button"
                class="px-2.5 py-1 rounded-full border transition
                     hover:border-blue-400 hover:text-blue-600"
                :class="
                activeStatus === s.value
                  ? 'bg-blue-50 text-blue-600 border-blue-400'
                  : 'bg-gray-50 text-gray-700 border-gray-200'
              "
                @click="selectStatus(s.value)"
            >
              {{ s.label }}
            </button>
          </div>
        </div>
      </div>
    </section>

    <!-- 列表区 -->
    <section class="space-y-4">
      <div class="flex items-center justify-between text-xs text-gray-500">
        <span>共 {{ totalCount }} 部小说</span>
        <span v-if="filteredList.length">
          第 {{ currentPage }} / {{ totalPages }} 页
        </span>
      </div>

      <!-- 加载中 -->
      <div
          v-if="loading"
          class="flex h-40 items-center justify-center rounded-2xl border border-dashed border-gray-300 bg-white/70"
      >
        <p class="text-sm text-gray-500">正在加载小说列表…</p>
      </div>

      <!-- 加载失败 -->
      <div
          v-else-if="errorMessage"
          class="flex h-40 flex-col items-center justify-center gap-2 rounded-2xl border border-dashed border-red-200 bg-white/70"
      >
        <p class="text-sm text-red-500">{{ errorMessage }}</p>
        <button
            type="button"
            class="rounded-lg border border-red-200 px-3 py-1.5 text-xs text-red-500 hover:bg-red-50"
            @click="fetchNovels"
        >
          点击重试
        </button>
      </div>

      <!-- 小说网格 -->
      <div
          v-else-if="filteredList.length"
          class="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 xl:grid-cols-5 gap-4"
      >
        <NovelCard
            v-for="novel in filteredList"
            :key="novel.id"
            :cover="novel.coverUrl"
            :title="novel.title"
            :author="novel.author"
            :status="novel.statusLabel"
            :latest-chapter="novel.latestChapterTitle"
            :last-read="novel.lastRead"
            :updated-at="novel.updatedAtDisplay"
            :word-count="novel.wordCount"
            :tags="novel.tags"
            @click="goDetail(novel.id)"
        />
      </div>

      <!-- 无数据提示 -->
      <div
          v-else
          class="flex h-40 items-center justify-center rounded-2xl border border-dashed border-gray-300 bg-white/70"
      >
        <p class="text-sm text-gray-500">
          暂无符合当前筛选条件的小说，试试调整筛选条件或关键字。
        </p>
      </div>

      <!-- 分页 -->
      <div
          v-if="totalPages > 1"
          class="flex items-center justify-center gap-4 pt-2 text-sm"
      >
        <button
            type="button"
            class="rounded-full border border-gray-200 px-3 py-1.5
                 disabled:opacity-40 disabled:cursor-not-allowed
                 hover:bg-gray-50"
            :disabled="currentPage === 1"
            @click="changePage(-1)"
        >
          上一页
        </button>
        <span class="text-xs text-gray-500">
          第 {{ currentPage }} / {{ totalPages }} 页
        </span>
        <button
            type="button"
            class="rounded-full border border-gray-200 px-3 py-1.5
                 disabled:opacity-40 disabled:cursor-not-allowed
                 hover:bg-gray-50"
            :disabled="currentPage === totalPages"
            @click="changePage(1)"
        >
          下一页
        </button>
      </div>
    </section>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import NovelCard from '@/components/novel/NovelCard.vue'
import { getNovelPage, resolveCoverUrl } from '@/api/novelApi'
import { listTagsByContentType } from '@/api/tag.js'

const router = useRouter()

/* -------------------- 后端数据 -------------------- */

const allNovels = ref([])
const totalCount = ref(0)
const loading = ref(false)
const errorMessage = ref('')

/* -------------------------- 筛选条件 -------------------------- */

const keyword = ref('')
const sortBy = ref('latest')

// 标签筛选：从后端按内容类型=轻小说(4) 动态获取
const availableTags = ref([])
const activeTags = ref([])

const wordRangeOptions = [
  { label: '全部', value: 'all' },
  { label: '< 30 万字', value: 'lt_30' },
  { label: '30 - 100 万字', value: '30_100' },
  { label: '> 100 万字', value: 'gt_100' }
]
const activeWordRange = ref('all')

const statusOptions = [
  { label: '全部', value: 'all' },
  { label: '连载', value: 'ongoing' },
  { label: '完结', value: 'finished' }
]
const activeStatus = ref('all')

/* ---------------------------- 分页 ---------------------------- */

const currentPage = ref(1)
const pageSize = ref(20)

/* ------------------------ 过滤 + 排序逻辑 ------------------------ */

const statusValueMap = {
  ongoing: 0,
  finished: 1
}

const statusLabelMap = {
  0: '连载',
  1: '完结',
  2: '下架'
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

const normalizeNovel = (record) => ({
  id: record.id ?? record.novelId,
  title: record.title ?? '',
  author: record.author ?? '',
  status: record.status ?? null,
  statusLabel: record.status != null ? statusLabelMap[record.status] || '未知' : '',
  latestChapterTitle: record.latestChapterTitle ?? '',
  latestChapterId: record.latestChapterId ?? null,
  lastRead: record.lastRead ?? '',
  updatedAt: record.latestUpdateTime ?? '',
  updatedAtDisplay: formatDateTime(record.latestUpdateTime),
  category: record.category ?? '',
  wordCount: record.wordCount ?? 0,
  viewCount: record.viewCount ?? 0,
  favoriteCount: record.favoriteCount ?? 0,
  tags: Array.isArray(record.tags) ? record.tags : [],
  coverUrl: resolveCoverUrl(record.coverUrl ?? record.cover ?? '')
})

const filteredList = computed(() => {
  let list = [...allNovels.value]

  // 标签筛选：至少包含一个选中的标签
  if (activeTags.value.length > 0) {
    const selected = new Set(activeTags.value)
    list = list.filter(item => {
      const tags = Array.isArray(item.tags) ? item.tags : []
      return tags.some(tag => selected.has(tag))
    })
  }

  // 字数段
  if (activeWordRange.value !== 'all') {
    list = list.filter((item) => {
      const w = item.wordCount || 0
      switch (activeWordRange.value) {
        case 'lt_30':
          return w < 300000
        case '30_100':
          return w >= 300000 && w <= 1000000
        case 'gt_100':
          return w > 1000000
        default:
          return true
      }
    })
  }

  // 排序
  list.sort((a, b) => {
    if (sortBy.value === 'latest') {
      return new Date(b.updatedAt) - new Date(a.updatedAt)
    }
    if (sortBy.value === 'popular') {
      return (b.viewCount || 0) - (a.viewCount || 0)
    }
    if (sortBy.value === 'favorite') {
      return (b.favoriteCount || 0) - (a.favoriteCount || 0)
    }
    if (sortBy.value === 'word_count') {
      return (b.wordCount || 0) - (a.wordCount || 0)
    }
    return 0
  })

  return list
})

const totalPages = computed(() =>
    totalCount.value === 0 ? 1 : Math.ceil(totalCount.value / pageSize.value)
)

/* ---------------------------- 事件 ---------------------------- */

const handleSearch = () => {
  currentPage.value = 1
  fetchNovels()
}

const resetFilters = () => {
  keyword.value = ''
  sortBy.value = 'latest'
  activeWordRange.value = 'all'
  activeStatus.value = 'all'
  activeTags.value = []
  currentPage.value = 1
  fetchNovels()
}

const selectWordRange = (value) => {
  activeWordRange.value = value
  currentPage.value = 1
}

const selectStatus = (value) => {
  activeStatus.value = value
  currentPage.value = 1
  fetchNovels()
}

const toggleTag = (tag) => {
  const index = activeTags.value.indexOf(tag)
  if (index === -1) {
    activeTags.value = [...activeTags.value, tag]
  } else {
    activeTags.value = activeTags.value.filter(t => t !== tag)
  }
}

const clearActiveTags = () => {
  activeTags.value = []
}

const changePage = (delta) => {
  const next = currentPage.value + delta
  if (next < 1 || next > totalPages.value) return
  currentPage.value = next
  fetchNovels()
}

const goDetail = (id) => {
  if (id == null) return
  router.push(`/novel/${id}`)
}

const fetchNovels = async () => {
  if (loading.value) return
  loading.value = true
  errorMessage.value = ''
  try {
    const statusValue = activeStatus.value === 'all' ? undefined : statusValueMap[activeStatus.value]
    const { items, total } = await getNovelPage({
      page: currentPage.value,
      pageSize: pageSize.value,
      keyword: keyword.value || undefined,
      status: statusValue,
      sort: sortBy.value
    })
    allNovels.value = items.map(normalizeNovel)
    totalCount.value = total ?? items.length
  } catch {
    allNovels.value = []
    totalCount.value = 0
    errorMessage.value = '小说列表加载失败，请稍后重试。'
  } finally {
    loading.value = false
  }
}

const fetchTags = async () => {
  try {
    const tags = await listTagsByContentType(4)
    const names = Array.isArray(tags)
      ? tags
          .map((x) => {
            if (!x) return ''
            if (typeof x === 'string') return x.trim()
            if (typeof x === 'object') return String(x.name || x.tagName || '').trim()
            return String(x || '').trim()
          })
          .filter(Boolean)
      : []
    availableTags.value = Array.from(new Set(names))
  } catch (e) {
    console.error('加载轻小说标签失败', e)
    availableTags.value = []
  }
}

onMounted(() => {
  fetchNovels()
  fetchTags()
})
</script>
