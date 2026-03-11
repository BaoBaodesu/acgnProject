<template>
  <div class="page-wrap">
    <ContentState
        :loading="isLoading"
        :error="loadError"
        :empty="!ep"
        empty-description="未找到对应剧集"
        @retry="reloadPage"
    >
      <div class="grid" v-if="ep">
        <div class="left">
          <div class="module-box">
            <ArtNicoPlayer
                :src="currentPlayUrl || testVideo"
                :poster="animeDetail?.cover || '/cover/demo.jpg'"
                :autoPlay="false"
                :muted="false"
                :initialTime="0"
                :sourceScopeKey="currentEpisodeScopeKey"
                :resumePositionSeconds="resumeStartTime"
                :qualities="qualityOptions"
                :quality="quality"
                :subtitles="subtitleOptions"
                :subtitle="subtitle"
                @quality-change="onQualitySelect"
                @subtitle-change="onSubtitleSelect"
                @timeupdate="onTime"
                @ended="onEnded"
                @pause="onPause"
            />
          </div>

          <div class="module-box">
            <InteractionBar
                :like="stats.like"
                :dislike="stats.dislike"
                :liked="state.liked"
                :disliked="state.disliked"
                :collected="state.collected"
                :subscribed="state.subscribed"
                @update:collected="state.collected = $event"
                @update:subscribed="state.subscribed = $event"
                @like="onToggleLikeAction"
                @dislike="onToggleDislikeAction"
                @collect="toggleCollect"
                @subscribe="toggleSubscribe"
                @share="share"
                @download="openDownloadDialog"
            />
          </div>

          <div class="module-box">
            <VideoMetaCard
                :title="ep.title"
                :epNo="ep.epNo"
                :duration="ep.duration"
                :publishTime="ep.publishTime"
                :cover="animeDetail?.cover"
                :seriesTitle="animeTitle"
                :tags="displayTags"
                :region="animeDetail?.region"
                :statusText="animeDetail?.status"
                :summary="animeDetail?.summary"
            />
          </div>

          <div class="module-box">
            <CommentSection
                ref="commentSectionRef"
                :total="commentDisplayTotal"
                :comments="commentList"
                v-model:order="commentOrder"
                :loading="commentLoading"
                :showLoadMore="commentHasMore"
                :userAvatar="userAvatar"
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

        <div class="right">
          <div class="module-box">
            <div class="aside-title">瑙嗛鍚堥泦</div>
            <PlaylistSection
                :episodes="episodeList"
                :activeId="ep.id"
                @select="goEpisode"
            />
          </div>

          <div class="module-box" v-if="recommends.length">
            <div class="aside-title">鐩稿叧鎺ㄨ崘</div>
            <RecommendList :list="recommends" @open="openRecommend"/>
          </div>
        </div>
      </div>
    </ContentState>

    <el-dialog v-model="downloadDialogVisible" width="420px" :close-on-click-modal="false">
      <template #header>
        <div class="text-base font-semibold text-slate-800">下载确认</div>
      </template>
      <div class="space-y-4 text-sm text-slate-600">
        <p class="text-slate-700">是否下载 {{ downloadTitle }}</p>
        <div>
          <div class="mb-2 text-sm font-medium text-slate-700">选择清晰度</div>
          <el-radio-group v-model="downloadQuality" class="flex flex-wrap gap-2">
            <el-radio v-for="opt in downloadQualityOptions" :key="opt" :label="opt" class="!mr-0">
              {{ opt }}
            </el-radio>
          </el-radio-group>
        </div>
      </div>
      <template #footer>
        <div class="flex justify-end gap-2">
          <button
            class="rounded-md border border-slate-300 px-4 py-1.5 text-sm text-slate-600 transition hover:bg-slate-50"
            @click="downloadDialogVisible = false"
          >
            取消
          </button>
          <button
            class="rounded-md bg-blue-600 px-4 py-1.5 text-sm text-white transition hover:bg-blue-700"
            @click="confirmDownload"
          >
            确认下载
          </button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, nextTick, onMounted, onBeforeUnmount, watch } from 'vue'
import { useRoute, useRouter, onBeforeRouteLeave } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/js/user.js'
import { useMusicPlayerStore } from '@/stores/useMusicPlayerStore'
import { getToken, isTokenValid } from '@/js/auth'
import ContentState from '@/components/ContentState.vue'
import ArtNicoPlayer from '@/components/ArtNicoPlayer.vue'

import InteractionBar from '@/components/anime/InteractionBar.vue'
import VideoMetaCard from '@/components/anime/VideoMetaCard.vue'
import CommentSection from '@/components/CommentSection.vue'
import PlaylistSection from '@/components/anime/Playlist.vue'
import RecommendList from '@/components/anime/RecommendList.vue'

import { getAnimeEpisodes, getAnimeDetail, getRelatedAnimes } from '@/api/animeApi.js'
import {
  fetchAnimeInteraction,
  saveEpisodeProgress,
  toggleAnimeDislike,
  toggleEpisodeFavorite,
  toggleAnimeFollow,
  toggleAnimeLike
} from '@/api/animeInteraction'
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
import { recordHistory } from '@/api/historyApi'
import request, { BASE_URL } from '@/api/request'
import defaultAvatar from '@/assets/avatar.png'
import { toIdString } from '@/js/id'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const contentId = ref(toIdString(route.params.id))
const pendingEpisodeId = ref(route.query.episodeId != null ? toIdString(route.query.episodeId) : null)

