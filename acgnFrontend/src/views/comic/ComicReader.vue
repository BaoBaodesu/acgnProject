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
        :detail-to="detailLink"
        :comic-id="comicId"
        :initial-followed="comicFollowed"
    />

    <!-- Comic Reader Area -->
    <div v-if="loadError" class="absolute inset-0 flex items-center justify-center bg-black/80 text-white z-40">
      <div class="bg-gray-900 border border-white/10 rounded-2xl px-6 py-5 space-y-4 text-center shadow-2xl">
        <p class="text-lg font-semibold">加载漫画数据失败</p>
        <p class="text-sm text-gray-300">{{ loadError }}</p>
        <button
            class="px-4 py-2 rounded-full bg-blue-500 hover:bg-blue-400 transition text-sm font-medium"
            @click="retryLoadComic"
        >
          重试
        </button>
      </div>
    </div>

    <div v-else>
      <transition name="fade">
        <div
            v-if="isLoading"
            class="absolute inset-0 flex items-center justify-center bg-black/60 text-white z-30"
        >
          <div class="animate-pulse text-sm text-gray-200">正在加载漫画数据...</div>
        </div>
      </transition>

      <ComicReaderMain
          :currentPage="store.currentPage"
          :zoom="store.zoom"
          :readingMode="store.readingMode"
          :flipMode="store.flipMode"
          :nextPage="store.nextPage"
          :prevPage="store.prevPage"
          :cursor="store.cursor"
          :next-chapter-title="nextChapterTitle"
          @update:cursor="store.cursor = $event"
          @reader-center-click="handleReaderCenterClick"
          @shortcut-triggered="handleShortcutActivity"
          @toggle-fullscreen="toggleFullscreen"
          @request-next-chapter="handleRequestNextChapter"
      />
    </div>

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
        :current-chapter-title="currentChapterTitle"
        :chapter-favorited="currentChapter?.favorited"
        :chapter-favorite-loading="chapterFavoriteLoading"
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
        @toggle-comments="toggleCommentPanel"
        @toggle-chapter-favorite="onToggleChapterFavorite"
    />

    <Transition name="fade">
      <div v-if="showCommentPanel" class="fixed inset-0 z-50">
        <div class="absolute inset-0 bg-black/60" @click="closeCommentPanel"></div>
        <div class="absolute right-0 top-0 h-full w-full max-w-md bg-white text-slate-800 shadow-2xl flex flex-col">
          <div class="flex items-center justify-between px-5 py-4 border-b border-slate-200">
            <div>
              <p class="text-base font-semibold">单话评论</p>
              <p class="text-xs text-slate-500">{{ currentChapterTitle || '当前章节' }}</p>
            </div>
            <button class="text-slate-400 hover:text-slate-600" @click="closeCommentPanel">
              <X class="w-5 h-5" />
            </button>
          </div>
          <div class="flex-1 overflow-y-auto px-5 py-4">
            <CommentSection
              ref="commentSectionRef"
              :total="commentDisplayTotal"
              :comments="commentList"
              v-model:order="commentOrder"
              :loading="commentLoading"
              :showLoadMore="commentHasMore"
              :userAvatar="commentUserAvatar"
              :placeholder="commentPlaceholder"
              @submit="handlePostComment"
              @like="handleCommentLike"
              @dislike="handleCommentDislike"
              @report="handleCommentReport"
              @reply="handleCommentReply"
              @load-more="loadMoreComments"
              @load-replies="handleLoadReplies"
            />
          </div>
        </div>
      </div>
    </Transition>

    <!-- Shortcut & toolbar helper buttons -->
    <div class="fixed right-6 bottom-32 z-50 flex flex-col gap-3">
      <button
          class="flex items-center gap-2 px-4 py-2 rounded-full border border-white/20 bg-white/10 backdrop-blur hover:bg-white/20 transition"
          :disabled="chapterFavoriteLoading || !currentChapter"
          :class="chapterFavoriteLoading ? 'opacity-60 cursor-not-allowed' : ''"
          @click="onToggleChapterFavorite"
      >
        <component :is="currentChapter?.favorited ? BookmarkIcon : BookmarkOutline" class="w-4 h-4" />
        <span class="text-xs font-medium">{{ currentChapter?.favorited ? '已收藏本话' : '收藏本话' }}</span>
      </button>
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
import { ref, onMounted, onUnmounted, computed, watch, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { HelpCircle, X, Eye, EyeOff } from 'lucide-vue-next'
import { ElMessage } from 'element-plus'
import { BookmarkIcon } from '@heroicons/vue/24/solid'
import { BookmarkIcon as BookmarkOutline } from '@heroicons/vue/24/outline'
import { useReaderStore } from '@/stores/useReaderStore.js'
import { useUserStore } from '@/js/user.js'
import { isTokenValid } from '@/js/auth'
import { BASE_URL } from '@/api/request.js'
import { getComicDetail, getComicChapters, getChapterPages, toAbsoluteUrl } from '@/api/comicApi.js'
import { saveComicChapterProgress, toggleComicChapterFavorite } from '@/api/comicInteraction'
import { recordHistory } from '@/api/historyApi'
import CommentSection from '@/components/CommentSection.vue'
import ComicReaderHeader from '@/components/comic/ComicReaderHeader.vue'
import ComicReaderMain from '@/components/comic/ComicReaderMain.vue'
import ComicReaderToolbar from '@/components/comic/ComicReaderToolbar.vue'
import { toIdString } from '@/js/id'
import { fetchComicInteraction } from '@/api/comicInteraction'
import defaultAvatar from '@/assets/avatar.png'
import {
  CommentTargetType,
  cancelDislikeComment,
  cancelLikeComment,
  dislikeComment as dislikeCommentApi,
  fetchCommentTree,
  fetchReplies,
  likeComment as likeCommentApi,
  postComment,
  reportComment as reportCommentApi
} from '@/api/comment'

// 初始化 Pinia 状态
const store = useReaderStore()
const userStore = useUserStore()
const route = useRoute()
const router = useRouter()

// 业务数据
const comicId = ref(route.params.id ? String(route.params.id) : (route.query.comicId ? String(route.query.comicId) : ''))
const comicFollowed = ref(false)
const detail = ref(null)
const chapters = ref([])
const currentChapterId = ref(route.query.chapterId ? String(route.query.chapterId) : null)
const isLoading = ref(false)
const loadError = ref(null)
const chapterFavoriteLoading = ref(false)
let historyLoginPrompted = false


// 本组件自身的 UI 状态
const showToolbar = ref(true)
const showSettings = ref(false)
const showChapters = ref(false)
const pageMode = computed({
  get: () => store.pageMode,
  set: (val) => {
    store.pageMode = val
  }
})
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
const detailLink = computed(() => (comicId.value ? { name: 'ComicDetail', params: { id: comicId.value } } : null))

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

const formatChapterName = (item) => {
  if (!item) return ''
  const no = item.chapterNo != null ? `第 ${item.chapterNo} 话` : ''
  return [no, item.title].filter(Boolean).join(' · ') || item.title || ''
}

const favoriteChapterIds = ref(new Set())

const normalizeFavoriteChapterId = (val) => {
  const normalized = normalizeChapterId(val)
  return normalized ? toIdString(normalized) : null
}

const applyFavoriteChapterIds = (ids = []) => {
  const normalizedIds = Array.isArray(ids)
    ? ids.map(normalizeFavoriteChapterId).filter(Boolean)
    : []
  favoriteChapterIds.value = new Set(normalizedIds)
  chapters.value.forEach((chapter) => {
    const key = normalizeFavoriteChapterId(getChapterKey(chapter))
    chapter.favorited = key ? favoriteChapterIds.value.has(key) : false
  })
}

const loadComicInteraction = async () => {
  if (!comicId.value) return
  try {
    const res = await fetchComicInteraction(toIdString(comicId.value))
    if (res && res.code === 200 && res.data) {
      comicFollowed.value = !!res.data.followed
      applyFavoriteChapterIds(res.data.favoriteChapterIds)
    }
  } catch {
    applyFavoriteChapterIds([])
  }
}

const normalizeChapterId = (val) => {
  if (val === null || val === undefined) return null
  const str = typeof val === 'string' ? val.trim() : String(val)
  return str || null
}

const getChapterKey = (chapter) => normalizeChapterId(chapter?.id ?? chapter?.chapterId)

const currentChapter = computed(() => {
  return chapters.value.find((c) => getChapterKey(c) === currentChapterId.value) || null
})

const currentChapterTitle = computed(() => {
  const chapter = chapters.value.find((c) => getChapterKey(c) === currentChapterId.value)
  return formatChapterName(chapter)
})

const breadcrumbTrail = computed(() => [
  { label: '首页', to: '/' },
  { label: detail.value?.title || '漫画', to: comicId.value ? `/comic/${comicId.value}` : '/comic' },
  { label: currentChapterTitle.value || '章节' }
])

const resolveAvatarUrl = (avatarPath) => {
  if (!avatarPath) return ''
  return /^https?:\/\//i.test(avatarPath) ? avatarPath : `${BASE_URL}${avatarPath}`
}

function mapComment(item = {}) {
  const like = Number(item.likeCount ?? item.like ?? 0)
  const dislike = Number(item.unlikeCount ?? item.dislikeCount ?? 0)
  const replies = Array.isArray(item.replies) ? item.replies.map(mapComment) : []
  return {
    id: toIdString(item.id),
    username: item.username || '匿名用户',
    avatar: item.avatar ? resolveAvatarUrl(item.avatar) : defaultAvatar,
    content: item.content || '',
    timeText: item.timeText || '',
    likeCount: Number.isFinite(like) ? like : 0,
    dislikeCount: Number.isFinite(dislike) ? dislike : 0,
    likedByCurrentUser: !!item.likedByCurrentUser,
    dislikedByCurrentUser: !!item.dislikedByCurrentUser,
    reportedByCurrentUser: !!item.reportedByCurrentUser,
    replyCount: item.replyCount ?? item.replyTotal ?? 0,
    replyTotal: item.replyTotal ?? item.replyCount ?? 0,
    replies,
    pinned: !!item.pinned,
    parentId: item.parentId != null ? toIdString(item.parentId) : null,
    replyToUsername: item.replyToUsername || '',
  }
}

const userAvatar = computed(() => resolveAvatarUrl(userStore.user?.avatar))
const userNickname = computed(() => userStore.user?.nickname || userStore.user?.username || '未登录用户')
const userStatus = computed(() => {
  if (!userStore.user) return '未登录'
  if (userStore.user.status === 0) return '账号已禁用'
  if (userStore.user.vip === 1) return '会员用户'
  return '普通用户'
})

const COMMENT_PAGE_SIZE = 10
const commentList = ref([])
const commentLoading = ref(false)
const commentOrder = ref('hot')
const commentPage = ref(1)
const commentPageSize = ref(COMMENT_PAGE_SIZE)
const commentDisplayTotal = ref(0)
const commentPageTotal = ref(0)
const commentHasMore = computed(() => commentList.value.length < commentPageTotal.value)
const commentUserAvatar = computed(() => userAvatar.value || defaultAvatar)
const showCommentPanel = ref(false)
const replyParentId = ref(null)
const commentPlaceholder = ref('添加评论…')
const commentSectionRef = ref(null)
let commentFetchId = 0
let lastCommentChapterId = null

const applyReadingPreferences = (comic) => {
  if (!comic) return
  if (comic.readingMode === 'VERTICAL_SCROLL') {
    store.readingMode = 'upDown'
    store.pageMode = 'single'
  } else {
    store.readingMode = 'leftRight'
    store.pageMode = 'double'
  }
  const direction = comic.pageTurnDirection || comic.readingDirection
  store.flipMode = ['MANGA', 'RIGHT_TO_LEFT'].includes(direction) ? 'manga' : 'normal'
}

const loadChapterPages = async (chapterId) => {
  const normalizedId = normalizeChapterId(chapterId)
  if (!comicId.value || !normalizedId) return
  store.setLoading(true)
  try {
    const { items } = await getChapterPages(comicId.value, normalizedId)
    const normalized = (items || []).map((item) => ({
      ...item,
      imageUrl: toAbsoluteUrl(item.imageUrl),
      previewUrl: toAbsoluteUrl(item.previewUrl || item.imageUrl)
    }))
    store.setPages(normalized)
    store.currentPage = normalized.length > 0 ? 1 : 0
    currentChapterId.value = normalizedId
  } catch (error) {
    console.error('加载章节失败', error)
    loadError.value = error?.message || '章节加载失败'
    store.setPages([])
    store.currentPage = 0
  } finally {
    store.setLoading(false)
  }
}

const resolveChapterIndex = (chapter) => {
  if (!chapter) return 0
  return chapter.chapterNo ?? chapter.index ?? chapter.chapterIndex ?? 0
}

const reportProgress = async (chapter) => {
  if (!chapter || !comicId.value) return
  const chapterIdentifier = getChapterKey(chapter)
  const idx = resolveChapterIndex(chapter)
  if (!idx || !chapterIdentifier) return
  await saveComicChapterProgress(comicId.value, chapterIdentifier, idx)
}

const recordComicHistory = async (chapter) => {
  if (!chapter || !comicId.value) return
  if (!isTokenValid()) {
    if (!historyLoginPrompted) {
      ElMessage.info('登录后才能记录阅读历史')
      historyLoginPrompted = true
    }
    return
  }
  const chapterIdentifier = getChapterKey(chapter)
  const idx = resolveChapterIndex(chapter)
  if (!chapterIdentifier) return
  try {
    await recordHistory({
      contentId: toIdString(comicId.value),
      contentType: 3,
      progressValue: idx,
      extra: {
        chapterId: toIdString(chapterIdentifier),
        chapterIndex: idx,
        chapterTitle: chapter.title
      }
    })
  } catch {}
}

const loadComments = async (reset = false) => {
  const chapterId = currentChapterId.value
  if (!chapterId) return
  if (commentLoading.value && !reset) return
  if (reset) {
    commentPage.value = 1
    commentList.value = []
  }
  commentLoading.value = true
  const fetchId = ++commentFetchId
  try {
    const res = await fetchCommentTree({
      targetType: CommentTargetType.COMIC_CHAPTER,
      targetId: toIdString(chapterId),
      page: commentPage.value,
      size: commentPageSize.value,
      order: commentOrder.value,
      replySize: 3
    })
    const data = res?.data ?? res
    if (fetchId !== commentFetchId) return
    const list = Array.isArray(data?.list) ? data.list.map(mapComment) : []
    const nextPageTotal = Number(data?.total ?? commentPageTotal.value ?? 0) || 0
    commentPageTotal.value = nextPageTotal
    if (!commentDisplayTotal.value || commentDisplayTotal.value < nextPageTotal) {
      commentDisplayTotal.value = nextPageTotal
    }
    const nextPage = Number(data?.page ?? commentPage.value) || commentPage.value
    const nextSize = Number(data?.size ?? commentPageSize.value) || commentPageSize.value
    commentPageSize.value = nextSize
    commentPage.value = nextPage + 1
    if (reset) {
      commentList.value = list
    } else {
      const merged = [...commentList.value, ...list]
      const seen = new Set()
      commentList.value = merged.filter(item => {
        if (!item?.id) return false
        if (seen.has(item.id)) return false
        seen.add(item.id)
        return true
      })
    }
  } catch (error) {
    console.error('加载评论失败', error)
    ElMessage.error(error?.message || '评论加载失败')
  } finally {
    if (fetchId === commentFetchId) {
      commentLoading.value = false
    }
  }
}

const loadMoreComments = async () => {
  if (!commentHasMore.value || commentLoading.value) return
  await loadComments(false)
}

const toggleCommentPanel = () => {
  showCommentPanel.value = !showCommentPanel.value
  if (showCommentPanel.value) {
    loadComments(true)
  }
}

const closeCommentPanel = () => {
  showCommentPanel.value = false
}

function findRootComment(list, commentId) {
  const id = toIdString(commentId)
  for (const item of list) {
    if (toIdString(item.id) === id) return item
    if (Array.isArray(item.replies) && item.replies.some(r => toIdString(r.id) === id)) return item
  }
  return null
}

function findCommentById(list, id) {
  const n = toIdString(id)
  for (const item of list) {
    if (toIdString(item.id) === n) return item
    if (Array.isArray(item.replies)) {
      const r = item.replies.find(x => toIdString(x.id) === n)
      if (r) return r
    }
  }
  return null
}

const handlePostComment = async (text) => {
  const content = typeof text === 'string' ? text.trim() : ''
  if (!content || !currentChapterId.value) return
  const parentId = replyParentId.value ? toIdString(replyParentId.value) : null
  try {
    const res = await postComment({
      targetType: CommentTargetType.COMIC_CHAPTER,
      targetId: toIdString(currentChapterId.value),
      content,
      parentId: parentId || undefined
    })
    if (res?.code === 200 && res.data) {
      const vo = mapComment(res.data)
      if (parentId) {
        const root = findRootComment(commentList.value, parentId)
        if (root) {
          if (!root.replies) root.replies = []
          root.replies.push(vo)
          root.replyTotal = (root.replyTotal ?? root.replyCount ?? 0) + 1
          root.replyCount = root.replyTotal
        } else {
          commentList.value = [vo, ...commentList.value]
        }
        commentDisplayTotal.value += 1
        commentPageTotal.value += 1
        replyParentId.value = null
        commentPlaceholder.value = '添加评论…'
      } else {
        commentList.value = [vo, ...commentList.value]
        commentDisplayTotal.value += 1
        commentPageTotal.value += 1
      }
      ElMessage.success('评论已发布')
    }
  } catch (error) {
    console.error('发布评论失败', error)
    ElMessage.error(error?.message || '发布失败')
  }
}

const handleCommentLike = async (id) => {
  const normalizedId = toIdString(id)
  const target = findCommentById(commentList.value, normalizedId)
  if (!target) return
  try {
    if (target.likedByCurrentUser) {
      await cancelLikeComment(normalizedId)
      target.likeCount = Math.max(0, target.likeCount - 1)
      target.likedByCurrentUser = false
    } else {
      await likeCommentApi(normalizedId)
      target.likeCount += 1
      if (target.dislikedByCurrentUser) {
        target.dislikedByCurrentUser = false
        target.dislikeCount = Math.max(0, target.dislikeCount - 1)
      }
      target.likedByCurrentUser = true
    }
  } catch (error) {
    console.error('更新评论点赞失败', error)
    ElMessage.error(error?.message || '操作失败')
  }
}

const handleCommentDislike = async (id) => {
  const normalizedId = toIdString(id)
  const target = findCommentById(commentList.value, normalizedId)
  if (!target) return
  try {
    if (target.dislikedByCurrentUser) {
      await cancelDislikeComment(normalizedId)
      target.dislikeCount = Math.max(0, target.dislikeCount - 1)
      target.dislikedByCurrentUser = false
    } else {
      await dislikeCommentApi(normalizedId)
      target.dislikeCount += 1
      if (target.likedByCurrentUser) {
        target.likedByCurrentUser = false
        target.likeCount = Math.max(0, target.likeCount - 1)
      }
      target.dislikedByCurrentUser = true
    }
  } catch (error) {
    console.error('更新评论点踩失败', error)
    ElMessage.error(error?.message || '操作失败')
  }
}

const handleCommentReport = async (payload) => {
  const normalizedId = toIdString(payload?.commentId ?? payload)
  const target = findCommentById(commentList.value, normalizedId)
  if (!target) return
  try {
    await reportCommentApi(normalizedId, { reason: payload?.reason || '' })
    target.reportedByCurrentUser = true
    ElMessage.success('举报已提交')
  } catch (error) {
    console.error('举报评论失败', error)
    ElMessage.error(error?.message || '举报失败')
  }
}

const handleCommentReply = (payload) => {
  const id = payload?.commentId ?? payload
  const name = typeof payload === 'object' ? payload?.replyToUsername : ''
  replyParentId.value = id != null ? toIdString(id) : null
  commentPlaceholder.value = name ? `回复 @${name}` : '添加评论…'
  nextTick(() => commentSectionRef.value?.focusInput?.())
}

const handleLoadReplies = async ({ parentCommentId }) => {
  if (!parentCommentId || !currentChapterId.value) return
  const pid = toIdString(parentCommentId)
  const root = commentList.value.find(item => toIdString(item.id) === pid)
  if (!root) return
  const loaded = (root.replies || []).length
  const page = Math.floor(loaded / 20) + 1
  try {
    const res = await fetchReplies(pid, { page, size: 20, order: commentOrder.value })
    const data = res?.data ?? res
    const list = Array.isArray(data?.list) ? data.list.map(mapComment) : []
    if (!root.replies) root.replies = []
    const existingIds = new Set(root.replies.map(r => toIdString(r.id)))
    for (const r of list) {
      if (!existingIds.has(toIdString(r.id))) {
        root.replies.push(r)
        existingIds.add(toIdString(r.id))
      }
    }
  } catch (e) {
    console.error('加载回复失败', e)
    ElMessage.error(e?.message || '加载失败')
  }
}

const onToggleChapterFavorite = async () => {
  const chapter = currentChapter.value
  if (!chapter || !comicId.value || chapterFavoriteLoading.value) return
  const chapterIdentifier = getChapterKey(chapter)
  if (!chapterIdentifier) return
  chapterFavoriteLoading.value = true
  try {
    const res = await toggleComicChapterFavorite(
        comicId.value,
        chapterIdentifier,
        resolveChapterIndex(chapter)
    )
    if (res.code === 200) {
      chapter.favorited = res.data
      const favoriteKey = normalizeFavoriteChapterId(chapterIdentifier)
      if (favoriteKey) {
        const nextSet = new Set(favoriteChapterIds.value)
        if (res.data) {
          nextSet.add(favoriteKey)
        } else {
          nextSet.delete(favoriteKey)
        }
        favoriteChapterIds.value = nextSet
      }
    }
  } finally {
    chapterFavoriteLoading.value = false
  }
}

const loadComicData = async () => {
  if (!comicId.value) return
  isLoading.value = true
  loadError.value = null
  store.setLoading(true)
  try {
    const [detailRes, chaptersRes] = await Promise.all([
      getComicDetail(comicId.value),
      getComicChapters(comicId.value, { pageSize: 200 })
    ])
    detail.value = detailRes
    applyReadingPreferences(detailRes)

    const fromDetail = Array.isArray(detailRes?.chapters) ? detailRes.chapters : []
    const fetchedChapters = fromDetail.length ? fromDetail : (chaptersRes?.items || [])
    const normalizedChapters = fetchedChapters.map((item) => {
      const identifier = getChapterKey(item)
      return {
        ...item,
        id: identifier ?? item?.id ?? item?.chapterId,
        chapterId: identifier ?? item?.chapterId ?? item?.id
      }
    })
    chapters.value = normalizedChapters.sort((a, b) => (a.chapterNo ?? 0) - (b.chapterNo ?? 0))
    applyFavoriteChapterIds([])
    await loadComicInteraction()

    const targetChapterId = normalizeChapterId(route.query.chapterId)
        ?? normalizeChapterId(chapters.value[0]?.id)
        ?? normalizeChapterId(chapters.value[0]?.chapterId)
    if (targetChapterId) {
      await loadChapterPages(targetChapterId)
    } else {
      store.setPages([])
      store.currentPage = 0
    }
  } catch (error) {
    console.error('加载漫画数据失败', error)
    loadError.value = error?.message || '加载失败，请稍后重试'
    detail.value = null
    chapters.value = []
    store.setPages([])
  } finally {
    isLoading.value = false
    store.setLoading(false)
  }
}

const retryLoadComic = async () => {
  comicId.value = route.params.id ? String(route.params.id) : (route.query.comicId ? String(route.query.comicId) : '')
  await loadComicData()
}

const handleSelectChapter = async (chapterId) => {
  const normalizedId = normalizeChapterId(chapterId)
  if (!normalizedId || !comicId.value) return
  await reportProgress(currentChapter.value)
  await router.replace({ name: 'ReaderModule', params: { id: comicId.value }, query: { chapterId: normalizedId } })
  await loadChapterPages(normalizedId)
  showChapters.value = false
}

const nextChapterTitle = computed(() => {
  const idx = chapters.value.findIndex((c) => getChapterKey(c) === currentChapterId.value)
  if (idx >= 0 && idx < chapters.value.length - 1) {
    return formatChapterName(chapters.value[idx + 1])
  }
  return ''
})

const handleRequestNextChapter = () => {
  const idx = chapters.value.findIndex((c) => getChapterKey(c) === currentChapterId.value)
  if (idx >= 0 && idx < chapters.value.length - 1) {
    const nextId = getChapterKey(chapters.value[idx + 1]) ?? chapters.value[idx + 1].id ?? chapters.value[idx + 1].chapterId
    handleSelectChapter(nextId)
  }
}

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

watch(() => route.params.id, (next) => {
  if (next != null) {
    comicId.value = String(next)
    loadComicData()
  }
})

watch(() => route.query.comicId, (next) => {
  if (next != null) {
    comicId.value = String(next)
    loadComicData()
  }
})

watch(() => route.query.chapterId, (next) => {
  const normalized = normalizeChapterId(next)
  if (normalized && normalized !== currentChapterId.value) {
    loadChapterPages(normalized)
  }
})

watch(commentOrder, () => {
  loadComments(true)
})

watch(
  () => [route.hash, commentLoading.value],
  ([hash, loading]) => {
    if (loading) return
    const h = hash && String(hash)
    if (h && h.startsWith('#comment-')) {
      nextTick(() => document.getElementById(h.slice(1))?.scrollIntoView({ behavior: 'smooth', block: 'center' }))
    }
  },
  { immediate: true }
)

watch(currentChapter, (next) => {
  if (next) {
    recordComicHistory(next)
    const chapterKey = getChapterKey(next)
    if (chapterKey && chapterKey !== lastCommentChapterId) {
      lastCommentChapterId = chapterKey
      commentDisplayTotal.value = 0
      commentPageTotal.value = 0
      loadComments(true)
    }
  }
})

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
  loadComicData()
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
</script>

<style scoped>
/* 原有样式保持不变 ... */

/* 评论面板容器 - 深色背景 */
.fixed.inset-0.z-50 :deep(.bg-white) {
  background: linear-gradient(180deg, #1a1a1a 0%, #0f0f0f 100%) !important;
  color: #e5e7eb !important;
}

/* 评论面板顶部标题区 */
.fixed.inset-0.z-50 :deep(.border-b) {
  border-color: rgba(255, 255, 255, 0.08) !important;
}

.fixed.inset-0.z-50 :deep(.text-slate-800) {
  color: #f3f4f6 !important;
}

.fixed.inset-0.z-50 :deep(.text-slate-500) {
  color: #9ca3af !important;
}

.fixed.inset-0.z-50 :deep(.text-slate-400) {
  color: #6b7280 !important;
}

/* 评论输入框样式 */
.fixed.inset-0.z-50 :deep(textarea),
.fixed.inset-0.z-50 :deep(input[type="text"]) {
  background: rgba(255, 255, 255, 0.05) !important;
  border: 1px solid rgba(255, 255, 255, 0.1) !important;
  color: #e5e7eb !important;
  transition: all 0.2s ease;
}

.fixed.inset-0.z-50 :deep(textarea:focus),
.fixed.inset-0.z-50 :deep(input[type="text"]:focus) {
  background: rgba(255, 255, 255, 0.08) !important;
  border-color: rgba(59, 130, 246, 0.5) !important;
  outline: none !important;
}

.fixed.inset-0.z-50 :deep(textarea::placeholder),
.fixed.inset-0.z-50 :deep(input::placeholder) {
  color: #6b7280 !important;
}

/* 发送按钮 */
.fixed.inset-0.z-50 :deep(button[type="submit"]),
.fixed.inset-0.z-50 :deep(.bg-blue-500) {
  background: linear-gradient(135deg, #3b82f6 0%, #2563eb 100%) !important;
  color: #ffffff !important;
  border: none !important;
  box-shadow: 0 2px 8px rgba(59, 130, 246, 0.3) !important;
}

.fixed.inset-0.z-50 :deep(button[type="submit"]:hover),
.fixed.inset-0.z-50 :deep(.bg-blue-500:hover) {
  background: linear-gradient(135deg, #2563eb 0%, #1d4ed8 100%) !important;
  box-shadow: 0 4px 12px rgba(59, 130, 246, 0.4) !important;
  transform: translateY(-1px);
}

/* 评论项背景 */
.fixed.inset-0.z-50 :deep(.comment-item),
.fixed.inset-0.z-50 :deep([class*="bg-gray"]) {
  background: rgba(255, 255, 255, 0.03) !important;
  border-radius: 8px;
  border: 1px solid rgba(255, 255, 255, 0.06);
}

.fixed.inset-0.z-50 :deep(.comment-item:hover),
.fixed.inset-0.z-50 :deep([class*="bg-gray"]:hover) {
  background: rgba(255, 255, 255, 0.05) !important;
  border-color: rgba(255, 255, 255, 0.1);
}

/* 用户名和内容文字 */
.fixed.inset-0.z-50 :deep(.font-semibold),
.fixed.inset-0.z-50 :deep(.font-medium) {
  color: #f9fafb !important;
}

.fixed.inset-0.z-50 :deep(.text-gray-700),
.fixed.inset-0.z-50 :deep(.text-gray-600),
.fixed.inset-0.z-50 :deep(.text-gray-800) {
  color: #d1d5db !important;
}

/* 时间戳 */
.fixed.inset-0.z-50 :deep(.text-xs) {
  color: #9ca3af !important;
}

/* 点赞/踩/回复按钮 */
.fixed.inset-0.z-50 :deep(button[class*="text-gray"]) {
  color: #9ca3af !important;
  transition: all 0.2s ease;
}

.fixed.inset-0.z-50 :deep(button[class*="text-gray"]:hover) {
  color: #3b82f6 !important;
  background: rgba(59, 130, 246, 0.1) !important;
}

/* 激活状态（已点赞/踩） */
.fixed.inset-0.z-50 :deep(button[class*="text-blue"]) {
  color: #60a5fa !important;
  background: rgba(59, 130, 246, 0.15) !important;
}

.fixed.inset-0.z-50 :deep(button[class*="text-red"]) {
  color: #f87171 !important;
  background: rgba(239, 68, 68, 0.15) !important;
}

/* 头像边框 */
.fixed.inset-0.z-50 :deep(img[alt*="avatar"]),
.fixed.inset-0.z-50 :deep(.rounded-full) {
  border: 2px solid rgba(255, 255, 255, 0.1) !important;
}

/* 排序选择器 */
.fixed.inset-0.z-50 :deep(select),
.fixed.inset-0.z-50 :deep(.select) {
  background: rgba(255, 255, 255, 0.05) !important;
  border: 1px solid rgba(255, 255, 255, 0.1) !important;
  color: #e5e7eb !important;
}

.fixed.inset-0.z-50 :deep(select:hover),
.fixed.inset-0.z-50 :deep(.select:hover) {
  background: rgba(255, 255, 255, 0.08) !important;
  border-color: rgba(255, 255, 255, 0.15) !important;
}

/* 加载更多按钮 */
.fixed.inset-0.z-50 :deep(.load-more-btn) {
  background: rgba(255, 255, 255, 0.05) !important;
  border: 1px solid rgba(255, 255, 255, 0.1) !important;
  color: #9ca3af !important;
}

.fixed.inset-0.z-50 :deep(.load-more-btn:hover) {
  background: rgba(255, 255, 255, 0.08) !important;
  color: #e5e7eb !important;
  border-color: rgba(255, 255, 255, 0.15) !important;
}

/* 分隔线 */
.fixed.inset-0.z-50 :deep(hr),
.fixed.inset-0.z-50 :deep(.border-t),
.fixed.inset-0.z-50 :deep(.divide-y > *) {
  border-color: rgba(255, 255, 255, 0.08) !important;
}

/* 空状态提示 */
.fixed.inset-0.z-50 :deep(.empty-state),
.fixed.inset-0.z-50 :deep([class*="text-center"]) {
  color: #6b7280 !important;
}

/* 滚动条样式（适配深色主题） */
.fixed.inset-0.z-50 :deep(*::-webkit-scrollbar) {
  width: 6px;
}

.fixed.inset-0.z-50 :deep(*::-webkit-scrollbar-track) {
  background: rgba(255, 255, 255, 0.03);
}

.fixed.inset-0.z-50 :deep(*::-webkit-scrollbar-thumb) {
  background: rgba(255, 255, 255, 0.15);
  border-radius: 3px;
}

.fixed.inset-0.z-50 :deep(*::-webkit-scrollbar-thumb:hover) {
  background: rgba(255, 255, 255, 0.25);
}

/* 过渡动画优化 */
.fixed.inset-0.z-50 :deep(*) {
  transition-property: background-color, border-color, color, transform, box-shadow;
  transition-duration: 200ms;
  transition-timing-function: cubic-bezier(0.4, 0, 0.2, 1);
}
</style>
