<!-- src/views/NovelReader.vue -->
<template>
  <div class="fixed inset-0 bg-slate-950 text-gray-100 overflow-hidden">
    <!-- 顶部：小说阅读器头部 -->
    <NovelReaderHeader
        :show-header="showUi"
        :book-title="novel.title"
        :chapter-title="currentChapter.title"
        :user-avatar="userAvatar"
        :user-nickname="userNickname"
        :user-status="userStatus"
        :user-uid="userUid"
        @back="goDetail"
        @toggle-directory="toggleDirectory"
        @profile="goProfile"
        @mouseenter="handleToolbarEnter"
        @mouseleave="handleToolbarLeave"
    />

    <!-- 中间：正文阅读区域 -->
    <!-- 在 NovelReader.vue 中找到 NovelReaderMain 组件调用处，修改如下： -->

    <!-- 中间：正文阅读区域 -->
    <NovelReaderMain
        ref="readerMainRef"
        :content="currentChapter.content"
        :render-type="currentChapter.renderType"
        :resource-url="currentChapter.resourceUrl"
        :content-root-url="currentChapter.contentRootUrl"
        :chapter-title="currentChapter.title"
        :chapter-info="{
      publishTime: currentChapter.publishTime,
      wordCount: currentChapter.wordCount
    }"
        :settings="settings"
        :show-ui="showUi"
        :has-next-chapter="currentIndex < chapters.length - 1"
        :has-prev-chapter="currentIndex > 0"
        @user-activity="handleUserActivity"
        @toggle-ui="toggleUiManually"
        @scroll-progress="handleScrollProgress"
        @reach-end="handleReachEnd"
        @next-chapter="goNextChapter"
        @prev-chapter="goPrevChapter"
    />

    <!-- 底部：工具栏 -->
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
        @mouseenter="handleToolbarEnter"
        @mouseleave="handleToolbarLeave"
        @user-activity="handleToolbarActivity"
    />

    <!-- 右侧固定按钮：始终显示，不随UI隐藏 -->
    <div class="fixed right-6 bottom-32 z-40 flex flex-col gap-3">
      <!-- 收藏本章 -->
      <button
          class="flex items-center gap-3 rounded-full border border-white/15 bg-slate-900/90 backdrop-blur px-5 py-3 text-sm font-medium transition hover:bg-slate-800/90 min-w-[140px]"
          :disabled="chapterFavoriteLoading || !currentChapter"
          :class="chapterFavoriteLoading ? 'opacity-60 cursor-not-allowed' : ''"
          @click="toggleChapterFavorite"
          title="收藏本章"
      >
        <span class="w-5 h-5 flex-shrink-0">
          <svg v-if="currentChapter?.favorited" xmlns="http://www.w3.org/2000/svg" fill="currentColor" viewBox="0 0 20 20">
            <path d="M5 2a2 2 0 0 0-2 2v13l7-3 7 3V4a2 2 0 0 0-2-2H5Z" />
          </svg>
          <svg v-else xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24" stroke="currentColor">
            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="1.5" d="M6 4.5A1.5 1.5 0 0 1 7.5 3h9A1.5 1.5 0 0 1 18 4.5V20l-6-3-6 3V4.5Z" />
          </svg>
        </span>
        <span>收藏本章</span>
      </button>

      <!-- 快捷键说明 -->
      <button
          class="flex items-center gap-3 rounded-full border border-white/15 bg-slate-900/90 backdrop-blur px-5 py-3 text-sm font-medium transition hover:bg-slate-800/90 min-w-[140px]"
          @click="showShortcutGuide = true"
          title="快捷键说明"
      >
        <span class="w-5 h-5 flex-shrink-0">
          <svg xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24" stroke="currentColor">
            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9.879 7.519c1.171-1.025 3.071-1.025 4.242 0 1.172 1.025 1.172 2.687 0 3.712-.203.179-.43.326-.67.442-.745.361-1.45.999-1.45 1.827v.75M21 12a9 9 0 1 1-18 0 9 9 0 0 1 18 0Zm-9 5.25h.008v.008H12v-.008Z" />
          </svg>
        </span>
        <span>快捷键说明</span>
      </button>

      <!-- 显示/隐藏工具栏 -->
      <button
          class="flex items-center gap-3 rounded-full border border-white/15 bg-slate-900/90 backdrop-blur px-5 py-3 text-sm font-medium transition hover:bg-slate-800/90 min-w-[140px]"
          @click="toggleUiManually"
          :title="showUi ? '隐藏工具栏' : '显示工具栏'"
      >
        <span class="w-5 h-5 flex-shrink-0">
          <!-- 显示工具栏图标 -->
          <svg v-if="!showUi" xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24" stroke="currentColor">
            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M2.036 12.322a1.012 1.012 0 0 1 0-.639C3.423 7.51 7.36 4.5 12 4.5c4.638 0 8.573 3.007 9.963 7.178.07.207.07.431 0 .639C20.577 16.49 16.64 19.5 12 19.5c-4.638 0-8.573-3.007-9.963-7.178Z" />
            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15 12a3 3 0 1 1-6 0 3 3 0 0 1 6 0Z" />
          </svg>
          <!-- 隐藏工具栏图标 -->
          <svg v-else xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24" stroke="currentColor">
            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M3.98 8.223A10.477 10.477 0 0 0 1.934 12C3.226 16.338 7.244 19.5 12 19.5c.993 0 1.953-.138 2.863-.395M6.228 6.228A10.451 10.451 0 0 1 12 4.5c4.756 0 8.773 3.162 10.065 7.498a10.522 10.522 0 0 1-4.293 5.774M6.228 6.228 3 3m3.228 3.228 3.65 3.65m7.894 7.894L21 21m-3.228-3.228-3.65-3.65m0 0a3 3 0 1 0-4.243-4.243m4.242 4.242L9.88 9.88" />
          </svg>
        </span>
        <span>{{ showUi ? '隐藏工具栏' : '显示工具栏' }}</span>
      </button>
    </div>

    <!-- 右侧：章节目录抽屉 -->
    <transition name="fade-slide">
      <aside
          v-if="showDirectory"
          class="fixed top-0 right-0 bottom-0 w-full sm:w-80 bg-slate-900/95 backdrop-blur border-l border-slate-800 z-50 flex flex-col"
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
        <div class="flex-1 overflow-hidden p-3">
          <ChapterList
              :chapters="chapters"
              :current-id="currentChapter.id"
              :show-header="false"
              max-height="max-h-full"
              @select="handleChapterSelect"
          />
        </div>
      </aside>
    </transition>

    <!-- 快捷键说明弹窗 -->
    <transition name="fade">
      <div
          v-if="showShortcutGuide"
          class="fixed inset-0 z-50 flex items-center justify-center bg-black/60 backdrop-blur-sm"
          @click.self="showShortcutGuide = false"
      >
        <div class="bg-slate-900 border border-slate-700 rounded-2xl p-6 max-w-md w-full mx-4 shadow-2xl">
          <div class="flex items-center justify-between mb-4">
            <h3 class="text-lg font-semibold text-gray-100">快捷键说明</h3>
            <button
                class="text-gray-400 hover:text-gray-200"
                @click="showShortcutGuide = false"
            >
              <svg class="w-5 h-5" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M6 18 18 6M6 6l12 12" />
              </svg>
            </button>
          </div>
          <div class="space-y-3 text-sm">
            <div v-for="item in shortcutGroups" :key="item.title" class="space-y-1.5">
              <h4 class="text-xs font-semibold text-gray-400 uppercase">{{ item.title }}</h4>
              <div class="space-y-1">
                <div v-for="shortcut in item.shortcuts" :key="shortcut.key" class="flex items-center justify-between">
                  <span class="text-gray-300">{{ shortcut.desc }}</span>
                  <kbd class="px-2 py-0.5 rounded bg-slate-800 border border-slate-600 text-xs font-mono text-gray-200">
                    {{ shortcut.key }}
                  </kbd>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </transition>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, watch, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import NovelReaderHeader from '@/components/novel/NovelReaderHeader.vue'
