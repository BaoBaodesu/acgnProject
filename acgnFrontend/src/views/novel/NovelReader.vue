<!-- src/views/NovelReader.vue -->
<template>
  <div class="fixed inset-0 bg-slate-950 text-gray-100 overflow-hidden">
    <!-- 顶部：小说阅读器头部 -->
    <NovelReaderHeader
        :show-header="showUi"
        :book-title="novel.title"
        :chapter-title="currentChapter.title"
        :user-avatar="user.avatar"
        :user-nickname="user.nickname"
        :user-status="user.status"
        @back="goDetail"
        @toggle-directory="toggleDirectory"
    />

    <!-- 中间：正文阅读区域 -->
    <NovelReaderMain
        :content="currentChapter.content"
        :settings="settings"
        :show-ui="showUi"
        @user-activity="handleUserActivity"
    />

    <!-- 底部：工具栏（字体、行距、上一章 / 下一章等） -->
    <NovelReaderToolbar
        :show-toolbar="showUi"
        :font-size="settings.fontSize"
        :line-height="settings.lineHeight"
        :theme="settings.theme"
        :width-mode="settings.widthMode"
        :current-chapter-index="currentChapter.index"
        :total-chapters="chapters.length"
        @update-setting="updateSettings"
        @prev-chapter="goPrevChapter"
        @next-chapter="goNextChapter"
        @open-directory="toggleDirectory"
    />

    <div class="fixed right-6 bottom-32 z-40 flex flex-col gap-3">
      <button
          class="flex items-center gap-2 rounded-full border border-white/15 bg-white/10 backdrop-blur px-4 py-2 text-xs font-medium transition hover:bg-white/20"
          :disabled="chapterFavoriteLoading || !currentChapter"
          :class="chapterFavoriteLoading ? 'opacity-60 cursor-not-allowed' : ''"
          @click="toggleChapterFavorite"
      >
        <span class="w-4 h-4">
          <svg v-if="currentChapter?.favorited" xmlns="http://www.w3.org/2000/svg" fill="currentColor" viewBox="0 0 20 20">
            <path d="M5 2a2 2 0 0 0-2 2v13l7-3 7 3V4a2 2 0 0 0-2-2H5Z" />
          </svg>
          <svg v-else xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24" stroke="currentColor">
            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="1.5" d="M6 4.5A1.5 1.5 0 0 1 7.5 3h9A1.5 1.5 0 0 1 18 4.5V20l-6-3-6 3V4.5Z" />
          </svg>
        </span>
        <span>{{ currentChapter?.favorited ? '已收藏本章' : '收藏本章' }}</span>
      </button>
    </div>

    <!-- 右侧：章节目录抽屉，复用 ChapterList 组件 -->
    <transition name="fade-slide">
      <aside
          v-if="showDirectory"
          class="fixed top-0 right-0 bottom-0 w-full sm:w-80 bg-slate-900/95 border-l border-slate-800 z-40 flex flex-col"
      >
        <header class="px-4 py-3 flex items-center justify-between border-b border-slate-800">
          <h2 class="text-sm font-semibold text-gray-100">章节目录</h2>
          <button
              type="button"
              class="text-xs text-gray-400 hover:text-gray-200"
              @click="toggleDirectory"
          >
            关闭
          </button>
        </header>
        <div class="flex-1 p-3">
          <ChapterList
              :chapters="chapters"
              :current-id="currentChapter.id"
              :show-header="false"
              max-height="max-h-[calc(100vh-4rem)]"
              @select="handleChapterSelect"
          />
        </div>
      </aside>
    </transition>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import NovelReaderHeader from '@/components/novel/NovelReaderHeader.vue'
import NovelReaderMain from '@/components/novel/NovelReaderMain.vue'
import NovelReaderToolbar from '@/components/novel/NovelReaderToolbar.vue'
import ChapterList from '@/components/novel/ChapterList.vue'
import { saveNovelChapterProgress, toggleNovelChapterFavorite } from '@/api/novelInteraction'
import { recordHistory } from '@/api/historyApi'
import { isTokenValid } from '@/js/auth'
import {
  getNovelChapterContent,
  getNovelChapters,
  getNovelDetail,
  resolveCoverUrl
} from '@/api/novelApi'
import { toIdString } from '@/js/id'