const isLoading = ref(true)
const loadError = ref(null)
const ep = ref(null)
const episodeList = ref([])
const animeDetail = ref(null)

const quality = ref('1080P')
const subtitle = ref('')
const qualityOptions = ref(['480P','720P','1080P'])
const subtitleOptions = ref([])
const downloadDialogVisible = ref(false)
const downloadQuality = ref('')

const testVideo = ref('')
const COMMENT_PAGE_SIZE = 10
const commentList = ref([])
const commentLoading = ref(false)
const commentOrder = ref('hot')
const commentPage = ref(1)
const commentPageSize = ref(COMMENT_PAGE_SIZE)
let commentFetchId = 0
let lastHistoryEpisodeId = null
let lastCommentEpisodeId = null
let historyLoginPrompted = false
let lastHistoryProgressValue = 0
let lastHistoryReportAt = 0

const resumeStartTime = ref(0)
const watchedEpisodeId = ref(null)
const watchedProgressSeconds = ref(0)
const currentEpisodeScopeKey = computed(() => toIdString(ep.value?.id) || '')

const PROGRESS_SAVE_INTERVAL_MS = 15000
const PROGRESS_SAVE_MIN_DELTA_SECONDS = 5
const PROGRESS_END_RESET_THRESHOLD_SECONDS = 5
const RESUME_AUTO_SECONDS = 30
const PROGRESS_CACHE_STORAGE_KEY = 'acgn:video-progress:v1'

let lastReportedProgress = 0
let lastProgressSavedAt = 0
let progressSaveInFlight = false
let queuedProgress = null

function getProgressCacheMap() {
  if (typeof window === 'undefined') return {}
  try {
    const raw = localStorage.getItem(PROGRESS_CACHE_STORAGE_KEY)
    if (!raw) return {}
    const parsed = JSON.parse(raw)
    return parsed && typeof parsed === 'object' ? parsed : {}
  } catch (error) {
    return {}
  }
}

function getProgressCacheId(content, episodeId) {
  const normalizedContent = toIdString(content)
  const normalizedEpisode = toIdString(episodeId)
  if (!normalizedContent || !normalizedEpisode) return ''
  return `${normalizedContent}:${normalizedEpisode}`
}

function writeLocalEpisodeProgress(episodeId, progressSeconds) {
  const key = getProgressCacheId(contentId.value, episodeId)
  if (!key || typeof window === 'undefined') return
  const nextValue = Math.max(0, Math.floor(Number(progressSeconds || 0)))
  const map = getProgressCacheMap()
  if (nextValue <= 0) {
    delete map[key]
  } else {
    map[key] = nextValue
  }
  localStorage.setItem(PROGRESS_CACHE_STORAGE_KEY, JSON.stringify(map))
}

function readLocalEpisodeProgress(episodeId) {
  const key = getProgressCacheId(contentId.value, episodeId)
  if (!key) return 0
  const map = getProgressCacheMap()
  const seconds = Number(map[key] || 0)
  if (!Number.isFinite(seconds) || seconds <= 0) return 0
  return Math.floor(seconds)
}

function getCurrentVideoSnapshot() {
  const video = document.querySelector('.art-video-player video')
  const currentTime = Number(video?.currentTime || 0)
  const duration = Number(video?.duration || 0)
  return {
    currentTime: Number.isFinite(currentTime) ? currentTime : 0,
    duration: Number.isFinite(duration) ? duration : 0,
  }
}

function buildProgressSaveUrl(content, episodeId, epNo, position) {
  const baseURL = String(request?.defaults?.baseURL || '')
  let normalizedBase = ''
  if (baseURL && baseURL !== '/') {
    normalizedBase = baseURL.endsWith('/') ? baseURL.slice(0, -1) : baseURL
    if (!/^https?:\/\//i.test(normalizedBase) && !normalizedBase.startsWith('/')) {
      normalizedBase = `/${normalizedBase}`
    }
  }
  const params = new URLSearchParams({
    epNo: String(epNo),
    position: String(Math.max(0, Math.floor(Number(position || 0))))
  })
  return `${normalizedBase}/anime/${toIdString(content)}/episodes/${toIdString(episodeId)}/progress?${params.toString()}`
}

function flushCurrentProgressWithKeepalive() {
  const targetEpisode = ep.value
  if (!targetEpisode || !contentId.value) return
  const { currentTime, duration } = getCurrentVideoSnapshot()
  const finalProgress = resolveProgressValue(currentTime, duration)
  writeLocalEpisodeProgress(targetEpisode.id, finalProgress)
  watchedEpisodeId.value = toIdString(targetEpisode.id)
  watchedProgressSeconds.value = finalProgress
  lastReportedProgress = finalProgress

  const token = getToken()
  if (!token) return

  const url = buildProgressSaveUrl(contentId.value, targetEpisode.id, targetEpisode.epNo, finalProgress)
  fetch(url, {
    method: 'POST',
    keepalive: true,
    credentials: 'include',
    headers: {
      Authorization: `Bearer ${token}`
    }
  }).catch(() => {})
}

function formatQuality(value) {
  const raw = (value ?? '默认').toString().trim()
  return raw ? raw.toUpperCase() : '默认'
}

function normQ(q) {
  return formatQuality(q).toLowerCase() // '1080p' == '1080P'
}

