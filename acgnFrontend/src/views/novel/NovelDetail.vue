<!-- src/views/NovelDetail.vue：小说详情页（浅色主题版） -->
<template>
  <div class="min-h-screen bg-gray-100 text-slate-900">
    <div class="max-w-6xl mx-auto px-4 py-6 space-y-6">
      <!-- 面包屑 -->
<!--      <nav class="text-xs text-gray-500 flex items-center gap-1">-->
<!--        <button class="hover:text-gray-800" @click="goHome">首页</button>-->
<!--        <span>/</span>-->
<!--        <button class="hover:text-gray-800" @click="goNovelHome">小说</button>-->
<!--        <span>/</span>-->
<!--        <span class="text-gray-700 truncate">{{ novel.title }}</span>-->
<!--      </nav>-->

      <!-- 顶部：封面 + 基本信息 -->
      <section
          class="flex flex-col gap-4 md:flex-row md:gap-6 rounded-2xl bg-white p-4 md:p-5 border border-gray-200 shadow-sm"
      >
        <!-- 封面 -->
        <div class="flex-shrink-0">
          <div
              class="relative w-40 sm:w-44 md:w-48 lg:w-52 aspect-[148/210]
                   rounded-xl overflow-hidden bg-gray-100 border border-gray-200"
          >
            <img
                :src="novel.coverUrl"
                :alt="novel.title"
                class="w-full h-full object-cover"
            />
            <div
                v-if="novel.statusLabel"
                class="absolute top-2 left-2 px-2 py-0.5 rounded text-[11px] font-medium
                     bg-black/70 text-white"
            >
              {{ novel.statusLabel }}
            </div>
          </div>
        </div>

        <!-- 文本信息 -->
        <div class="flex-1 flex flex-col gap-3">
          <!-- 标题 + 作者 -->
          <div class="space-y-1">
            <h1 class="text-2xl md:text-3xl font-semibold leading-tight text-gray-900">
              {{ novel.title }}
            </h1>
            <p v-if="novel.author" class="text-sm text-gray-600">
              作者：
              <span class="text-gray-900">{{ novel.author }}</span>
            </p>
          </div>

          <!-- 标签 -->
          <div v-if="novel.tags && novel.tags.length" class="flex flex-wrap gap-2">
            <span
                v-for="tag in novel.tags"
                :key="tag"
                class="px-2 py-0.5 rounded-full bg-gray-100 text-[11px] text-gray-700 border border-gray-200"
            >
              {{ tag }}
            </span>
          </div>

          <!-- Meta 信息：状态 / 字数 / 更新 / 人气 -->
          <div class="flex flex-wrap gap-x-4 gap-y-1 text-xs text-gray-600">
            <span v-if="novel.statusLabel">状态：{{ novel.statusLabel }}</span>
            <span v-if="novel.wordCountDisplay">字数：{{ novel.wordCountDisplay }}</span>
            <span v-if="novel.updatedAtDisplay">最近更新：{{ novel.updatedAtDisplay }}</span>
            <span v-if="novel.viewCount">人气：{{ novel.viewCount }}</span>
            <span v-if="novel.favoriteCount">收藏：{{ novel.favoriteCount }}</span>
          </div>

          <!-- 简介 -->
          <p class="mt-1 text-sm leading-relaxed text-gray-700">
            {{ novel.intro }}
          </p>

          <!-- 操作按钮 -->
          <div class="mt-2 flex flex-wrap items-center gap-3">
            <div class="flex flex-wrap items-center gap-2 text-sm">
              <button
                  class="inline-flex items-center gap-1 rounded-full border px-3 py-1 transition hover:bg-gray-100 disabled:opacity-60"
                  :class="interaction.liked ? 'border-blue-500 text-blue-600 bg-blue-50' : 'border-gray-300 text-gray-700'"
                  @click="onToggleLike"
                  :disabled="interactionLoading"
              >
                <component :is="interaction.liked ? HandThumbUpIcon : HandThumbUpOutline" class="h-5 w-5" />
                <span>点赞</span>
              </button>

              <button
                  class="inline-flex items-center gap-1 rounded-full border px-3 py-1 transition hover:bg-gray-100 disabled:opacity-60"
                  :class="interaction.disliked ? 'border-gray-500 text-gray-700 bg-gray-100' : 'border-gray-300 text-gray-700'"
                  @click="onToggleDislike"
                  :disabled="interactionLoading"
              >
                <component :is="interaction.disliked ? HandThumbDownIcon : HandThumbDownOutline" class="h-5 w-5" />
                <span>不喜欢</span>
              </button>

              <button
                  class="inline-flex items-center gap-1 rounded-full border px-3 py-1 transition hover:bg-gray-100 disabled:opacity-60"
                  :class="isFavoriteTarget ? 'border-pink-500 text-pink-600 bg-pink-50' : 'border-gray-300 text-gray-700'"
                  @click="onToggleFavorite"
                  :disabled="interactionLoading"
              >
                <component :is="isFavoriteTarget ? HeartIcon : HeartOutline" class="h-5 w-5" />
                <span>收藏</span>
              </button>

              <button
                  class="inline-flex items-center gap-1 rounded-full border px-3 py-1 transition hover:bg-gray-100 disabled:opacity-60"
                  :class="interaction.subscribed ? 'border-emerald-500 text-emerald-600 bg-emerald-50' : 'border-gray-300 text-gray-700'"
                  @click="onToggleSubscribe"
                  :disabled="interactionLoading"
              >
                <component :is="interaction.subscribed ? BookmarkIcon : BookmarkOutline" class="h-5 w-5" />
                <span>{{ interaction.subscribed ? '已在书架' : '加入书架' }}</span>
              </button>
            </div>

            <button
                type="button"
                class="inline-flex items-center justify-center rounded-full bg-blue-500
                     px-5 py-2 text-sm font-medium text-white hover:bg-blue-600
                     active:bg-blue-700 transition"
                @click="startReading"
            >
              从第 1 章开始阅读
            </button>

            <button
                v-if="novel.lastReadChapterId"
                type="button"
                class="inline-flex items-center justify-center rounded-full border border-gray-300
                     px-4 py-2 text-xs text-gray-700 bg-white hover:bg-gray-50 transition"
                @click="continueReading"
            >
              续看：{{ novel.lastReadChapterTitle }}
            </button>

            <button
                type="button"
                class="inline-flex items-center justify-center rounded-full border border-gray-300
                     px-4 py-2 text-xs text-gray-700 bg-white hover:bg-gray-50 transition"
                @click="toggleShelf"
            >
              {{ inShelf ? '已在书架' : '加入书架' }}
            </button>
          </div>
        </div>
      </section>

      <!-- 详细信息 + 章节列表 -->
      <section class="grid gap-4 lg:grid-cols-[minmax(0,_2fr)_minmax(0,_1.1fr)]">
        <!-- 左侧：章节列表 -->
        <div
            class="rounded-2xl bg-white p-4 md:p-5 border border-gray-200 shadow-sm space-y-3"
        >
          <div class="flex items-center justify-between mb-1">
            <h2 class="text-base font-semibold text-gray-900">章节目录</h2>
            <span class="text-xs text-gray-500">
              共 {{ chapters.length }} 章
            </span>
          </div>

          <!-- 排序切换 -->
          <div class="flex items-center justify-between text-xs mb-1">
            <span class="text-gray-400">点击章节标题即可开始阅读</span>
            <button
                type="button"
                class="text-gray-600 hover:text-blue-500"
                @click="toggleOrder"
            >
              {{ ascOrder ? '升序（1 → N）' : '倒序（N → 1）' }}
            </button>
          </div>

          <div
              class="max-h-[520px] overflow-y-auto rounded-xl border border-gray-200 bg-gray-50/80"
          >
            <div
                v-if="!orderedChapters.length"
                class="flex h-40 items-center justify-center text-xs text-gray-500"
            >
              暂无章节
            </div>
            <ul v-else class="divide-y divide-gray-200">
              <li
                  v-for="chapter in orderedChapters"
                  :key="chapter.id"
                  class="px-3 py-2.5 text-sm flex items-center gap-3 cursor-pointer hover:bg-gray-100"
                  @click="readChapter(chapter.id)"
              >
                <span class="text-xs text-gray-500 shrink-0 w-10">
                  第 {{ chapter.index }} 章
                </span>
                <div class="flex-1 min-w-0">
                  <p
                      class="text-gray-900 truncate hover:text-blue-500"
                      :title="chapter.title"
                  >
                    {{ chapter.title }}
                  </p>
                  <p class="mt-0.5 text-[11px] text-gray-500">
                    {{ chapter.publishTime }} · {{ chapter.wordCountDisplay }}
                  </p>
                </div>
                <span
                    v-if="chapter.isVip"
                    class="text-[11px] px-1.5 py-0.5 rounded-full bg-amber-100 text-amber-700 border border-amber-300"
                >
                  VIP
                </span>
              </li>
            </ul>
          </div>
        </div>

        <!-- 右侧：作品信息面板 -->
        <aside
            class="rounded-2xl bg-white p-4 md:p-5 border border-gray-200 shadow-sm space-y-4"
        >
          <h2 class="text-base font-semibold text-gray-900">作品信息</h2>

          <dl class="space-y-2 text-xs text-gray-700">
            <div class="flex">
              <dt class="w-20 text-gray-500 shrink-0">作品类型</dt>
              <dd class="flex-1">{{ novel.categoryLabel }}</dd>
            </div>
            <div class="flex">
              <dt class="w-20 text-gray-500 shrink-0">状态</dt>
              <dd class="flex-1">{{ novel.statusLabel }}</dd>
            </div>
            <div class="flex">
              <dt class="w-20 text-gray-500 shrink-0">总字数</dt>
              <dd class="flex-1">{{ novel.wordCountDisplay }}</dd>
            </div>
            <div class="flex">
              <dt class="w-20 text-gray-500 shrink-0">首发时间</dt>
              <dd class="flex-1">{{ novel.firstPublishAt }}</dd>
            </div>
            <div class="flex">
              <dt class="w-20 text-gray-500 shrink-0">最近更新</dt>
              <dd class="flex-1">{{ novel.updatedAtDisplay }}</dd>
            </div>
            <div class="flex">
              <dt class="w-20 text-gray-500 shrink-0">最新章节</dt>
              <dd class="flex-1 truncate" :title="novel.latestChapterTitle">
                {{ novel.latestChapterTitle }}
              </dd>
            </div>
            <div class="flex">
              <dt class="w-20 text-gray-500 shrink-0">标签</dt>
              <dd class="flex-1">
                <span v-if="!novel.tags || !novel.tags.length" class="text-gray-500">
                  暂无
                </span>
                <div
                    v-else
                    class="mt-0.5 flex flex-wrap gap-1.5"
                >
                  <span
                      v-for="tag in novel.tags"
                      :key="tag"
                      class="px-2 py-0.5 rounded-full bg-gray-100 text-[11px] text-gray-700 border border-gray-200"
                  >
                    {{ tag }}
                  </span>
                </div>
              </dd>
            </div>
          </dl>

          <div class="pt-2 border-t border-gray-200 text-xs text-gray-500 leading-relaxed">
            本页为小说详情与章节目录展示页面，内容已通过后端接口加载。
          </div>
        </aside>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  HandThumbUpIcon,
  HandThumbDownIcon,
  HeartIcon,
  BookmarkIcon,
} from '@heroicons/vue/24/solid'
import {
  HandThumbUpIcon as HandThumbUpOutline,
  HandThumbDownIcon as HandThumbDownOutline,
  HeartIcon as HeartOutline,
  BookmarkIcon as BookmarkOutline,
} from '@heroicons/vue/24/outline'
import { getNovelChapters, getNovelDetail, resolveCoverUrl } from '@/api/novelApi'
import {
  fetchNovelInteraction,
  toggleNovelDislike,
  toggleNovelLike,
  toggleNovelChapterFavorite,
  toggleNovelSubscribe,
} from '@/api/novelInteraction'
import { toIdString } from '@/js/id'

