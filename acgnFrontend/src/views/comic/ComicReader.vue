<template>
  <div class="fixed inset-0 bg-black text-white">
    <!-- Header -->
    <ComicReaderHeader
        :showToolbar="showToolbar"
        :breadcrumbs="breadcrumbTrail"
        :chapter-title="currentChapterTitle"
        :user-avatar="userAvatar"
        :user-nickname="userNickname"
        :user-status="userStatus"
    />

    <!-- Comic Reader Area -->
    <ComicReaderMain
        :currentPage="store.currentPage"
        :zoom="store.zoom"
        :readingMode="store.readingMode"
        :flipMode="store.flipMode"
        :nextPage="store.nextPage"
        :prevPage="store.prevPage"
        :cursor="store.cursor"
        @update:cursor="store.cursor = $event"
        @reader-center-click="handleReaderCenterClick"
        @shortcut-triggered="handleShortcutActivity"
        @toggle-fullscreen="toggleFullscreen"
    />

    <!-- Bottom Toolbar -->
    <ComicReaderToolbar
        :showToolbar="showToolbar"
        :currentPage="store.currentPage"
        :totalPages="store.totalPages"
        :zoom="store.zoom"
        :showSettings="showSettings"
        :readingMode="store.readingMode"
        :pageMode="pageMode"
        :flipMode="store.flipMode"
        :showChapters="showChapters"
        :chapters="chapters"
        :isFullscreen="isFullscreen"
        @update:showSettings="showSettings = $event"
        @update:readingMode="store.readingMode = $event"
        @update:pageMode="pageMode = $event"
        @update:flipMode="store.flipMode = $event"
        @update:showChapters="showChapters = $event"
        @select-chapter="handleSelectChapter"
        @zoom-out="handleZoomOut"
        @zoom-in="handleZoomIn"
        @prev-page="store.prevPage"
        @next-page="store.nextPage"
        @update:currentPage="store.currentPage = $event"
        @match="handleMatchRequest"
        @toggle-fullscreen="toggleFullscreen"
    />

    <!-- Shortcut & toolbar helper buttons -->
    <div class="fixed right-6 bottom-32 z-50 flex flex-col gap-3">
      <button
          class="flex items-center gap-2 px-4 py-2 rounded-full border border-white/20 bg-white/10 backdrop-blur hover:bg-white/20 transition"
          @click="showShortcutGuide = true"
      >
        <HelpCircle class="w-4 h-4" />
        <span class="text-xs font-medium">快捷键说明</span>
      </button>
      <button
          class="flex items-center gap-2 px-4 py-2 rounded-full border border-white/20 bg-white/10 backdrop-blur hover:bg-white/20 transition"
          @click="toggleToolbarVisibility"
      >
        <component :is="showToolbar ? EyeOff : Eye" class="w-4 h-4" />
        <span class="text-xs font-medium">{{ showToolbar ? '隐藏工具栏' : '显示工具栏' }}</span>
      </button>
    </div>

    <!-- Match panel -->
    <transition name="fade">
      <div
          v-if="showMatchPanel"
          class="fixed right-6 bottom-56 z-50 w-72 bg-gray-900/95 border border-white/10 rounded-2xl shadow-2xl px-4 py-5 space-y-3"
      >
        <div class="flex items-center justify-between">
          <div>
            <p class="text-sm font-semibold">漫画匹配</p>
            <p class="text-xs text-gray-400">按 C 键或点击匹配按钮</p>
          </div>
          <button class="text-gray-400 hover:text-white" @click="closeMatchPanel">
            <X class="w-4 h-4" />
          </button>
        </div>
        <p class="text-sm leading-relaxed text-gray-200">{{ matchResult }}</p>
        <div class="flex gap-2">
          <button
              class="w-full py-2 rounded-full bg-blue-500 hover:bg-blue-400 text-sm font-medium transition"
              @click="handleMatchRequest"
          >
            重新匹配
          </button>
          <button
              class="w-28 py-2 rounded-full border border-white/20 bg-white/5 text-sm font-medium text-gray-200 hover:bg-white/10 disabled:opacity-40 disabled:cursor-not-allowed transition"
              :disabled="!matchActive"
              @click="handleRestoreMatch"
          >
            复原
          </button>
        </div>
        <p class="text-xs text-gray-400">再次按 C 键或点击“复原”按钮可恢复至匹配前的设置</p>
      </div>
    </transition>

    <!-- Shortcut guide overlay -->
    <div
        v-if="showShortcutGuide"
        class="fixed inset-0 z-50 bg-black/80 flex items-center justify-center px-4"
    >
      <div class="relative w-full max-w-4xl bg-gray-900 rounded-2xl shadow-2xl p-8 text-white overflow-hidden">
        <button class="absolute top-4 right-4 text-gray-400 hover:text-white" @click="showShortcutGuide = false">
          <X class="w-5 h-5" />
        </button>
        <div>
          <p class="text-sm text-gray-300">漫画阅读器快捷键说明</p>
        </div>
        <div class="grid gap-6 mt-6 md:grid-cols-2">
          <div
              v-for="group in shortcutGroups"
              :key="group.title"
              class="bg-white/5 rounded-xl p-4 border border-white/10"
          >
            <h3 class="text-base font-semibold mb-3">{{ group.title }}</h3>
            <ul class="space-y-2 text-sm text-gray-200">
              <li
                  v-for="shortcut in group.items"
                  :key="shortcut.keys"
                  class="flex items-center justify-between gap-4"
              >
                <span class="text-blue-400 font-semibold">{{ shortcut.keys }}</span>
                <span class="text-right">{{ shortcut.desc }}</span>
              </li>
            </ul>
          </div>
        </div>
      </div>
    </div>

  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, computed } from 'vue'