import NovelReaderMain from '@/components/novel/NovelReaderMain.vue'
import NovelReaderToolbar from '@/components/novel/NovelReaderToolbar.vue'
import ChapterList from '@/components/novel/ChapterList.vue'
import { fetchNovelInteraction, saveNovelChapterProgress, toggleNovelChapterFavorite } from '@/api/novelInteraction'
import { recordHistory } from '@/api/historyApi'
import { isTokenValid } from '@/js/auth'
import { useUserStore } from '@/js/user'
import { toAbsoluteUrl } from '@/api/novelApi'
import {
  getNovelChapterContent,
  getNovelChapters,
  getNovelDetail,
  resolveCoverUrl
} from '@/api/novelApi'
import { toIdString } from '@/js/id'
import { useBreadcrumbTitlesStore } from '@/stores/breadcrumbTitles'

const route = useRoute()
const router = useRouter()

// ========== 基础数据 ==========
const novelId = ref(toIdString(route.params.id))
const contentId = ref(novelId.value)
const chapterFavoriteLoading = ref(false)
let historyLoginPrompted = false

const novel = ref({
  id: novelId.value,
  title: '',
  coverUrl: ''
})

const userStore = useUserStore()
const userAvatar = computed(() => {
  const a = userStore.user?.avatar
  if (!a) return ''
  return toAbsoluteUrl(a)
})
const userNickname = computed(() => userStore.user?.nickname || userStore.user?.username || '游客')
const userStatus = computed(() => userStore.isLoggedIn ? '已登录' : '未登录')
const userUid = computed(() => userStore.user?.uid ?? localStorage.getItem('uid') ?? '0')