const route = useRoute()
const router = useRouter()

const novelId = ref(toIdString(route.params.id))
const contentId = computed(() => toIdString(route.params.id))
const interactionLoading = ref(false)
const interaction = ref({
  liked: false,
  disliked: false,
  favorited: false,
  subscribed: false,
  lastReadChapterIndex: 0,
  lastReadPercent: 0,
  favoriteChapterIds: [],
})

const novel = ref({
  id: novelId.value,
  title: '',
  author: '',
  coverUrl: '',
  status: null,
  statusLabel: '',
  wordCount: 0,
  updatedAt: '',
  latestUpdateTime: '',
  updatedAtDisplay: '',
  firstPublishAt: '',
  viewCount: 0,
  likeCount: 0,
  favoriteCount: 0,
  latestChapterTitle: '',
  latestChapterId: null,
  lastReadChapterId: null,
  lastReadChapterTitle: '',
  category: '',
  categoryLabel: '',
  tags: [],
  intro: ''
})

async function loadInteraction() {
  if (!contentId.value) return
  const res = await fetchNovelInteraction(toIdString(contentId.value))
  if (res.code === 200 && res.data) {
    interaction.value = res.data
  }
}

async function onToggleLike() {
  if (!contentId.value || interactionLoading.value) return
  interactionLoading.value = true
  try {
    const res = await toggleNovelLike(toIdString(contentId.value))
    if (res.code === 200) {
      interaction.value.liked = res.data
      if (res.data) interaction.value.disliked = false
    }
  } finally {
    interactionLoading.value = false
  }
}