import { HelpCircle, X, Eye, EyeOff } from 'lucide-vue-next'
import { useReaderStore } from '@/stores/useReaderStore.js'
import { useUserStore } from '@/js/user.js'
import { BASE_URL } from '@/api/request.js'
import ComicReaderHeader from '@/components/comic/ComicReaderHeader.vue'
import ComicReaderMain from '@/components/comic/ComicReaderMain.vue'
import ComicReaderToolbar from '@/components/comic/ComicReaderToolbar.vue'

// 初始化 Pinia 状态
const store = useReaderStore()
const userStore = useUserStore()

// 本组件自身的 UI 状态
const showToolbar = ref(true)
const showSettings = ref(false)
const showChapters = ref(false)
const pageMode = ref('double') // 双页/单页模式
const toolbarTimeoutRef = ref(null)
const mouseIdleTimeoutRef = ref(null)
const TOOLBAR_HIDE_DELAY = 3000
const MOUSE_IDLE_DELAY = 400
const showShortcutGuide = ref(false)
const showMatchPanel = ref(false)
const matchResult = ref('根据屏幕尺寸自动匹配最佳阅读模式。')
const matchPanelTimeoutRef = ref(null)
const MATCH_PANEL_AUTO_CLOSE_DELAY = 2000
const matchOriginalSettings = ref(null)
const matchActive = ref(false)
const isFullscreen = ref(false)

const shortcutGroups = [
  {
    title: '翻页控制',
    items: [
      { keys: '↑ / ← / PgUp / Backspace', desc: '上一页' },
      { keys: '↓ / → / PgDn / 空格', desc: '下一页' }
    ]
  },
  {
    title: '界面控制',
    items: [
      { keys: 'Enter', desc: '显示/隐藏顶部及工具栏' },
      { keys: 'C', desc: '打开/复原漫画匹配' },
      { keys: 'Esc', desc: '关闭弹窗' }
    ]
  }
]

// 章节测试数据
const chapters = [
  { id: 1, title: '第 1 话 冒险的终点', locked: false },
  { id: 2, title: '第 2 话 僧侣的谎言', locked: false },
  { id: 3, title: '第 3 话 苍月草', locked: false },
  { id: 4, title: '第 4 话 魔法使的秘密', locked: false },
  { id: 5, title: '第 5 话 杀人魔法', locked: false },
  { id: 6, title: '第 6 话 新年祭', locked: false },
  { id: 7, title: '第 7 话 魂眠之地', locked: true }
]

const currentChapterTitle = ref(chapters[0]?.title || '')
const breadcrumbBase = ref([
  { label: '首页', to: '/' },
  { label: '葬送的芙莉莲', to: '/comic/1' }
])

const breadcrumbTrail = computed(() => [
  ...breadcrumbBase.value,
  { label: currentChapterTitle.value }
])

const resolveAvatarUrl = (avatarPath) => {
  if (!avatarPath) return ''
  return /^https?:\/\//i.test(avatarPath) ? avatarPath : `${BASE_URL}${avatarPath}`
}

