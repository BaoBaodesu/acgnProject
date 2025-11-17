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
        @reader-mousemove="handleMouseMove"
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
    />

    <!-- Page Turn Hint -->
    <div
        v-if="store.readingMode === 'leftRight' && showToolbar"
        class="fixed top-1/2 left-1/2 transform -translate-x-1/2 -translate-y-1/2 bg-black/70 px-4 py-2 rounded text-sm pointer-events-none"
    >
      没有上一话啦
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, computed } from 'vue'
import { useReaderStore } from '@/js/useReaderStore.js'
import { useUserStore } from '@/js/user.js'
import { BASE_URL } from '@/api/request.js'
import ComicReaderHeader from '@/components/comic/ComicReaderHeader.vue'
import { useUserStore } from '@/js/user.js'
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
  if (userStore.user.vip === 1) return 'VIP 会员'
  return '普通用户'
})

// 鼠标移动时显示工具栏
const handleMouseMove = () => {
  showToolbar.value = true
  if (toolbarTimeoutRef.value) clearTimeout(toolbarTimeoutRef.value)
  toolbarTimeoutRef.value = setTimeout(() => {
    showToolbar.value = false
  }, 3000)
}

// 生命周期
onMounted(() => {
  window.addEventListener('mousemove', handleMouseMove)
})
onUnmounted(() => {
  window.removeEventListener('mousemove', handleMouseMove)
  if (toolbarTimeoutRef.value) clearTimeout(toolbarTimeoutRef.value)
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
