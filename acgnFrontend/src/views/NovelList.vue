<!-- src/views/NovelList.vue：全部小说 / 小说库页面 -->
<template>
  <div class="max-w-6xl mx-auto px-4 py-6 space-y-6">
    <!-- 标题 -->
    <header class="flex flex-col gap-1">
      <h1 class="text-2xl font-semibold text-gray-900">全部小说</h1>
      <p class="text-sm text-gray-500">
        浏览站内所有轻小说 / 网文，可按分类、字数、状态和排序条件进行筛选。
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

      <!-- 分类 -->
      <div class="flex flex-col gap-2 text-xs md:text-sm">
        <div class="flex items-center gap-2">
          <span class="w-14 text-gray-500 shrink-0">分类：</span>
          <div class="flex flex-wrap gap-2">
            <button
                v-for="c in categoryOptions"
                :key="c.value"
                type="button"
                class="px-2.5 py-1 rounded-full border transition
                     hover:border-blue-400 hover:text-blue-600"
                :class="
                activeCategory === c.value
                  ? 'bg-blue-50 text-blue-600 border-blue-400'
                  : 'bg-gray-50 text-gray-700 border-gray-200'
              "
                @click="selectCategory(c.value)"
            >
              {{ c.label }}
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
        <span>共 {{ filteredList.length }} 部小说</span>
        <span v-if="filteredList.length">
          第 {{ currentPage }} / {{ totalPages }} 页
        </span>
      </div>

      <!-- 小说网格 -->
      <div
          v-if="pagedList.length"
          class="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 xl:grid-cols-5 gap-4"
      >
        <NovelCard
            v-for="novel in pagedList"
            :key="novel.id"
            :cover="novel.cover"
            :title="novel.title"
            :author="novel.author"
            :status="novel.statusLabel"
            :latest-chapter="novel.latestChapter"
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
import { ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import NovelCard from '@/components/novel/NovelCard.vue'
import testCover from '@/assets/images/Ave Mujica123.png'

const router = useRouter()

/* -------------------- 静态测试数据（后续可替换为接口数据） -------------------- */

const allNovels = ref([
  {
    id: 1,
    title: '葬送的芙莉莲：旅途的起点',
    author: '原作·山田太郎',
    status: 'ongoing',
    statusLabel: '连载',
    latestChapter: '第 12 章 北境的雪',
    lastRead: '',
    updatedAt: '2025-11-18T18:32:00',
    updatedAtDisplay: '2025-11-18 18:32',
    category: 'fantasy',
    wordCount: 320000,
    popularity: 9500,
    favoriteCount: 4300,
    tags: ['奇幻', '冒险', '旅途'],
    cover: testCover
  },
  {
    id: 2,
    title: '葬送的芙莉莲：千年之后',
    author: '原作·山田太郎',
    status: 'ongoing',
    statusLabel: '连载',
    latestChapter: '第 5 章 再会',
    lastRead: '',
    updatedAt: '2025-11-16T10:12:00',
    updatedAtDisplay: '2025-11-16 10:12',
    category: 'light_novel',
    wordCount: 180000,
    popularity: 8400,
    favoriteCount: 3900,
    tags: ['轻小说', '治愈'],
    cover: testCover
  },
  {
    id: 3,
    title: '葬送的芙莉莲：勇者的回忆录',
    author: '原作·山田太郎',
    status: 'finished',
    statusLabel: '完结',
    latestChapter: '最终章 勇者',
    lastRead: '',
    updatedAt: '2025-09-30T21:05:00',
    updatedAtDisplay: '2025-09-30 21:05',
    category: 'fantasy',
    wordCount: 450000,
    popularity: 12000,
    favoriteCount: 6200,
    tags: ['奇幻', '成长'],
    cover: testCover
  },
  {
    id: 4,
    title: '葬送的芙莉莲：魔法都市物语',
    author: '原作·山田太郎',
    status: 'ongoing',
    statusLabel: '连载',
    latestChapter: '第 3 章 古书店',
    lastRead: '',
    updatedAt: '2025-11-10T15:40:00',
    updatedAtDisplay: '2025-11-10 15:40',
    category: 'scifi',
    wordCount: 90000,
    popularity: 5600,
    favoriteCount: 2400,
    tags: ['城市奇幻', '魔法'],
    cover: testCover
  },
  {
    id: 5,
    title: '葬送的芙莉莲：校园余响',
    author: '原作·山田太郎',
    status: 'ongoing',
    statusLabel: '连载',
    latestChapter: '第 8 章 文化祭',
    lastRead: '',
    updatedAt: '2025-11-15T09:20:00',
    updatedAtDisplay: '2025-11-15 09:20',
    category: 'campus',
    wordCount: 220000,
    popularity: 7300,
    favoriteCount: 3100,
    tags: ['校园', '日常', '恋爱'],
    cover: testCover
  }
])

/* -------------------------- 筛选条件 -------------------------- */

const keyword = ref('')
const sortBy = ref('latest')

const categoryOptions = [
  { label: '全部', value: 'all' },
  { label: '奇幻', value: 'fantasy' },
  { label: '科幻', value: 'scifi' },
  { label: '恋爱', value: 'romance' },
  { label: '校园', value: 'campus' },
  { label: '悬疑', value: 'suspense' },
  { label: '轻小说', value: 'light_novel' }
]
const activeCategory = ref('all')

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

const filteredList = computed(() => {
  let list = [...allNovels.value]

  // 搜索
  if (keyword.value) {
    const kw = keyword.value.toLowerCase()
    list = list.filter((item) => item.title.toLowerCase().includes(kw))
  }

  // 分类
  if (activeCategory.value !== 'all') {
    list = list.filter((item) => item.category === activeCategory.value)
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

  // 状态
  if (activeStatus.value !== 'all') {
    list = list.filter((item) => item.status === activeStatus.value)
  }

  // 排序
  list.sort((a, b) => {
    if (sortBy.value === 'latest') {
      return new Date(b.updatedAt) - new Date(a.updatedAt)
    }
    if (sortBy.value === 'popular') {
      return (b.popularity || 0) - (a.popularity || 0)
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
    filteredList.value.length === 0
        ? 1
        : Math.ceil(filteredList.value.length / pageSize.value)
)

const pagedList = computed(() => {
  const start = (currentPage.value - 1) * pageSize.value
  return filteredList.value.slice(start, start + pageSize.value)
})

/* ---------------------------- 事件 ---------------------------- */

const handleSearch = () => {
  currentPage.value = 1
}

const resetFilters = () => {
  keyword.value = ''
  sortBy.value = 'latest'
  activeCategory.value = 'all'
  activeWordRange.value = 'all'
  activeStatus.value = 'all'
  currentPage.value = 1
}

const selectCategory = (value) => {
  activeCategory.value = value
  currentPage.value = 1
}

const selectWordRange = (value) => {
  activeWordRange.value = value
  currentPage.value = 1
}

const selectStatus = (value) => {
  activeStatus.value = value
  currentPage.value = 1
}

const changePage = (delta) => {
  const next = currentPage.value + delta
  if (next < 1 || next > totalPages.value) return
  currentPage.value = next
}

const goDetail = (id) => {
  if (id == null) return
  router.push(`/novel/${id}`)
}
</script>