const route = useRoute()
const router = useRouter()

// 路由里的小说 id（实际项目中可用于请求后端）
const novelId = ref(toIdString(route.params.id))
const contentId = ref(novelId.value)
const chapterFavoriteLoading = ref(false)
let historyLoginPrompted = false

// 静态测试用小说信息，接接口后替换为接口数据即可
const novel = ref({
  id: novelId.value,
  title: '',
  coverUrl: ''
})

// 用户信息（先用静态数据）
const user = ref({
  avatar: '',
  nickname: '测试用户',
  status: '已登录'
})

// 章节列表（实际使用时从 /novel/:id/chapters 接口获取）
const chapters = ref([])

// 当前章节 index（在 chapters 中的下标）
const currentIndex = ref(0)

const currentChapter = computed(() => chapters.value[currentIndex.value] || chapters.value[0] || {})

const resolveChapterIndex = (chapter) => {
  if (!chapter) return 0
  const index = chapter.index ?? chapter.chapterIndex ?? 0
  if (index) return index
  const fallback = currentIndex.value + 1
  return fallback > 0 ? fallback : 0
}

const formatChapterContent = (text) => {
  if (!text) return []
  if (Array.isArray(text)) return text
  return String(text)
      .split(/\n{2,}|\r?\n/)
      .map((s) => s.trim())
      .filter(Boolean)
}

const loadNovelDetail = async () => {
  if (!novelId.value) return
  const detail = await getNovelDetail(novelId.value)
  if (!detail) return
  novel.value = {
    id: toIdString(detail.id ?? novelId.value),
    title: detail.title ?? '',
    coverUrl: resolveCoverUrl(detail.coverUrl)
  }
}

const loadChapters = async () => {
  if (!novelId.value) return
  const { items } = await getNovelChapters(novelId.value)
  chapters.value = items.map((item, idx) => ({
    id: toIdString(item.id ?? item.chapterId),
    index: item.chapterIndex ?? item.orderNo ?? idx + 1,
    title: item.title ?? '',
    publishTime: item.publishTime ?? '',
    wordCount: item.wordCount ?? 0,
    isVip: Boolean(item.isVip),
    content: []
  }))
  const targetId = route.query.chapterId ? toIdString(route.query.chapterId) : ''
  const initialIndex = targetId
      ? chapters.value.findIndex((c) => toIdString(c.id) === targetId)
      : 0
  currentIndex.value = initialIndex >= 0 ? initialIndex : 0
  const activeChapter = chapters.value[currentIndex.value]
  if (activeChapter && (!route.query.chapterId || toIdString(route.query.chapterId) !== toIdString(activeChapter.id))) {
    router.replace({
      path: route.path,
      query: { ...route.query, chapterId: toIdString(activeChapter.id) }
    })
  }
}

const loadChapterContent = async (chapter) => {
  if (!chapter || !chapter.id) return
  if (chapter.content && chapter.content.length) return
  const res = await getNovelChapterContent(chapter.id)
  chapter.content = formatChapterContent(res?.contentText)
}

const toggleChapterFavorite = async () => {
  const chapter = currentChapter.value
  if (!chapter || !chapter.id || chapterFavoriteLoading.value) return
  chapterFavoriteLoading.value = true
  try {
    const res = await toggleNovelChapterFavorite(contentId.value, chapter.id, resolveChapterIndex(chapter))
    if (res.code === 200) {
      chapter.favorited = res.data
    }
  } finally {
    chapterFavoriteLoading.value = false
  }
}

const saveProgress = async (chapter, percent = 0) => {
  if (!chapter || !chapter.id) return
  const idx = resolveChapterIndex(chapter)
  if (!idx) return
  await saveNovelChapterProgress(contentId.value, chapter.id, idx, percent)
}

