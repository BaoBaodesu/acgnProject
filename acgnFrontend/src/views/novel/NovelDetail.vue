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
                :src="novel.cover"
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
            <span v-if="novel.popularity">人气：{{ novel.popularity }}</span>
            <span v-if="novel.favoriteCount">收藏：{{ novel.favoriteCount }}</span>
          </div>

          <div class="flex flex-wrap items-center gap-2 text-xs">
            <span
                v-if="accessInfo.vipOnly"
                class="inline-flex items-center rounded-full bg-amber-100 px-2 py-1 font-semibold text-amber-700"
            >会员专享</span>
            <span
                v-if="pricePoints > 0"
                class="inline-flex items-center rounded-full bg-indigo-100 px-2 py-1 font-semibold text-indigo-700"
            >点数 {{ pricePoints }}</span>
            <span
                v-if="accessInfo.unlocked"
                class="inline-flex items-center rounded-full bg-emerald-100 px-2 py-1 font-semibold text-emerald-700"
            >已解锁</span>
          </div>

          <div v-if="needUnlock" class="flex flex-wrap items-center gap-3 text-sm">
            <button
                class="inline-flex items-center gap-2 rounded-lg bg-indigo-600 px-3 py-2 font-medium text-white shadow-sm transition hover:bg-indigo-700 disabled:opacity-60"
                :disabled="unlockLoading"
                @click="unlockWithPoints"
            >
              使用 {{ pricePoints }} 点数解锁
            </button>
            <span class="text-xs text-gray-500">
              点数余额：{{ accessInfo.pointsBalance != null ? accessInfo.pointsBalance : 0 }} 点
            </span>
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
                  :class="interaction.favorited ? 'border-pink-500 text-pink-600 bg-pink-50' : 'border-gray-300 text-gray-700'"
                  @click="onToggleFavorite"
                  :disabled="interactionLoading"
              >
                <component :is="interaction.favorited ? HeartIcon : HeartOutline" class="h-5 w-5" />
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
            <ul class="divide-y divide-gray-200">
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
              <dd class="flex-1 truncate" :title="novel.latestChapter">
                {{ novel.latestChapter }}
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
            本页为小说详情与章节目录展示页面。后续接入后端时，只需要用实际接口数据替换
            novel 与 chapters 的静态数据即可，无需调整整体结构。
          </div>
        </aside>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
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
import testCover from '@/assets/images/AveMujica123.png'
import {
  fetchNovelInteraction,
  toggleNovelDislike,
  toggleNovelFavorite,
  toggleNovelLike,
  toggleNovelSubscribe,
} from '@/api/novelInteraction'
import { fetchContentAccess, unlockContent } from '@/api/contentAccess'
import { ElMessage } from 'element-plus'

const route = useRoute()
const router = useRouter()

const novelId = route.params.id
const contentId = computed(() => Number(route.params.id || 0))
const interactionLoading = ref(false)
const interaction = ref({
  liked: false,
  disliked: false,
  favorited: false,
  subscribed: false,
  lastReadChapterIndex: 0,
  lastReadPercent: 0,
})

const accessInfo = ref({
  vipOnly: false,
  pricePoints: 0,
  unlocked: false,
  vip: false,
  pointsBalance: 0,
  accessible: true,
})
const accessLoading = ref(false)
const unlockLoading = ref(false)
const needUnlock = computed(() => (accessInfo.value?.pricePoints || 0) > 0 && !accessInfo.value?.unlocked)
const pricePoints = computed(() => accessInfo.value?.pricePoints || 0)

const novel = ref({
  id: Number(novelId) || 1,
  title: '葬送的芙莉莲：旅途的起点',
  author: '原作·山田太郎',
  cover: testCover,
  status: 'ongoing',
  statusLabel: '连载',
  wordCount: 320000,
  updatedAt: '2025-11-18T18:32:00',
  updatedAtDisplay: '2025-11-18 18:32',
  firstPublishAt: '2025-09-01',
  popularity: 9500,
  favoriteCount: 4300,
  latestChapter: '第 12 章 北境的雪',
  lastReadChapterId: 3,
  lastReadChapterTitle: '第 3 章 出发',
  category: 'fantasy',
  categoryLabel: '奇幻 · 轻小说',
  tags: ['奇幻', '冒险', '旅途', '治愈'],
  intro:
      '在与魔王决战后的漫长岁月里，精灵魔法使芙莉莲开始回望与勇者一行的旅途——那些在她漫长生命中仿佛稍纵即逝的人类记忆，渐渐凝结成无法忽视的重量。为了理解「告别」与「牵挂」的意义，她踏上了一段新的旅程。'
})

async function loadInteraction() {
  if (!contentId.value) return
  const res = await fetchNovelInteraction(contentId.value)
  if (res.code === 200 && res.data) {
    interaction.value = res.data
  }
}