const chapters = ref([])
const currentIndex = ref(0)
const currentChapter = computed(() => chapters.value[currentIndex.value] || {})

// ========== UI 状态 ==========
const showUi = ref(true)
const showDirectory = ref(false)
const showShortcutGuide = ref(false)
const readerMainRef = ref(null)

// ========== 自动隐藏机制（新逻辑：隐藏后不自动显示） ==========
let hideTimer = null
let isOverToolbar = false
const AUTO_HIDE_DELAY = 3000 // 3秒无活动自动隐藏

// 清除自动隐藏定时器
function clearHideTimer() {
  if (hideTimer) {
    clearTimeout(hideTimer)
    hideTimer = null
  }
}

// 启动自动隐藏定时器
function startHideTimer() {
  clearHideTimer()
  // 如果鼠标在工具栏上，或者打开了目录/弹窗，不启动隐藏
  if (isOverToolbar || showDirectory.value || showShortcutGuide.value) {
    return
  }
  hideTimer = setTimeout(() => {
    showUi.value = false
  }, AUTO_HIDE_DELAY)
}

// 处理用户活动（鼠标移动、滚动等）
// 关键变化：不再自动显示UI，只在UI已显示时重置计时器
function handleUserActivity() {
  // 如果UI已经显示，则重置隐藏计时器
  if (showUi.value) {
    startHideTimer()
  }
  // 如果UI已隐藏，不做任何操作（不显示UI）
}

// 工具栏活动（在工具栏上操作）
function handleToolbarActivity() {
  // 工具栏上的操作重新计时
  if (showUi.value) {
    clearHideTimer()
    startHideTimer()
  }
}

// 鼠标进入工具栏区域
function handleToolbarEnter() {
  isOverToolbar = true
  clearHideTimer()
}

// 鼠标离开工具栏区域
function handleToolbarLeave() {
  isOverToolbar = false
  if (showUi.value) {
    startHideTimer()
  }
}

// 手动切换UI显隐（点击右侧按钮）
function toggleUiManually() {
  showUi.value = !showUi.value
  if (showUi.value) {
    // 显示后启动自动隐藏计时
    startHideTimer()
  } else {
    // 手动隐藏时清除计时器
    clearHideTimer()
  }
}

// 手动显示UI（用于打开目录等操作）
function showUiManually() {
  showUi.value = true
  startHideTimer()
}

// ========== 快捷键 ==========
const shortcutGroups = [
  {
    title: '界面控制',
    shortcuts: [
      { key: 'H', desc: '显示/隐藏工具栏' },
      { key: 'F11', desc: '全屏/退出全屏' },
      { key: 'Esc', desc: '关闭弹窗' }
    ]
  },
  {
    title: '正文滚动',
    shortcuts: [
      { key: '↑ / PageUp', desc: '上滑' },
      { key: '↓ / PageDown', desc: '下滑' }
    ]
  },
  {
    title: '其他操作',
    shortcuts: [
      { key: 'C', desc: '收藏/取消收藏本章' },
      { key: 'D', desc: '打开/关闭目录' }
    ]
  }
]