const recordNovelHistory = async (chapter) => {
  if (!chapter || !chapter.id || !contentId.value) return
  if (!isTokenValid()) {
    if (!historyLoginPrompted) {
      ElMessage.info('登录后才能记录阅读历史')
      historyLoginPrompted = true
    }
    return
  }
  const idx = resolveChapterIndex(chapter)
  try {
    await recordHistory({
      contentId: toIdString(contentId.value),
      contentType: 4,
      progressValue: idx,
      extra: {
        chapterId: toIdString(chapter.id),
        chapterIndex: idx,
        chapterTitle: chapter.title
      }
    })
  } catch {}
}

// 阅读设置（字体大小、行距、主题、版面宽度）
const settings = ref({
  fontSize: 18, // px
  lineHeight: 1.8,
  theme: 'dark', // dark / light / eye
  widthMode: 'medium' // narrow / medium / wide
})

// UI 显示控制（头部 + 底部工具栏）
const showUi = ref(true)
const showDirectory = ref(false)
let hideTimer = null

const handleUserActivity = () => {
  showUi.value = true
  if (hideTimer) clearTimeout(hideTimer)
  hideTimer = setTimeout(() => {
    showUi.value = false
  }, 2500)
}

// 更新阅读设置（从底部工具栏传入部分字段）
const updateSettings = (partial) => {
  settings.value = { ...settings.value, ...partial }
}

// 切换章节相关
const goPrevChapter = async () => {
  if (currentIndex.value <= 0) return
  await saveProgress(currentChapter.value, 0)
  const prev = chapters.value[currentIndex.value - 1]
  if (!prev) return
  router.replace({ path: route.path, query: { ...route.query, chapterId: toIdString(prev.id) } })
}

const goNextChapter = async () => {
  if (currentIndex.value >= chapters.value.length - 1) return
  await saveProgress(currentChapter.value, 0)
  const next = chapters.value[currentIndex.value + 1]
  if (!next) return
  router.replace({ path: route.path, query: { ...route.query, chapterId: toIdString(next.id) } })
}

const handleChapterSelect = async (id) => {
  const normalizedId = toIdString(id)
  const idx = chapters.value.findIndex((c) => toIdString(c.id) === normalizedId)
  if (idx !== -1) {
    await saveProgress(currentChapter.value, 0)
    router.replace({ path: route.path, query: { ...route.query, chapterId: normalizedId } })
  }
}

// 展开 / 关闭章节目录
const toggleDirectory = () => {
  showDirectory.value = !showDirectory.value
}

// 返回小说详情页
const goDetail = () => {
  router.push(`/novel/${toIdString(novel.value.id)}`)
}

// 回到正文顶部
const scrollToTop = () => {
  // 具体滚动逻辑放在 NovelReaderMain 里会更细致，
  // 这里通过事件通知子组件自行处理也可以。
  // 先简单触发一次 UI 显示，避免用户不知道章节切换了。
  handleUserActivity()
}

onMounted(() => {
  handleUserActivity()
  loadNovelDetail()
  loadChapters().then(() => {
    if (currentChapter.value) {
      loadChapterContent(currentChapter.value)
    }
  })
})

watch(
    () => route.query.chapterId,
    (next) => {
      const targetId = next ? toIdString(next) : ''
      const idx = targetId ? chapters.value.findIndex((c) => toIdString(c.id) === targetId) : -1
      if (idx >= 0) {
        currentIndex.value = idx
        scrollToTop()
      }
    }
)

watch(
    currentChapter,
    (next) => {
      if (next && next.id) {
        loadChapterContent(next)
        recordNovelHistory(next)
      }
    },
    { immediate: true }
)

watch(
    () => route.params.id,
    (next) => {
      novelId.value = toIdString(next)
      contentId.value = novelId.value
      loadNovelDetail()
      loadChapters().then(() => {
        if (currentChapter.value) {
          loadChapterContent(currentChapter.value)
        }
      })
    }
)

onBeforeUnmount(() => {
  if (hideTimer) clearTimeout(hideTimer)
})
</script>

<style scoped>
.fade-slide-enter-active,
.fade-slide-leave-active {
  transition: all 0.2s ease;
}
.fade-slide-enter-from,
.fade-slide-leave-to {
  opacity: 0;
  transform: translateX(20px);
}
</style>