async function loadAccess() {
  if (!contentId.value) return
  accessLoading.value = true
  try {
    const res = await fetchContentAccess(contentId.value)
    if (res.code === 200) {
      accessInfo.value = res.data || {}
    }
  } finally {
    accessLoading.value = false
  }
}

async function unlockWithPoints() {
  if (!contentId.value || unlockLoading.value) return
  unlockLoading.value = true
  try {
    const res = await unlockContent(contentId.value)
    if (res.code === 200) {
      accessInfo.value = res.data || accessInfo.value
      ElMessage.success('解锁成功')
    } else {
      ElMessage.error(res.message || '解锁失败')
    }
  } catch (error) {
    ElMessage.error(error?.message || '解锁失败')
  } finally {
    unlockLoading.value = false
  }
}

async function onToggleLike() {
  if (!contentId.value || interactionLoading.value) return
  interactionLoading.value = true
  try {
    const res = await toggleNovelLike(contentId.value)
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
    const res = await toggleNovelDislike(contentId.value)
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
  interactionLoading.value = true
  try {
    const res = await toggleNovelFavorite(contentId.value)
    if (res.code === 200) {
      interaction.value.favorited = res.data
    }
  } finally {
    interactionLoading.value = false
  }
}

async function onToggleSubscribe() {
  if (!contentId.value || interactionLoading.value) return
  interactionLoading.value = true
  try {
    const res = await toggleNovelSubscribe(contentId.value)
    if (res.code === 200) {
      interaction.value.subscribed = res.data
    }
  } finally {
    interactionLoading.value = false
  }
}

const chapters = ref([
  {
    id: 1,
    index: 1,
    title: '第 1 章 冒险的终点',
    publishTime: '2025-09-01',
    wordCount: 9500,
    isVip: false
  },
  {
    id: 2,
    index: 2,
    title: '第 2 章 魔法师与勇者',
    publishTime: '2025-09-05',
    wordCount: 9800,
    isVip: false
  },
  {
    id: 3,
    index: 3,
    title: '第 3 章 出发',
    publishTime: '2025-09-10',
    wordCount: 10200,
    isVip: false
  },
  {
    id: 4,
    index: 4,
    title: '第 4 章 北境的寒风',
    publishTime: '2025-09-18',
    wordCount: 11000,
    isVip: true
  },
  {
    id: 5,
    index: 5,
    title: '第 5 章 再会',
    publishTime: '2025-09-25',
    wordCount: 11500,
    isVip: true
  },
  {
    id: 6,
    index: 6,
    title: '第 6 章 千年的约定',
    publishTime: '2025-10-01',
    wordCount: 12000,
    isVip: true
  },
  {
    id: 7,
    index: 7,
    title: '第 7 章 魔法都市',
    publishTime: '2025-10-10',
    wordCount: 11800,
    isVip: true
  },
  {
    id: 8,
    index: 8,
    title: '第 8 章 少女的憧憬',
    publishTime: '2025-10-18',
    wordCount: 10900,
    isVip: true
  },
  {
    id: 9,
    index: 9,
    title: '第 9 章 被遗忘的祈祷',
    publishTime: '2025-10-26',
    wordCount: 12300,
    isVip: true
  },
  {
    id: 10,
    index: 10,
    title: '第 10 章 雪原的尽头',
    publishTime: '2025-11-02',
    wordCount: 13000,
    isVip: true
  },
  {
    id: 11,
    index: 11,
    title: '第 11 章 静谧之夜',
    publishTime: '2025-11-10',
    wordCount: 12700,
    isVip: true
  },
  {
    id: 12,
    index: 12,
    title: '第 12 章 北境的雪',
    publishTime: '2025-11-18',
    wordCount: 13500,
    isVip: true
  }
])

const inShelf = ref(false)

const novelWordCountDisplay = computed(() => {
  const n = novel.value.wordCount || 0
  if (n >= 10000) {
    const w = (n / 10000).toFixed(n % 10000 === 0 ? 0 : 1)
    return `${w} 万字`
  }
  return `${n} 字`
})

novel.value.wordCountDisplay = novelWordCountDisplay.value

chapters.value = chapters.value.map((c) => ({
  ...c,
  wordCountDisplay:
      c.wordCount >= 10000
          ? `${(c.wordCount / 10000).toFixed(1)} 万字`
          : `${c.wordCount} 字`
}))

const ascOrder = ref(true)

const orderedChapters = computed(() => {
  const arr = [...chapters.value]
  return ascOrder.value ? arr : arr.slice().reverse()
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
    query: { chapterId }
  })
}

const toggleShelf = () => {
  inShelf.value = !inShelf.value
}

const toggleOrder = () => {
  ascOrder.value = !ascOrder.value
}

onMounted(() => {
  loadInteraction()
  loadAccess()
})
</script>