async function onToggleDislike() {
  if (!contentId.value || interactionLoading.value) return
  interactionLoading.value = true
  try {
    const res = await toggleNovelDislike(toIdString(contentId.value))
    if (res.code === 200) {
      interaction.value.disliked = res.data
      if (res.data) interaction.value.liked = false
    }
  } finally {
    interactionLoading.value = false
  }
}

async function onToggleFavorite() {
  if (!contentId.value || interactionLoading.value) return
  const target = favoriteTargetChapter.value
  if (!target) return
  interactionLoading.value = true
  try {
    const res = await toggleNovelChapterFavorite(
      toIdString(contentId.value),
      toIdString(target.id),
      Number(target.index || 0)
    )
    if (res.code === 200) {
      const normalizedId = toIdString(target.id)
      const current = Array.isArray(interaction.value.favoriteChapterIds)
        ? interaction.value.favoriteChapterIds.map(item => toIdString(item)).filter(Boolean)
        : []
      if (res.data) {
        if (!current.includes(normalizedId)) {
          current.push(normalizedId)
        }
      } else {
        interaction.value.favoriteChapterIds = current.filter(id => id !== normalizedId)
        return
      }
      interaction.value.favoriteChapterIds = current
    }
  } finally {
    interactionLoading.value = false
  }
}

