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
        <template v-if="seasons.length">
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
        </template>
        <span v-else class="text-gray-400">暂无季度信息</span>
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
          v-for="novel in paginatedList"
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
    <p
        v-if="!displayList.length"
        class="mt-4 text-center text-xs text-gray-500"
    >
      暂无新作小说数据。
    </p>
    <div v-if="totalCount > pageSize" class="mt-4 flex justify-center">
      <el-pagination
          v-model:current-page="currentPage"
          :page-size="pageSize"
          :total="totalCount"
          layout="prev, pager, next, jumper"
      />
    </div>
  </section>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import NovelCard from '@/components/novel/NovelCard.vue'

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

const seasonLabelMap = {
  Q1: '春',
  Q2: '夏',
  Q3: '秋',
  Q4: '冬'
}

const buildSeasonLabel = (value) => {
  if (!value) return ''
  const [year, quarter] = value.split('Q')
  const label = seasonLabelMap[`Q${quarter}`] || ''
  return label ? `${year} 年${label}` : value
}

const seriesTypeOptions = [
  { label: '全部', value: 'all' },
  { label: '新作', value: 'new' },
  { label: '续作', value: 'continue' }
]

const selectedSeason = ref('')
const seriesType = ref('all')
const currentPage = ref(1)
const pageSize = 10

// 数据源：由父组件传入
const sourceList = computed(() =>
    props.list && props.list.length ? props.list : []
)

const seasons = computed(() => {
  const seasonValues = new Set()
  for (const item of sourceList.value) {
    if (item.season) {
      seasonValues.add(item.season)
    }
  }
  const scoreSeason = (value) => {
    const matched = String(value || '').match(/^(\d{4})Q([1-4])$/)
    if (!matched) return -1
    return Number(matched[1]) * 10 + Number(matched[2])
  }
  return Array.from(seasonValues)
      .sort((a, b) => scoreSeason(b) - scoreSeason(a))
      .map((value) => ({ value, label: buildSeasonLabel(value) }))
})

watch(
    seasons,
    (next) => {
      if (!next.length) {
        selectedSeason.value = ''
        return
      }
      if (!next.find((item) => item.value === selectedSeason.value)) {
        selectedSeason.value = next[0].value
      }
    },
    { immediate: true }
)

// 根据季度 + 新作/续作过滤
const displayList = computed(() => {
  return sourceList.value.filter((item) => {
    const matchSeason = !selectedSeason.value || !item.season || item.season === selectedSeason.value
    const matchSeriesType =
        seriesType.value === 'all' || item.seriesType === seriesType.value
    return matchSeason && matchSeriesType
  })
})

const totalCount = computed(() => displayList.value.length)
const paginatedList = computed(() => {
  const list = displayList.value
  const start = (currentPage.value - 1) * pageSize
  return list.slice(start, start + pageSize)
})

watch(totalCount, (total) => {
  const maxPage = Math.max(1, Math.ceil(total / pageSize))
  if (currentPage.value > maxPage) currentPage.value = 1
})

function selectSeason(value) {
  if (selectedSeason.value === value) return
  selectedSeason.value = value
  currentPage.value = 1
  emit('season-change', value)
}

function selectSeriesType(value) {
  if (seriesType.value === value) return
  seriesType.value = value
  currentPage.value = 1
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
