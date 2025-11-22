<!-- src/components/novel/NewSeasonNovel.vue -->
<template>
  <section class="mb-10">
    <!-- 头部：标题 + 更多按钮 -->
    <div class="flex items-center justify-between mb-4">
      <div class="flex items-baseline gap-3">
        <h2 class="text-lg font-semibold text-gray-900">新作小说</h2>
        <span class="text-xs text-gray-500">近期新书上架 · 轻小说 / 网文</span>
      </div>

      <button
          v-if="showMore"
          class="text-xs text-blue-500 hover:text-blue-600 hover:underline"
          @click="handleMore"
      >
        更多新书
      </button>
    </div>

    <!-- 筛选：季度 + 系列类型（新作/续作） -->
    <div class="flex flex-wrap items-center gap-3 mb-4 text-xs">
      <!-- 季度选择 -->
      <div class="flex items-center gap-2">
        <span class="text-gray-500">季度：</span>
        <button
            v-for="season in seasons"
            :key="season.value"
            class="px-3 py-1 rounded-full border transition
                 hover:border-blue-400 hover:text-blue-600"
            :class="
            selectedSeason === season.value
              ? 'bg-blue-500 text-white border-blue-500'
              : 'bg-gray-50 text-gray-700 border-gray-200'
          "
            @click="selectSeason(season.value)"
        >
          {{ season.label }}
        </button>
      </div>

      <!-- 新作 / 续作 -->
      <div class="flex items-center gap-2">
        <span class="text-gray-500">类型：</span>
        <button
            v-for="item in seriesTypeOptions"
            :key="item.value"
            class="px-2.5 py-1 rounded-full border transition
                 hover:border-blue-400 hover:text-blue-600"
            :class="
            seriesType === item.value
              ? 'bg-blue-50 text-blue-600 border-blue-400'
              : 'bg-gray-50 text-gray-700 border-gray-200'
          "
            @click="selectSeriesType(item.value)"
        >
          {{ item.label }}
        </button>
      </div>
    </div>

    <!-- 小说网格列表 -->
    <div
        class="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 xl:grid-cols-5 gap-4"
    >
      <NovelCard
          v-for="novel in displayList"
          :key="novel.id"
          :cover="novel.cover"
          :title="novel.title"
          :author="novel.author"
          :status="novel.status"
          :latest-chapter="novel.latestChapter"
          :last-read="novel.lastRead"
          :updated-at="novel.updatedAt"
          :word-count="novel.wordCount"
          :tags="novel.tags"
          @click="handleEnter(novel.id)"
      />
    </div>
  </section>
</template>

<script setup>
import { ref, computed } from 'vue'
import NovelCard from '@/components/novel/NovelCard.vue'
import testCover from '@/assets/images/Ave Mujica123.png'

const props = defineProps({
  // 当前季度的新作小说列表（不传时使用本地静态数据）
  // 每项示例：
  // { id, cover, title, author, status, latestChapter, lastRead,
  //   updatedAt, wordCount, tags, season, seriesType }
  list: {
    type: Array,
    default: () => []
  },
  showMore: {
    type: Boolean,
    default: true
  }
})

const emit = defineEmits([
  'enter', // 进入小说详情/阅读
  'more', // 点击「更多新书」
  'season-change', // 切换季度
  'series-type-change' // 切换新作/续作
])

// 季度选项，可以和后端 season 字段对齐
const seasons = ref([
  { label: '2025 年春', value: '2025Q1' },
  { label: '2025 年夏', value: '2025Q2' },
  { label: '2025 年秋', value: '2025Q3' },
  { label: '2025 年冬', value: '2025Q4' }
])

const seriesTypeOptions = [
  { label: '全部', value: 'all' },
  { label: '新作', value: 'new' },
  { label: '续作', value: 'continue' }
]

const selectedSeason = ref(seasons.value[0].value)
const seriesType = ref('all')

// 静态测试数据（使用同一张 A5 封面）
const fallbackList = [
  {
    id: 101,
    cover: testCover,
    title: '葬送的芙莉莲：旅途的起点',
    author: '原作·山田太郎',
    status: '连载',
    latestChapter: '第 3 章 初次的告别',
    lastRead: '',
    updatedAt: '2025-11-18',
    wordCount: 220000,
    tags: ['奇幻', '冒险'],
    season: '2025Q4',
    seriesType: 'new'
  },
  {
    id: 102,
    cover: testCover,
    title: '葬送的芙莉莲：千年之后',
    author: '原作·山田太郎',
    status: '连载',
    latestChapter: '第 5 章 北境的雪原',
    lastRead: '',
    updatedAt: '2025-11-16',
    wordCount: 160000,
    tags: ['轻小说', '治愈'],
    season: '2025Q4',
    seriesType: 'new'
  },
  {
    id: 103,
    cover: testCover,
    title: '葬送的芙莉莲：勇者的回忆录',
    author: '原作·山田太郎',
    status: '完结',
    latestChapter: '最终章 勇者与魔法师',
    lastRead: '',
    updatedAt: '2025-09-30',
    wordCount: 480000,
    tags: ['奇幻', '成长'],
    season: '2025Q3',
    seriesType: 'continue'
  },
  {
    id: 104,
    cover: testCover,
    title: '葬送的芙莉莲：魔法都市物语',
    author: '原作·山田太郎',
    status: '连载',
    latestChapter: '第 2 章 古书店',
    lastRead: '',
    updatedAt: '2025-11-10',
    wordCount: 90000,
    tags: ['城市奇幻'],
    season: '2025Q4',
    seriesType: 'new'
  }
]

// 数据源：优先用父组件传入
const sourceList = computed(() =>
    props.list && props.list.length ? props.list : fallbackList
)

// 根据季度 + 新作/续作过滤
const displayList = computed(() =>
    sourceList.value.filter((item) => {
      const matchSeason = item.season === selectedSeason.value
      const matchSeriesType =
          seriesType.value === 'all' || item.seriesType === seriesType.value
      return matchSeason && matchSeriesType
    })
)

function selectSeason(value) {
  if (selectedSeason.value === value) return
  selectedSeason.value = value
  emit('season-change', value)
}

function selectSeriesType(value) {
  if (seriesType.value === value) return
  seriesType.value = value
  emit('series-type-change', value)
}

function handleEnter(id) {
  if (id == null) return
  emit('enter', id)
}

function handleMore() {
  emit('more', { season: selectedSeason.value, seriesType: seriesType.value })
}
</script>