function sortSourcesLatestFirst(list = []) {
  // 鐢?URL 閲岀殑鏃堕棿鎴?鏂囦欢鍚嶅仛涓€涓€滃€掑簭鈥濓紝鏂版枃浠跺湪鍓?
  const arr = [...list];
  arr.sort((a, b) => {
    const sa = a?.url || '', sb = b?.url || '';
    return sb.localeCompare(sa); // 瀛楃涓插€掑簭锛?..230530_... 浼氭帓鍦?...225233_... 鍓?
  });
  return arr;
}

function resolveSourceByQuality(sources, targetQuality) {
  const targetKey = normQ(targetQuality)
  if (!targetKey) return sources[0]
  const exact = sources.find(s => normQ(s?.quality) === targetKey)
  if (exact?.url) return exact
  const fuzzy = sources.find(s => {
    const sourceKey = normQ(s?.quality)
    return sourceKey && (sourceKey.includes(targetKey) || targetKey.includes(sourceKey))
  })
  return fuzzy?.url ? fuzzy : sources[0]
}

const currentPlayUrl = computed(() => {
  const raw = Array.isArray(ep.value?.sources) ? ep.value.sources : []
  const sources = sortSourcesLatestFirst(raw)
  const match = resolveSourceByQuality(sources, quality.value)
  return match?.url || ''
})