const userAvatar = computed(() => resolveAvatarUrl(userStore.user?.avatar))
const userNickname = computed(() => userStore.user?.nickname || userStore.user?.username || '未登录用户')
const userStatus = computed(() => {
  if (!userStore.user) return '未登录'
  if (userStore.user.status === 0) return '账号已禁用'
  if (userStore.user.vip === 1) return '会员用户'
  return '普通用户'
})

// 工具栏显示控制
const clearToolbarHideTimer = () => {
  if (toolbarTimeoutRef.value) {
    clearTimeout(toolbarTimeoutRef.value)
    toolbarTimeoutRef.value = null
  }
}

const clearMouseIdleTimer = () => {
  if (mouseIdleTimeoutRef.value) {
    clearTimeout(mouseIdleTimeoutRef.value)
    mouseIdleTimeoutRef.value = null
  }
}

const startToolbarHideTimer = () => {
  if (!showToolbar.value) return
  clearToolbarHideTimer()
  toolbarTimeoutRef.value = setTimeout(() => {
    hideToolbar()
  }, TOOLBAR_HIDE_DELAY)
}

const showToolbarTemporarily = () => {
  showToolbar.value = true
  startToolbarHideTimer()
}

const hideToolbar = () => {
  showToolbar.value = false
  clearToolbarHideTimer()
  clearMouseIdleTimer()
}

const toggleToolbarVisibility = () => {
  if (showToolbar.value) {
    hideToolbar()
  } else {
    showToolbarTemporarily()
  }
}

const handleReaderCenterClick = () => {
  if (showToolbar.value) {
    hideToolbar()
  }
}

const handleMouseActivity = () => {
  if (!showToolbar.value) return
  clearToolbarHideTimer()
  clearMouseIdleTimer()
  mouseIdleTimeoutRef.value = setTimeout(() => {
    startToolbarHideTimer()
  }, MOUSE_IDLE_DELAY)
}

const handleShortcutActivity = () => {
  if (!showToolbar.value) return
  clearMouseIdleTimer()
  startToolbarHideTimer()
}

const goToPrevPage = () => {
  if (store.currentPage > 1) {
    store.prevPage()
  }
}

const goToNextPage = () => {
  if (store.currentPage < store.totalPages) {
    store.nextPage()
  }
}

const clearMatchPanelTimer = () => {
  if (matchPanelTimeoutRef.value) {
    clearTimeout(matchPanelTimeoutRef.value)
    matchPanelTimeoutRef.value = null
  }
}

const openMatchPanel = () => {
  showMatchPanel.value = true
  clearMatchPanelTimer()
  matchPanelTimeoutRef.value = setTimeout(() => {
    showMatchPanel.value = false
    matchPanelTimeoutRef.value = null
  }, MATCH_PANEL_AUTO_CLOSE_DELAY)
}

const closeMatchPanel = () => {
  showMatchPanel.value = false
  clearMatchPanelTimer()
}

const handleMatchRequest = () => {
  if (!matchActive.value) {
    matchOriginalSettings.value = {
      readingMode: store.readingMode,
      pageMode: pageMode.value,
      zoom: store.zoom
    }
  }
  const width = window.innerWidth
  let recommendedReadingMode = 'leftRight'
  let recommendedPageMode = 'double'
  if (width < 768) {
    recommendedReadingMode = 'upDown'
    recommendedPageMode = 'single'
    matchResult.value = '检测到窄屏设备，已切换为单页上下滚动模式。'
  } else if (width < 1280) {
    recommendedReadingMode = 'leftRight'
    recommendedPageMode = 'single'
    matchResult.value = '检测到中等屏幕，推荐单页左右翻页模式。'
  } else {
    recommendedReadingMode = 'leftRight'
    recommendedPageMode = 'double'
    matchResult.value = '检测到宽屏，推荐双页左右翻页模式。'
  }
  store.readingMode = recommendedReadingMode
  store.pageMode = recommendedPageMode
  pageMode.value = recommendedPageMode
  const recommendedZoom = Math.min(Math.max(Math.round((width / 1440) * 100), 80), 140)
  store.zoom = recommendedZoom
  matchResult.value += ` 推荐缩放至 ${recommendedZoom}%。`
  matchActive.value = true
  openMatchPanel()
  showToolbarTemporarily()
}

const handleRestoreMatch = () => {
  if (!matchActive.value || !matchOriginalSettings.value) return
  store.readingMode = matchOriginalSettings.value.readingMode
  store.pageMode = matchOriginalSettings.value.pageMode
  pageMode.value = matchOriginalSettings.value.pageMode
  store.zoom = matchOriginalSettings.value.zoom
  matchResult.value = '已恢复匹配前的设置。'
  matchActive.value = false
  matchOriginalSettings.value = null
  openMatchPanel()
}