async function onToggleSubscribe() {
  if (!contentId.value || interactionLoading.value) return
  interactionLoading.value = true
  try {
    const res = await toggleNovelSubscribe(toIdString(contentId.value))
    if (res.code === 200) {
      interaction.value.subscribed = res.data
    }
  } finally {
    interactionLoading.value = false
  }
}

const chapters = ref([])

const inShelf = ref(false)

const statusLabelMap = {
  0: '连载',
  1: '完结',
  2: '下架'
}

const categoryLabelMap = {
  fantasy: '奇幻',
  scifi: '科幻',
  romance: '恋爱',
  campus: '校园',
  suspense: '悬疑',
  light_novel: '轻小说'
}

const formatDate = (value) => {
  if (!value) return ''
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return ''
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(
      date.getDate()
  ).padStart(2, '0')}`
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

const novelWordCountDisplay = computed(() => {
  const n = novel.value.wordCount || 0
  if (n >= 10000) {
    const w = (n / 10000).toFixed(n % 10000 === 0 ? 0 : 1)
    return `${w} 万字`
  }
  return `${n} 字`
})

const applyNovelDisplayFields = () => {
  const categoryLabel = categoryLabelMap[novel.value.category] || novel.value.category || ''
  novel.value.statusLabel = statusLabelMap[novel.value.status] || ''
  novel.value.wordCountDisplay = novelWordCountDisplay.value
  novel.value.updatedAtDisplay = formatDateTime(novel.value.latestUpdateTime ?? novel.value.updatedAt)
  novel.value.firstPublishAt = formatDate(novel.value.firstPublishAt)
  novel.value.categoryLabel = categoryLabel
}

const normalizeChapter = (chapter, idx = 0) => {
  const wordCount = chapter.wordCount ?? 0
  return {
    id: chapter.id ?? chapter.chapterId,
    index: chapter.chapterIndex ?? chapter.orderNo ?? idx + 1,
    title: chapter.title ?? '',
    publishTime: formatDate(chapter.publishTime),
    wordCount,
    wordCountDisplay:
        wordCount >= 10000 ? `${(wordCount / 10000).toFixed(1)} 万字` : `${wordCount} 字`,
    isVip: Boolean(chapter.isVip)
  }
}

const loadNovelDetail = async () => {
  if (!novelId.value) return
  const detail = await getNovelDetail(novelId.value)
  if (!detail) return
  novel.value = {
    ...novel.value,
    id: detail.id,
    title: detail.title,
    author: detail.author,
    coverUrl: resolveCoverUrl(detail.coverUrl),
    status: detail.status,
    wordCount: detail.wordCount,
    latestUpdateTime: detail.latestUpdateTime ?? detail.updateTime,
    firstPublishAt: detail.createTime,
    viewCount: detail.viewCount,
    likeCount: detail.likeCount,
    favoriteCount: detail.favoriteCount,
    latestChapterTitle: detail.latestChapterTitle,
    latestChapterId: detail.latestChapterId,
    category: detail.category,
    tags: detail.tags ?? [],
    intro: detail.intro ?? detail.description ?? ''
  }
  applyNovelDisplayFields()
}

const loadChapters = async () => {
  if (!novelId.value) return
  const { items } = await getNovelChapters(novelId.value)
  chapters.value = items
      .map((item, idx) => normalizeChapter(item, idx))
      .sort((a, b) => (a.index || 0) - (b.index || 0))
}

const ascOrder = ref(true)

const orderedChapters = computed(() => {
  const arr = [...chapters.value]
  return ascOrder.value ? arr : arr.slice().reverse()
})

const favoriteTargetChapter = computed(() => {
  if (novel.value.lastReadChapterId) {
    const match = chapters.value.find(item => toIdString(item.id) === toIdString(novel.value.lastReadChapterId))
    if (match) return match
  }
  return chapters.value[0] || null
})

const isFavoriteTarget = computed(() => {
  const target = favoriteTargetChapter.value
  if (!target) return false
  const ids = Array.isArray(interaction.value.favoriteChapterIds)
    ? interaction.value.favoriteChapterIds.map(item => toIdString(item))
    : []
  return ids.includes(toIdString(target.id))
})

const goHome = () => {
  router.push('/')
}

const goNovelHome = () => {
  router.push('/novel')
}

const startReading = () => {
  const first = chapters.value[0]
  if (!first) return
  readChapter(first.id)
}

const continueReading = () => {
  if (!novel.value.lastReadChapterId) {
    startReading()
    return
  }
  readChapter(novel.value.lastReadChapterId)
}

const readChapter = (chapterId) => {
  if (!chapterId) return
  router.push({
    path: `/novel/${novel.value.id}/read`,
    query: { chapterId: toIdString(chapterId) }
  })
}

const toggleShelf = () => {
  inShelf.value = !inShelf.value
}

const toggleOrder = () => {
  ascOrder.value = !ascOrder.value
}

onMounted(() => {
  loadNovelDetail()
  loadChapters()
  loadInteraction()
})

watch(
    () => route.params.id,
    (next) => {
      novelId.value = toIdString(next)
      loadNovelDetail()
      loadChapters()
      loadInteraction()
    }
)
</script>