function handleKeydown(e) {
  // 如果正在输入，不处理快捷键
  const tagName = e.target.tagName.toLowerCase()
  if (tagName === 'input' || tagName === 'textarea') {
    return
  }

  // ESC: 关闭所有弹窗（优先级：快捷键说明 → 目录）
  if (e.key === 'Escape') {
    if (showShortcutGuide.value) {
      showShortcutGuide.value = false
      e.preventDefault()
      return
    }
    if (showDirectory.value) {
      showDirectory.value = false
      e.preventDefault()
      return
    }
  }

  // H: 切换UI显隐
  if (e.key === 'h' || e.key === 'H') {
    e.preventDefault()
    toggleUiManually()
    return
  }

  // F11: 全屏
  if (e.key === 'F11') {
    e.preventDefault()
    toggleFullscreen()
    return
  }

  // 正文上滑
  if (e.key === 'ArrowUp' || e.key === 'PageUp') {
    e.preventDefault()
    readerMainRef.value?.scrollUp?.()
    return
  }

  // 正文下滑
  if (e.key === 'ArrowDown' || e.key === 'PageDown') {
    e.preventDefault()
    readerMainRef.value?.scrollDown?.()
    return
  }

  // C: 收藏本章
  if (e.key === 'c' || e.key === 'C') {
    e.preventDefault()
    toggleChapterFavorite()
    return
  }

  // D: 目录
  if (e.key === 'd' || e.key === 'D') {
    e.preventDefault()
    toggleDirectory()
    return
  }
}

// 全屏切换
function toggleFullscreen() {
  if (!document.fullscreenElement) {
    document.documentElement.requestFullscreen().catch((err) => {
      console.warn('全屏失败:', err)
    })
  } else {
    document.exitFullscreen()
  }
}

// ========== 数据加载 ==========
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
      .split(/\r?\n\s*\r?\n/)
      .map((s) => s.replace(/\r?\n/g, '').trim())
      .filter(Boolean)
}

const loadNovelDetail = async () => {
  if (!novelId.value) return
  try {
    const detail = await getNovelDetail(novelId.value)
    if (!detail) return
    useBreadcrumbTitlesStore().setNovelTitle(novelId.value, detail.title)
    novel.value = {
      id: toIdString(detail.id ?? novelId.value),
      title: detail.title ?? '',
      coverUrl: resolveCoverUrl(detail.coverUrl)
    }
  } catch (err) {
    console.error('加载小说详情失败:', err)
  }
}

const loadChapters = async () => {
  if (!novelId.value) return
  try {
    const [chaptersRes, interactionRes] = await Promise.all([
      getNovelChapters(novelId.value),
      fetchNovelInteraction(contentId.value).catch(() => ({ data: null }))
    ])
    const items = chaptersRes?.items ?? []
    const favoriteChapterIds = new Set(
      (interactionRes?.data?.favoriteChapterIds || [])
        .map((id) => toIdString(id))
        .filter(Boolean)
    )
    chapters.value = items.map((item, idx) => {
      const cid = toIdString(item.id ?? item.chapterId)
      return {
        id: cid,
        index: item.chapterIndex ?? item.orderNo ?? idx + 1,
        volumeId: item.volumeId ?? null,
        chapterInVolume: item.chapterInVolume ?? null,
        volumeTitle: item.volumeTitle ?? '',
        title: item.title ?? '',
        publishTime: item.publishTime ?? '',
        wordCount: item.wordCount ?? 0,
        isVip: Boolean(item.isVip),
        favorited: Boolean(item.favorited) || favoriteChapterIds.has(cid),
        content: [],
        renderType: 'TEXT',
        resourceUrl: '',
        contentRootUrl: ''
      }
    })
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
  } catch (err) {
    console.error('加载章节列表失败:', err)
  }
}

const loadChapterContent = async (chapter) => {
  if (!chapter || !chapter.id) return
  if (chapter.content && chapter.content.length) return
  try {
    const res = await getNovelChapterContent(chapter.id)
    chapter.renderType = res?.renderType || 'TEXT'
    chapter.resourceUrl = res?.resourceUrl || ''
    chapter.contentRootUrl = res?.contentRootUrl ?? ''
    chapter.content = chapter.renderType === 'EPUB_HTML' ? [] : formatChapterContent(res?.contentText)
  } catch (err) {
    console.error('加载章节内容失败:', err)
  }
}