const handleMatchShortcut = () => {
  if (matchActive.value) {
    handleRestoreMatch()
  } else {
    handleMatchRequest()
  }
}

const handleKeydown = (event) => {
  const target = event.target
  const tagName = target?.tagName
  const isTypingElement = tagName === 'INPUT' || tagName === 'TEXTAREA' || target?.isContentEditable
  if (isTypingElement) return

  if (event.key === 'Escape') {
    if (showShortcutGuide.value) {
      showShortcutGuide.value = false
      event.preventDefault()
      return
    }
    if (showMatchPanel.value) {
      closeMatchPanel()
      event.preventDefault()
      return
    }
  }

  if (showShortcutGuide.value) return

  const prevKeys = ['ArrowUp', 'ArrowLeft', 'PageUp', 'Backspace']
  const nextKeys = ['ArrowDown', 'ArrowRight', 'PageDown', ' ', 'Spacebar']

  if (prevKeys.includes(event.key)) {
    event.preventDefault()
    goToPrevPage()
    handleShortcutActivity()
    return
  }

  if (nextKeys.includes(event.key)) {
    event.preventDefault()
    goToNextPage()
    handleShortcutActivity()
    return
  }

  if (event.key === 'Enter') {
    event.preventDefault()
    toggleToolbarVisibility()
    return
  }

  if (event.key === 'c' || event.key === 'C') {
    event.preventDefault()
    handleMatchShortcut()
    return
  }
}

// 生命周期
const getFullscreenElement = () =>
    document.fullscreenElement ||
    document.webkitFullscreenElement ||
    document.mozFullScreenElement ||
    document.msFullscreenElement

const updateFullscreenState = () => {
  isFullscreen.value = !!getFullscreenElement()
}

const enterFullscreen = () => {
  const elem = document.documentElement
  if (elem.requestFullscreen) return elem.requestFullscreen()
  if (elem.webkitRequestFullscreen) return elem.webkitRequestFullscreen()
  if (elem.mozRequestFullScreen) return elem.mozRequestFullScreen()
  if (elem.msRequestFullscreen) return elem.msRequestFullscreen()
}

const exitFullscreen = () => {
  if (document.exitFullscreen) return document.exitFullscreen()
  if (document.webkitExitFullscreen) return document.webkitExitFullscreen()
  if (document.mozCancelFullScreen) return document.mozCancelFullScreen()
  if (document.msExitFullscreen) return document.msExitFullscreen()
}

const toggleFullscreen = async () => {
  if (isFullscreen.value) {
    await exitFullscreen()
  } else {
    await enterFullscreen()
  }
}

onMounted(() => {
  window.addEventListener('keydown', handleKeydown)
  window.addEventListener('mousemove', handleMouseActivity)
  document.addEventListener('fullscreenchange', updateFullscreenState)
  document.addEventListener('webkitfullscreenchange', updateFullscreenState)
  document.addEventListener('mozfullscreenchange', updateFullscreenState)
  document.addEventListener('MSFullscreenChange', updateFullscreenState)
  showToolbarTemporarily()
  updateFullscreenState()
})
onUnmounted(() => {
  window.removeEventListener('keydown', handleKeydown)
  window.removeEventListener('mousemove', handleMouseActivity)
  document.removeEventListener('fullscreenchange', updateFullscreenState)
  document.removeEventListener('webkitfullscreenchange', updateFullscreenState)
  document.removeEventListener('mozfullscreenchange', updateFullscreenState)
  document.removeEventListener('MSFullscreenChange', updateFullscreenState)
  clearToolbarHideTimer()
  clearMouseIdleTimer()
  clearMatchPanelTimer()
})

// 放大缩小
const handleZoomIn = () => {
  store.zoom = Math.min(store.zoom + 10, 200)
}
const handleZoomOut = () => {
  store.zoom = Math.max(store.zoom - 10, 50)
}

// 章节选择
const handleSelectChapter = (chapterId) => {
  console.log(`Selecting chapter: ${chapterId}`)
  const selectedChapter = chapters.find((chapter) => chapter.id === chapterId)
  if (selectedChapter) {
    currentChapterTitle.value = selectedChapter.title
  }
  showChapters.value = false
  store.currentPage = 1
}
</script>
