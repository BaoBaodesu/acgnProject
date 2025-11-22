<!-- src/views/NovelDetail.vue：小说详情页 -->
<template>
  <div class="min-h-screen bg-slate-950 text-gray-100">
    <div class="max-w-6xl mx-auto px-4 py-6 space-y-6">
      <!-- 面包屑 -->
      <nav class="text-xs text-gray-400 flex items-center gap-1">
        <button class="hover:text-gray-200" @click="goHome">首页</button>
        <span>/</span>
        <button class="hover:text-gray-200" @click="goNovelHome">小说</button>
        <span>/</span>
        <span class="text-gray-300 truncate">{{ novel.title }}</span>
      </nav>

      <!-- 顶部：封面 + 基本信息 -->
      <section
          class="flex flex-col gap-4 md:flex-row md:gap-6 rounded-2xl bg-slate-900/80 p-4 md:p-5 border border-slate-800 shadow-sm"
      >
        <!-- 封面 -->
        <div class="flex-shrink-0">
          <div
              class="relative w-40 sm:w-44 md:w-48 lg:w-52 aspect-[148/210]
                   rounded-xl overflow-hidden bg-slate-800 border border-slate-700/80"
          >
            <img
                :src="novel.cover"
                :alt="novel.title"
                class="w-full h-full object-cover"
            />
            <div
                v-if="novel.statusLabel"
                class="absolute top-2 left-2 px-2 py-0.5 rounded text-[11px] font-medium
                     bg-black/70 text-white backdrop-blur"
            >
              {{ novel.statusLabel }}
            </div>
          </div>
        </div>

        <!-- 文本信息 -->
        <div class="flex-1 flex flex-col gap-3">
          <!-- 标题 + 作者 -->
          <div class="space-y-1">
            <h1 class="text-2xl md:text-3xl font-semibold leading-tight">
              {{ novel.title }}
            </h1>
            <p v-if="novel.author" class="text-sm text-gray-300">
              作者：<span class="text-gray-100">{{ novel.author }}</span>
            </p>
          </div>

          <!-- 标签 -->
          <div v-if="novel.tags && novel.tags.length" class="flex flex-wrap gap-2">
            <span
                v-for="tag in novel.tags"
                :key="tag"
                class="px-2 py-0.5 rounded-full bg-slate-800 text-[11px] text-gray-200 border border-slate-700"
            >
              {{ tag }}
            </span>
          </div>

          <!-- Meta 信息：状态 / 字数 / 更新 / 人气 -->
          <div class="flex flex-wrap gap-x-4 gap-y-1 text-xs text-gray-300">
            <span v-if="novel.statusLabel">状态：{{ novel.statusLabel }}</span>
            <span v-if="novel.wordCountDisplay">字数：{{ novel.wordCountDisplay }}</span>
            <span v-if="novel.updatedAtDisplay">最近更新：{{ novel.updatedAtDisplay }}</span>
            <span v-if="novel.popularity">人气：{{ novel.popularity }}</span>
            <span v-if="novel.favoriteCount">收藏：{{ novel.favoriteCount }}</span>
          </div>

          <!-- 简介 -->
          <p class="mt-1 text-sm leading-relaxed text-gray-200 line-clamp-4 md:line-clamp-none">
            {{ novel.intro }}
          </p>

          <!-- 操作按钮 -->
          <div class="mt-2 flex flex-wrap items-center gap-3">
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
                class="inline-flex items-center justify-center rounded-full border border-slate-600
                     px-4 py-2 text-xs text-gray-100 hover:bg-slate-800 transition"
                @click="continueReading"
            >
              续看：{{ novel.lastReadChapterTitle }}
            </button>

            <button
                type="button"
                class="inline-flex items-center justify-center rounded-full border border-slate-600
                     px-4 py-2 text-xs text-gray-100 hover:bg-slate-800 transition"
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
            class="rounded-2xl bg-slate-900/80 p-4 md:p-5 border border-slate-800 shadow-sm space-y-3"
        >
          <div class="flex items-center justify-between mb-1">
            <h2 class="text-base font-semibold text-gray-100">章节目录</h2>
            <span class="text-xs text-gray-400">
              共 {{ chapters.length }} 章
            </span>
          </div>

          <!-- 排序切换 -->
          <div class="flex items-center justify-between text-xs mb-1">
            <span class="text-gray-500">点击章节标题即可开始阅读</span>
            <button
                type="button"
                class="text-gray-300 hover:text-blue-400"
                @click="toggleOrder"
            >
              {{ ascOrder ? '升序（1 → N）' : '倒序（N → 1）' }}
            </button>
          </div>

          <div
              class="max-h-[520px] overflow-y-auto rounded-xl border border-slate-800/80 bg-slate-950/40"
          >
            <ul class="divide-y divide-slate-800/80">
              <li
                  v-for="chapter in orderedChapters"
                  :key="chapter.id"
                  class="px-3 py-2.5 text-sm flex items-center gap-3 cursor-pointer hover:bg-slate-800/80"
                  @click="readChapter(chapter.id)"
              >
                <span class="text-xs text-gray-500 shrink-0 w-10">
                  第 {{ chapter.index }} 章
                </span>
                <div class="flex-1 min-w-0">
                  <p
                      class="text-gray-100 truncate hover:text-blue-400"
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
                    class="text-[11px] px-1.5 py-0.5 rounded-full bg-amber-500/15 text-amber-300 border border-amber-500/50"
                >
                  VIP
                </span>
              </li>
            </ul>
          </div>
        </div>

        <!-- 右侧：作品信息面板 -->
        <aside
            class="rounded-2xl bg-slate-900/80 p-4 md:p-5 border border-slate-800 shadow-sm space-y-4"
        >
          <h2 class="text-base font-semibold text-gray-100">作品信息</h2>

          <dl class="space-y-2 text-xs text-gray-300">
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
                      class="px-2 py-0.5 rounded-full bg-slate-800 text-[11px] text-gray-200 border border-slate-700"
                  >
                    {{ tag }}
                  </span>
                </div>
              </dd>
            </div>
          </dl>

          <!-- 简短说明 -->
          <div class="pt-2 border-t border-slate-800/80 text-xs text-gray-400 leading-relaxed">
            本页为小说详情与章节目录展示页面。后续接入后端时，只需要用实际接口数据替换
            novel 与 chapters 的静态数据即可，无需调整整体结构。
          </div>
        </aside>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import testCover from '@/assets/images/Ave Mujica123.png'

const route = useRoute()
const router = useRouter()

// 路由中的小说 ID（实际项目中可用它去请求后端）
const novelId = route.params.id

// 静态测试数据：后续可替换为接口返回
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

// 书架状态（实际项目可从用户接口或 Pinia 里拿）
const inShelf = ref(false)

// 字数展示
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

// 目录排序：true 升序，false 倒序
const ascOrder = ref(true)

const orderedChapters = computed(() => {
  const arr = [...chapters.value]
  if (ascOrder.value) return arr
  return arr.slice().reverse()
})

// 路由跳转相关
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
  // 这里的路由路径按你的阅读页实际路由来改，这里示例为 /novel/:id/read?chapterId=
  router.push({
    path: `/novel/${novel.value.id}/read`,
    query: { chapterId: chapterId }
  })
}

const toggleShelf = () => {
  inShelf.value = !inShelf.value
  // 实际项目中可在这里调用「加入/移除书架」接口
}

const toggleOrder = () => {
  ascOrder.value = !ascOrder.value
}
</script>