const animeTitle = computed(() => animeDetail.value?.title || '')
const downloadTitle = computed(() => {
  const base = animeTitle.value || '番剧'
  const episodeNo = ep.value?.epNo
  return episodeNo ? `${base} 第${episodeNo}集` : base
})
const downloadQualityOptions = computed(() => {
  const opts = Array.isArray(qualityOptions.value) ? qualityOptions.value : []
  return opts.length ? opts : ['默认']
})
const toAbsoluteUrl = (url) => {
  if (!url) return ''
  if (/^https?:/i.test(url)) return url
  return url.startsWith('/') ? `${BASE_URL}${url}` : `${BASE_URL}/${url}`
}
function mapComment(item = {}) {
  const like = Number(item.likeCount ?? item.like ?? 0)
  const dislike = Number(item.unlikeCount ?? item.dislikeCount ?? 0)
  const replies = Array.isArray(item.replies) ? item.replies.map(mapComment) : []
  return {
    id: toIdString(item.id),
    username: item.username || '鍖垮悕鐢ㄦ埛',
    avatar: item.avatar ? toAbsoluteUrl(item.avatar) : defaultAvatar,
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

const state = ref({ liked:false, disliked:false, collected:false, subscribed:false })
const stats = ref({ like: 0, dislike: 0 })
const interactionLoading = ref(false)
const favoriteEpisodeIds = ref([])
const userAvatar = computed(() => toAbsoluteUrl(userStore.avatarUrl) || defaultAvatar)
const commentDisplayTotal = ref(0)
const commentPageTotal = ref(0)
const commentHasMore = computed(() => commentList.value.length < commentPageTotal.value)
const replyParentId = ref(null)
const commentPlaceholder = ref('添加评论...')
const commentSectionRef = ref(null)
const displayTags = computed(() => {
  const rawTags = animeDetail.value?.tags ?? animeDetail.value?.tagList ?? animeDetail.value?.tagNames ?? []
  const list = Array.isArray(rawTags) ? rawTags : rawTags ? [rawTags] : []
  const objectTags = Array.isArray(animeDetail.value?.tagObjects)
    ? animeDetail.value.tagObjects.map(item => item?.name).filter(Boolean)
    : []
  const combined = [...list, ...objectTags]
  const seen = new Set()
  return combined.filter(tag => {
    const key = String(tag || '').trim().toLowerCase()
    if (!key || seen.has(key)) return false
    seen.add(key)
    return true
  })
})

const recommends = ref([])
const resolveTitleQuery = () => {
  const title = animeDetail.value?.title
    || (typeof route.query?.title === 'string' ? route.query.title : '')
  return title ? { title } : {}
}
const syncTitleQuery = () => {
  const currentTitle = typeof route.query?.title === 'string' ? route.query.title : ''
  const nextTitle = animeDetail.value?.title ? String(animeDetail.value.title) : ''
  if (nextTitle && nextTitle !== currentTitle) {
    router.replace({ name: 'Player', params: { id: contentId.value }, query: { ...route.query, title: nextTitle } })
  } else if (!nextTitle && currentTitle) {
    const nextQuery = { ...route.query }
    delete nextQuery.title
    router.replace({ name: 'Player', params: { id: contentId.value }, query: nextQuery })
  }
}

async function loadInteraction() {
  if (!contentId.value) return
  try {
    const res = await fetchAnimeInteraction(toIdString(contentId.value))
    if (res?.code === 200 && res.data) {
      const data = res.data
      state.value.liked = !!data.liked
      state.value.disliked = !!data.disliked
      state.value.subscribed = !!data.followed
      watchedEpisodeId.value = data.watchedEpisodeId != null ? toIdString(data.watchedEpisodeId) : null
      watchedProgressSeconds.value = Math.max(0, Math.floor(Number(data.progressSeconds ?? 0) || 0))
      stats.value.like = Number(data.likeCount ?? 0) || 0
      stats.value.dislike = Number(data.dislikeCount ?? 0) || 0
      commentDisplayTotal.value = Number(data.commentCount ?? commentDisplayTotal.value ?? 0) || 0
      favoriteEpisodeIds.value = Array.isArray(data.favoriteEpisodeIds)
        ? data.favoriteEpisodeIds.map(item => toIdString(item)).filter(Boolean)
        : []
      syncEpisodeFavoriteState()
      const currentEpisodeId = toIdString(ep.value?.id)
      if (!route.query.episodeId && watchedEpisodeId.value) {
        if (!currentEpisodeId || currentEpisodeId !== watchedEpisodeId.value) {
          updateCurrentEpisode(null)
        }
      } else if (currentEpisodeId && currentEpisodeId === watchedEpisodeId.value) {
        const startSeconds = resolveEpisodeStartTime(currentEpisodeId)
        resumeStartTime.value = startSeconds > 0 ? startSeconds : 0
        if (resumeStartTime.value > 0) {
          lastReportedProgress = resumeStartTime.value
          lastHistoryProgressValue = resumeStartTime.value
        } else {
          lastHistoryProgressValue = 0
        }
      }
    }
  } catch (error) {
    console.error('加载互动状态失败', error)
  }
}

function syncEpisodeFavoriteState() {
  const episodeId = ep.value?.id
  if (!episodeId) {
    state.value.collected = false
    return
  }
  const normalizedId = toIdString(episodeId)
  state.value.collected = favoriteEpisodeIds.value.includes(normalizedId)
}

async function loadComments(reset = false) {
  if (!contentId.value || !ep.value?.id) return
  if (commentLoading.value && !reset) return
  if (reset) {
    commentPage.value = 1
    commentList.value = []
  }
  commentLoading.value = true
  const fetchId = ++commentFetchId
  try {
    const res = await fetchCommentTree({
      targetType: CommentTargetType.EPISODE,
      targetId: toIdString(ep.value.id),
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
    console.error('鍔犺浇璇勮澶辫触', error)
    ElMessage.error(error?.message || '璇勮鍔犺浇澶辫触')
  } finally {
    if (fetchId === commentFetchId) {
      commentLoading.value = false
    }
  }
}

async function loadMoreComments() {
  if (!commentHasMore.value || commentLoading.value) return
  await loadComments(false)
}

async function loadEpisode() {
  if (!contentId.value) {
    loadError.value = '鏃犳晥鐨勮棰慖D'
    ep.value = null
    return
  }
  isLoading.value = true
  loadError.value = null
  ep.value = null
  try {
    const [detailData, episodesData, relatedData] = await Promise.all([
      getAnimeDetail(contentId.value),
      getAnimeEpisodes(contentId.value),
      getRelatedAnimes(contentId.value, 6)
    ])
    animeDetail.value = detailData || null
    syncTitleQuery()
    episodeList.value = Array.isArray(episodesData)
        ? episodesData.map(item => ({
          ...item,
          id: String(item.id),
          cover: item.cover || detailData?.cover || '/cover/demo.jpg'
        }))
        : []

    recommends.value = Array.isArray(relatedData)
        ? relatedData.map(item => ({
          id: item.id,
          title: item.title,
          duration: item.totalEpisodes ? `${item.totalEpisodes} 集` : '',
          author: item.region || '',
          cover: item.cover,
        }))
        : []
    updateCurrentEpisode(pendingEpisodeId.value)
  } catch (error) {
    console.error('鍔犺浇鍓ч泦淇℃伅澶辫触', error)
    loadError.value = error?.message || '鍔犺浇澶辫触锛岃绋嶅悗閲嶈瘯'
    ep.value = null
    episodeList.value = []
    animeDetail.value = null
    recommends.value = []
  } finally {
    isLoading.value = false
  }
}

function resetProgressSaveState() {
  lastReportedProgress = 0
  lastProgressSavedAt = 0
  progressSaveInFlight = false
  queuedProgress = null
}

function getEpisodeResumeSeconds(episodeId) {
  const normalizedEpisodeId = toIdString(episodeId)
  if (!normalizedEpisodeId || watchedEpisodeId.value !== normalizedEpisodeId) return 0
  return Math.max(0, Math.floor(Number(watchedProgressSeconds.value || 0)))
}

function resolveEpisodeStartTime(episodeId) {
  const serverSeconds = getEpisodeResumeSeconds(episodeId)
  if (serverSeconds > 0) return serverSeconds
  const localSeconds = readLocalEpisodeProgress(episodeId)
  if (localSeconds > 0) return localSeconds
  return 0
}

function resolveProgressValue(position, duration = 0) {
  const safePosition = Math.max(0, Math.floor(Number(position || 0)))
  const safeDuration = Math.max(0, Number(duration || 0))
  if (safeDuration > 0 && safeDuration - safePosition <= PROGRESS_END_RESET_THRESHOLD_SECONDS) {
    return 0
  }
  return safePosition
}

async function persistEpisodeProgress(position, duration = 0, { force = false, syncHistory = true } = {}) {
  const targetEpisode = ep.value
  if (!targetEpisode || !contentId.value) return

  const finalProgress = resolveProgressValue(position, duration)
  writeLocalEpisodeProgress(targetEpisode.id, finalProgress)
  watchedEpisodeId.value = toIdString(targetEpisode.id)
  watchedProgressSeconds.value = finalProgress

  const now = Date.now()
  const changedEnough = Math.abs(finalProgress - lastReportedProgress) >= PROGRESS_SAVE_MIN_DELTA_SECONDS
  const timedOut = now - lastProgressSavedAt >= PROGRESS_SAVE_INTERVAL_MS

  if (!force && !(changedEnough && timedOut)) {
    return
  }
  if (progressSaveInFlight) {
    queuedProgress = { value: finalProgress, duration, syncHistory: syncHistory || force }
    return
  }

  progressSaveInFlight = true
  try {
    await saveEpisodeProgress(
      toIdString(contentId.value),
      toIdString(targetEpisode.id),
      targetEpisode.epNo,
      finalProgress
    )
    lastReportedProgress = finalProgress
    lastProgressSavedAt = Date.now()
    if (syncHistory) {
      void recordHistoryView(targetEpisode, finalProgress, force)
    }
  } catch (err) {
    console.error(err?.response?.status, err?.response?.data || err)
  } finally {
    progressSaveInFlight = false
    if (queuedProgress) {
      const next = queuedProgress
      queuedProgress = null
      await persistEpisodeProgress(next.value, next.duration, { force: true, syncHistory: next.syncHistory })
    }
  }
}

function updateCurrentEpisode(rawId) {
  let targetId = rawId != null ? toIdString(rawId) : null
  let target = targetId ? episodeList.value.find(item => toIdString(item.id) === targetId) : null

  if (!target && watchedEpisodeId.value) {
    target = episodeList.value.find(item => toIdString(item.id) === watchedEpisodeId.value) || null
    targetId = target?.id ?? null
  }
  if (!target) {
    target = episodeList.value[0] || null
    targetId = target?.id ?? null
  }
  if (targetId) {
    pendingEpisodeId.value = targetId
    const current = route.query.episodeId != null ? toIdString(route.query.episodeId) : null
    if (current !== targetId) {
      router.replace({
        name: 'Player',
        params: { id: contentId.value },
        query: { episodeId: targetId, ...resolveTitleQuery() },
      })
    }
  } else {
    pendingEpisodeId.value = null
    if (route.query.episodeId) {
      router.replace({
        name: 'Player',
        params: { id: contentId.value },
        query: { ...resolveTitleQuery() },
      })
    }
  }
  ep.value = target
  resetProgressSaveState()
  resumeStartTime.value = resolveEpisodeStartTime(target?.id)
  if (resumeStartTime.value > 0) {
    lastReportedProgress = resumeStartTime.value
    lastHistoryProgressValue = resumeStartTime.value
  } else {
    lastHistoryProgressValue = 0
  }
  if (target) {
    recordHistoryView(target, resumeStartTime.value, true)
    const currentEpisodeId = toIdString(target.id)
    if (currentEpisodeId && currentEpisodeId !== lastCommentEpisodeId) {
      lastCommentEpisodeId = currentEpisodeId
      loadComments(true)
    }
  }
  if (target) {
    const sources = Array.isArray(target.sources) ? target.sources : []
    const qualityMap = new Map()
    const opts = []
    sources.forEach(source => {
      const label = formatQuality(source?.quality)
      const key = normQ(label)
      if (qualityMap.has(key)) return
      qualityMap.set(key, label)
      opts.push(label)
    })
    qualityOptions.value = opts.length ? opts : ['默认']

    const currentKey = normQ(quality.value)
    if (qualityMap.has(currentKey)) {
      quality.value = qualityMap.get(currentKey)
    } else {
      quality.value = qualityOptions.value[0]
    }
    subtitleOptions.value = (target.subtitles || []).map(s => ({ lang: s.lang || '字幕', url: s.url }))
    if (!subtitleOptions.value.some(item => !item.url)) {
      subtitleOptions.value.push({ lang: '关闭字幕', url: '' })
    }
    const firstSubtitle = subtitleOptions.value.find(item => item.url)
    subtitle.value = firstSubtitle?.url || ''
  }
}

async function recordHistoryView(targetEpisode, progressValue = 0, force = false) {
  if (!targetEpisode || !contentId.value) return
  if (!isTokenValid()) {
    if (!historyLoginPrompted) {
      ElMessage.info('登录后才能记录观看历史')
      historyLoginPrompted = true
    }
    return
  }
  const episodeId = toIdString(targetEpisode.id)
  const now = Date.now()
  const safeProgress = Math.max(0, Math.floor(Number(progressValue || 0)))
  const canSkip = !force
    && lastHistoryEpisodeId === episodeId
    && Math.abs(safeProgress - lastHistoryProgressValue) < PROGRESS_SAVE_MIN_DELTA_SECONDS
    && now - lastHistoryReportAt < PROGRESS_SAVE_INTERVAL_MS
  if (canSkip) return
  lastHistoryEpisodeId = episodeId
  lastHistoryProgressValue = safeProgress
  lastHistoryReportAt = now
  try {
    await recordHistory({
      contentId: toIdString(contentId.value),
      contentType: 1,
      progressValue: safeProgress,
      extra: {
        episodeId: toIdString(targetEpisode.id),
        episodeNo: targetEpisode.epNo,
        episodeTitle: targetEpisode.title
      }
    })
  } catch (err) {
    console.error(err?.response?.status, err?.response?.data || err)
  }
}

watch(() => route.params.id, (val) => {
  const next = toIdString(val)
  if (next && next !== contentId.value) {
    void flushCurrentProgress(true)
    contentId.value = next
    pendingEpisodeId.value = route.query.episodeId != null ? toIdString(route.query.episodeId) : null
    loadEpisode()
    loadInteraction()
    loadComments(true)
  }
})

watch(() => route.query.episodeId, (val) => {
  const next = val != null ? toIdString(val) : null
  if (pendingEpisodeId.value !== next) {
    void flushCurrentProgress(true)
    pendingEpisodeId.value = next
    if (!isLoading.value) updateCurrentEpisode(next)
  }
})

watch(
  () => [ep.value?.id, favoriteEpisodeIds.value.length],
  () => {
    syncEpisodeFavoriteState()
  }
)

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

function onQualitySelect(val){
  if (!val) return
  const match = qualityOptions.value.find(item => String(item).toUpperCase() === String(val).toUpperCase())
  if (match) {
    quality.value = match
  }
}

function onSubtitleSelect(val){
  subtitle.value = val || ''
}

function openDownloadDialog(){
  if (!ep.value) {
    ElMessage.warning('鏆傛棤鍙笅杞界殑鍓ч泦')
    return
  }
  const opts = downloadQualityOptions.value
  const current = quality.value
  const preferred = opts.find(item => normQ(item) === normQ(current))
  downloadQuality.value = preferred || opts[0] || current || '默认'
  downloadDialogVisible.value = true
}

function buildDownloadUrl(rawUrl) {
  if (!rawUrl || typeof window === 'undefined') return rawUrl || ''
  try {
    const base = new URL(rawUrl, window.location.origin)
    if (base.pathname.startsWith('/video/') && !base.searchParams.has('download')) {
      base.searchParams.set('download', '1')
    }
    return base.toString()
  } catch (error) {
    return rawUrl
  }
}

function confirmDownload(){
  const sources = Array.isArray(ep.value?.sources) ? ep.value.sources : []
  const match = resolveSourceByQuality(sortSourcesLatestFirst(sources), downloadQuality.value || quality.value)
  const url = match?.url || ep.value?.downloadUrl || currentPlayUrl.value
  if (!url) {
    ElMessage.warning('鏆傛棤鍙笅杞界殑瑙嗛閾炬帴')
    return
  }
  const a = document.createElement('a')
  a.href = buildDownloadUrl(url)
  a.download = ''
  document.body.appendChild(a)
  a.click()
  a.remove()
  downloadDialogVisible.value = false
}
function readEventTime(event) {
  const target = event?.target
  const currentTime = Number(target?.currentTime || 0)
  const duration = Number(target?.duration || 0)
  return {
    currentTime: Number.isFinite(currentTime) ? currentTime : 0,
    duration: Number.isFinite(duration) ? duration : 0,
  }
}

async function flushCurrentProgress(force = true) {
  if (!ep.value) return
  const { currentTime, duration } = getCurrentVideoSnapshot()
  await persistEpisodeProgress(currentTime, duration, { force, syncHistory: true })
}

async function onTime(event) {
  const { currentTime, duration } = readEventTime(event)
  await persistEpisodeProgress(currentTime, duration, { force: false, syncHistory: true })
}

async function onPause(event) {
  const { currentTime, duration } = readEventTime(event)
  await persistEpisodeProgress(currentTime, duration, { force: true, syncHistory: true })
}

async function onEnded() {
  await persistEpisodeProgress(0, 0, { force: true, syncHistory: true })
}


async function onToggleLikeAction(nextLiked){
  if (!contentId.value || interactionLoading.value) return
  const prevLiked = state.value.liked
  const prevDisliked = state.value.disliked
  const prevLikeCount = stats.value.like
  const prevDislikeCount = stats.value.dislike

  state.value.liked = !!nextLiked
  if (nextLiked !== prevLiked) {
    stats.value.like = Math.max(0, stats.value.like + (nextLiked ? 1 : -1))
  }
  if (nextLiked && prevDisliked) {
    state.value.disliked = false
    stats.value.dislike = Math.max(0, stats.value.dislike - 1)
  }

  interactionLoading.value = true
  try {
    const res = await toggleAnimeLike(toIdString(contentId.value))
    if (res.code === 200) {
      const liked = !!res.data
      if (liked !== state.value.liked) {
        stats.value.like = Math.max(0, stats.value.like + (liked ? 1 : -1))
      }
      state.value.liked = liked
      if (liked && state.value.disliked) {
        state.value.disliked = false
        stats.value.dislike = Math.max(0, stats.value.dislike - 1)
      }
    } else {
      state.value.liked = prevLiked
      state.value.disliked = prevDisliked
      stats.value.like = prevLikeCount
      stats.value.dislike = prevDislikeCount
    }
  } catch (error) {
    state.value.liked = prevLiked
    state.value.disliked = prevDisliked
    stats.value.like = prevLikeCount
    stats.value.dislike = prevDislikeCount
    console.error('鍒囨崲鐐硅禐澶辫触', error)
    ElMessage.error(error?.message || '鎿嶄綔澶辫触')
  } finally {
    interactionLoading.value = false
  }
}

async function onToggleDislikeAction(nextDisliked){
  if (!contentId.value || interactionLoading.value) return
  const prevDisliked = state.value.disliked
  const prevLiked = state.value.liked
  const prevDislikeCount = stats.value.dislike
  const prevLikeCount = stats.value.like

  state.value.disliked = !!nextDisliked
  if (nextDisliked !== prevDisliked) {
    stats.value.dislike = Math.max(0, stats.value.dislike + (nextDisliked ? 1 : -1))
  }
  if (nextDisliked && prevLiked) {
    state.value.liked = false
    stats.value.like = Math.max(0, stats.value.like - 1)
  }

  interactionLoading.value = true
  try {
    const res = await toggleAnimeDislike(toIdString(contentId.value))
    if (res.code === 200) {
      const disliked = !!res.data
      if (disliked !== state.value.disliked) {
        stats.value.dislike = Math.max(0, stats.value.dislike + (disliked ? 1 : -1))
      }
      state.value.disliked = disliked
      if (disliked && state.value.liked) {
        state.value.liked = false
        stats.value.like = Math.max(0, stats.value.like - 1)
      }
    } else {
      state.value.disliked = prevDisliked
      state.value.liked = prevLiked
      stats.value.dislike = prevDislikeCount
      stats.value.like = prevLikeCount
    }
  } catch (error) {
    state.value.disliked = prevDisliked
    state.value.liked = prevLiked
    stats.value.dislike = prevDislikeCount
    stats.value.like = prevLikeCount
    console.error('鍒囨崲鐐硅俯澶辫触', error)
    ElMessage.error(error?.message || '鎿嶄綔澶辫触')
  } finally {
    interactionLoading.value = false
  }
}

async function toggleCollect(next){
  if (!contentId.value || interactionLoading.value) return
  if (!ep.value?.id) return
  if (ep.value?.epNo == null) return
  if (!isTokenValid()) {
    ElMessage.info('登录后才能收藏')
    return
  }

  const prev = state.value.collected
  const intended = typeof next === 'boolean' ? next : !prev
  state.value.collected = intended

  interactionLoading.value = true
  try {
    const res = await toggleEpisodeFavorite(
      toIdString(contentId.value),
      toIdString(ep.value.id),
      Number(ep.value.epNo)
    )
    if (res.code === 200) {
      state.value.collected = !!res.data
      const normalizedId = toIdString(ep.value.id)
      if (res.data) {
        if (!favoriteEpisodeIds.value.includes(normalizedId)) {
          favoriteEpisodeIds.value.push(normalizedId)
        }
      } else {
        favoriteEpisodeIds.value = favoriteEpisodeIds.value.filter(id => id !== normalizedId)
      }
    } else {
      state.value.collected = prev
    }
  } catch (error) {
    state.value.collected = prev
    console.error('鏀惰棌澶辫触', error)
    ElMessage.error(error?.message || '鏀惰棌澶辫触')
  } finally {
    interactionLoading.value = false
  }
}
async function toggleSubscribe(next){
  if (!contentId.value || interactionLoading.value) return
  if (!isTokenValid()) {
    ElMessage.info('登录后才能订阅')
    return
  }

  const prev = state.value.subscribed
  const intended = typeof next === 'boolean' ? next : !prev
  state.value.subscribed = intended

  interactionLoading.value = true
  try {
    const res = await toggleAnimeFollow(toIdString(contentId.value))
    if (res.code === 200) {
      state.value.subscribed = !!res.data
    } else {
      state.value.subscribed = prev
    }
  } catch (error) {
    state.value.subscribed = prev
    console.error('璁㈤槄澶辫触', error)
    ElMessage.error(error?.message || '璁㈤槄澶辫触')
  } finally {
    interactionLoading.value = false
  }
}
function share(){
  try {
    const shareData = {
      title: animeTitle.value || document.title,
      url: window.location.href
    }
    if (navigator.share) {
      navigator.share(shareData)
    } else if (navigator.clipboard?.writeText) {
      navigator.clipboard.writeText(shareData.url)
      ElMessage.success('已复制播放链接')
    }
  } catch (err) {
    console.error(err?.response?.status, err?.response?.data || err)
    ElMessage.info('分享功能不可用')
  }
}

async function handlePostComment(text) {
  const content = typeof text === 'string' ? text.trim() : ''
  if (!content || !ep.value?.id) return
  const parentId = replyParentId.value ? toIdString(replyParentId.value) : null
  try {
    const res = await postComment({
      targetType: CommentTargetType.EPISODE,
      targetId: toIdString(ep.value.id),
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
        commentPlaceholder.value = '添加评论...'
      } else {
        commentList.value = [vo, ...commentList.value]
        commentDisplayTotal.value += 1
        commentPageTotal.value += 1
      }
      ElMessage.success('评论已发布')
    }
  } catch (error) {
    console.error('鍙戝竷璇勮澶辫触', error)
    ElMessage.error(error?.message || '鍙戝竷澶辫触')
  }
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

async function handleCommentLike(id) {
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
    console.error('鏇存柊璇勮鐐硅禐澶辫触', error)
    ElMessage.error(error?.message || '鎿嶄綔澶辫触')
  }
}

async function handleCommentDislike(id) {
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
    console.error('鏇存柊璇勮鐐硅俯澶辫触', error)
    ElMessage.error(error?.message || '鎿嶄綔澶辫触')
  }
}

async function handleCommentReport(payload) {
  const normalizedId = toIdString(payload?.commentId ?? payload)
  const target = findCommentById(commentList.value, normalizedId)
  if (!target) return
  try {
    await reportCommentApi(normalizedId, { reason: payload?.reason || '' })
    target.reportedByCurrentUser = true
    ElMessage.success('举报已提交')
  } catch (error) {
    console.error('涓炬姤璇勮澶辫触', error)
    ElMessage.error(error?.message || '涓炬姤澶辫触')
  }
}

function handleCommentReply(payload) {
  const id = payload?.commentId ?? payload
  const name = typeof payload === 'object' ? payload?.replyToUsername : ''
  replyParentId.value = id != null ? toIdString(id) : null
  commentPlaceholder.value = name ? `回复 @${name}` : '添加评论...'
  nextTick(() => commentSectionRef.value?.focusInput?.())
}

async function handleLoadReplies({ parentCommentId }) {
  if (!parentCommentId || !ep.value?.id) return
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
    console.error('鍔犺浇鍥炲澶辫触', e)
    ElMessage.error(e?.message || '鍔犺浇澶辫触')
  }
}

async function reloadPage() {
  await Promise.all([loadEpisode(), loadInteraction(), loadComments(true)])
}

function goEpisode(item){
  if (!item?.id) return
  void flushCurrentProgress(true)
  router.push({
    name: 'Player',
    params: { id: contentId.value },
    query: { episodeId: String(item.id), ...resolveTitleQuery() },
  })
}


function openRecommend(v){
  if (!v?.id) return
  void flushCurrentProgress(true)
  router.push({ name: 'AnimeDetail', params: { id: v.id } })
}

function onVisibilityChange() {
  if (document.visibilityState === 'hidden') {
    flushCurrentProgressWithKeepalive()
  }
}

function onPageHide() {
  flushCurrentProgressWithKeepalive()
}

function onBeforeUnload() {
  flushCurrentProgressWithKeepalive()
}

onBeforeRouteLeave((_to, _from, next) => {
  void flushCurrentProgress(true)
  next()
})

onMounted(() => {
  useMusicPlayerStore().pause()
  loadEpisode()
  loadInteraction()
  loadComments(true)
  window.addEventListener('pagehide', onPageHide)
  window.addEventListener('beforeunload', onBeforeUnload)
  document.addEventListener('visibilitychange', onVisibilityChange)
})

onBeforeUnmount(() => {
  window.removeEventListener('pagehide', onPageHide)
  window.removeEventListener('beforeunload', onBeforeUnload)
  document.removeEventListener('visibilitychange', onVisibilityChange)
  flushCurrentProgressWithKeepalive()
  void flushCurrentProgress(true)
})
</script>

<style scoped>
/* 鈥斺€?鍩虹瀹瑰櫒涓庡竷灞€锛堟闈㈠ぇ灞忥級 鈥斺€?*/
/* 瀹瑰櫒锛氭渶澶у搴?1600锛屽乏鍙崇暀鐧?20 */
.page-wrap {
  width: 100%;
  max-width: 1600px;
  margin: 0 auto;
  padding: 16px 20px;
}

/* 缃戞牸锛氫富鍒?+ 360px 渚ф爮锛屽垪闂磋窛 16 */
.grid {
  display: grid;
  grid-template-columns: 1fr 360px;
  gap: 16px;
}

.left, .right { display: flex; flex-direction: column; gap: 12px; }

.module-box {
  background: #fff;
  border: 1px solid #eaeaea;
  border-radius: 8px;
  padding: 12px;
  box-shadow: 0 4px 12px rgba(0,0,0,.06);
}

.player-box { padding: 0; } /* 鎾斁鍣ㄥ鍣ㄥ幓鍐呰竟璺?*/
.aside-title { font-weight: 600; margin-bottom: 8px; }

/* 濡傛灉浣犵敤浜嗕繚鎸?16:9 鐨勫鍖呰９锛堝彲閫夛級锛屼繚鎸佹挱鏀惧櫒鑷€傚簲 */
.player-aspect {
  position: relative;
  width: 100%;
  aspect-ratio: 16 / 9;
  background: #000;
  overflow: hidden;
  border-radius: 8px;
}
.player-aspect :global(video),
.player-aspect :global(canvas),
.player-aspect :global(.artplayer) {
  position: absolute; inset: 0;
  width: 100%; height: 100%;
}

/* 鈥斺€?鏂偣涓€锛氣墹1600 鈥斺€?閫傞厤瀹藉睆鍒颁腑灞忥紝鐣ョ缉甯冨眬 鈥斺€?*/
@media (max-width: 1600px) {
  .page-wrap { max-width: 1400px; padding: 16px; }
  .grid { grid-template-columns: 1fr 340px; gap: 14px; }
}

/* 鈥斺€?鏂偣浜岋細鈮?400 鈥斺€?甯歌绗旇鏈?1536/1366 鏇寸揣鍑?鈥斺€?*/
@media (max-width: 1400px) {
  .page-wrap { max-width: 1280px; padding: 14px 16px; }
  .grid { grid-template-columns: 1fr 320px; gap: 14px; }
  .module-box { padding: 10px; }
}

/* 鈥斺€?鏂偣涓夛細鈮?200 鈥斺€?灏忎竴鐐圭殑绗旂數锛屼晶鏍?300锛岄棿璺?12 鈥斺€?*/
@media (max-width: 1200px) {
  .page-wrap { max-width: 1140px; padding: 12px 14px; }
  .grid { grid-template-columns: 1fr 300px; gap: 12px; }
  /* 浜掑姩鏉″厑璁告崲琛岋紝閬垮厤婧㈠嚭锛堝闇€鏀惧埌 InteractionBar.vue 鍐呭垯蹇界暐杩欐潯锛?*/
  .interaction-bar { flex-wrap: wrap; }
}

/* 鈥斺€?鏂偣鍥涳細鈮?000 鈥斺€?骞虫澘/鏇寸獎绗旇鏈紝鍗曞垪鍫嗗彔 鈥斺€?*/
@media (max-width: 1000px) {
  .page-wrap { max-width: 100%; padding: 10px 12px; }
  .grid { grid-template-columns: 1fr; gap: 12px; }
  .left, .right { gap: 10px; }
  .module-box { padding: 10px; }
}

/* 鈥斺€?鏂偣浜旓細鈮?68 鈥斺€?鎵嬫満杩涗竴姝ョ揣鍑戯紙鍙€夛級 鈥斺€?*/
@media (max-width: 768px) {
  .page-wrap { padding: 8px 10px; }
  .module-box { border-radius: 6px; }
}
</style>