// ========== 交互操作 ==========
const toggleChapterFavorite = async () => {
  const chapter = currentChapter.value
  if (!chapter || !chapter.id || chapterFavoriteLoading.value) return
  chapterFavoriteLoading.value = true
  try {
    const res = await toggleNovelChapterFavorite(contentId.value, chapter.id, resolveChapterIndex(chapter))
    if (res.code === 200) {
      chapter.favorited = res.data
      ElMessage.success(res.data ? '已收藏本章' : '已取消收藏')
    }
  } catch (err) {
    console.error('收藏操作失败:', err)
  } finally {
    chapterFavoriteLoading.value = false
  }
}

// 滚动进度保存（节流）
let progressSaveTimer = null
const PROGRESS_SAVE_DELAY = 5000 // 5秒保存一次

function handleScrollProgress(percent) {
  if (progressSaveTimer) {
    clearTimeout(progressSaveTimer)
  }
  progressSaveTimer = setTimeout(() => {
    saveProgress(currentChapter.value, percent)
  }, PROGRESS_SAVE_DELAY)
}

const saveProgress = async (chapter, percent = 0) => {
  if (!chapter || !chapter.id) return
  const idx = resolveChapterIndex(chapter)
  if (!idx) return
  try {
    await saveNovelChapterProgress(contentId.value, chapter.id, idx, percent)
  } catch (err) {
    console.error('保存进度失败:', err)
  }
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
  } catch (err) {
    console.error('记录历史失败:', err)
  }
}

// ========== 阅读设置 ==========
const settings = ref({
  fontSize: 18,
  lineHeight: 1.8,
  theme: 'dark',
  widthMode: 'medium'
})

const updateSettings = (partial) => {
  settings.value = { ...settings.value, ...partial }
  handleToolbarActivity() // 设置改变时重新计时
}

// ========== 章节切换 ==========
const goPrevChapter = async () => {
  if (currentIndex.value <= 0) {
    ElMessage.info('已经是第一章了')
    return
  }
  await saveProgress(currentChapter.value, 0)
  const prev = chapters.value[currentIndex.value - 1]
  if (!prev) return
  router.replace({ path: route.path, query: { ...route.query, chapterId: toIdString(prev.id) } })
}

const goNextChapter = async () => {
  if (currentIndex.value >= chapters.value.length - 1) {
    ElMessage.info('已经是最后一章了')
    return
  }
  await saveProgress(currentChapter.value, 100)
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
    showDirectory.value = false
  }
}

// 章节末尾触发
function handleReachEnd() {
  // 可以在这里做额外处理，比如预加载下一章
}

const toggleDirectory = () => {
  showDirectory.value = !showDirectory.value
  if (showDirectory.value) {
    // 打开目录时显示UI
    showUiManually()
  } else {
    // 关闭目录后恢复计时
    if (showUi.value) {
      startHideTimer()
    }
  }
}

const goDetail = () => {
  router.push(`/novel/${toIdString(novel.value.id)}`)
}

const goProfile = () => {
  const uid = userUid.value
  if (uid && uid !== '0') {
    router.push(`/user/${uid}`)
  }
}

const scrollToTop = () => {
  handleUserActivity()
}

// ========== 生命周期 ==========
onMounted(() => {
  // 初始显示UI并启动3秒计时
  showUiManually()
  loadNovelDetail()
  loadChapters().then(() => {
    if (currentChapter.value) {
      loadChapterContent(currentChapter.value)
    }
  })
  // 监听键盘事件
  document.addEventListener('keydown', handleKeydown, { passive: false })
})

onBeforeUnmount(() => {
  clearHideTimer()
  if (progressSaveTimer) {
    clearTimeout(progressSaveTimer)
  }
  document.removeEventListener('keydown', handleKeydown)
})

// ========== 监听器 ==========
watch(
    () => route.query.chapterId,
    (next) => {
      const targetId = next ? toIdString(next) : ''
      const idx = targetId ? chapters.value.findIndex((c) => toIdString(c.id) === targetId) : -1
      if (idx >= 0) {
        currentIndex.value = idx
        nextTick(() => {
          scrollToTop()
        })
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

// 监听弹窗状态，弹窗打开时阻止自动隐藏
watch([showDirectory, showShortcutGuide], ([dir, guide]) => {
  if (dir || guide) {
    clearHideTimer()
    if (!showUi.value) {
      showUi.value = true
    }
  } else {
    if (showUi.value) {
      startHideTimer()
    }
  }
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

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>
