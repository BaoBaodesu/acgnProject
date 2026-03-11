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
                :qualities="qualityOptions"
                :quality="quality"
                :subtitles="subtitleOptions"
                :subtitle="subtitle"
                @quality-change="onQualitySelect"
                @subtitle-change="onSubtitleSelect"
                @timeupdate="onTime"
                @ended="onEnded"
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
            <div class="aside-title">视频合集</div>
            <PlaylistSection
                :episodes="episodeList"
                :activeId="ep.id"
                @select="goEpisode"
            />
          </div>

          <div class="module-box" v-if="recommends.length">
            <div class="aside-title">相关推荐</div>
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
        <p class="text-slate-700">是否下载{{ downloadTitle }}</p>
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
import { ref, computed, nextTick, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/js/user.js'
import { useMusicPlayerStore } from '@/stores/useMusicPlayerStore'
import { isTokenValid } from '@/js/auth'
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
import { BASE_URL } from '@/api/request'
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

function formatQuality(value) {
  const raw = (value ?? '默认').toString().trim()
  return raw ? raw.toUpperCase() : '默认'
}

function normQ(q) {
  return formatQuality(q).toLowerCase() // '1080p' == '1080P'
}

function sortSourcesLatestFirst(list = []) {
  // 用 URL 里的时间戳/文件名做一个“倒序”，新文件在前
  const arr = [...list];
  arr.sort((a, b) => {
    const sa = a?.url || '', sb = b?.url || '';
    return sb.localeCompare(sa); // 字符串倒序：...230530_... 会排在 ...225233_... 前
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
    username: item.username || '匿名用户',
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
const commentPlaceholder = ref('添加评论…')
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
      stats.value.like = Number(data.likeCount ?? 0) || 0
      stats.value.dislike = Number(data.dislikeCount ?? 0) || 0
      commentDisplayTotal.value = Number(data.commentCount ?? commentDisplayTotal.value ?? 0) || 0
      favoriteEpisodeIds.value = Array.isArray(data.favoriteEpisodeIds)
        ? data.favoriteEpisodeIds.map(item => toIdString(item)).filter(Boolean)
        : []
      syncEpisodeFavoriteState()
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
    console.error('加载评论失败', error)
    ElMessage.error(error?.message || '评论加载失败')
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
    loadError.value = '无效的视频ID'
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
    console.error('加载剧集信息失败', error)
    loadError.value = error?.message || '加载失败，请稍后重试'
    ep.value = null
    episodeList.value = []
    animeDetail.value = null
    recommends.value = []
  } finally {
    isLoading.value = false
  }
}

function updateCurrentEpisode(rawId) {
  let targetId = rawId != null ? toIdString(rawId) : null
  let target = targetId ? episodeList.value.find(item => toIdString(item.id) === targetId) : null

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
  if (target) {
    recordHistoryView(target)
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

async function recordHistoryView(targetEpisode) {
  if (!targetEpisode || !contentId.value) return
  if (!isTokenValid()) {
    if (!historyLoginPrompted) {
      ElMessage.info('登录后才能记录观看历史')
      historyLoginPrompted = true
    }
    return
  }
  const episodeId = toIdString(targetEpisode.id)
  if (lastHistoryEpisodeId === episodeId) return
  lastHistoryEpisodeId = episodeId
  try {
    await recordHistory({
      contentId: toIdString(contentId.value),
      contentType: 1,
      progressValue: 0,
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
    ElMessage.warning('暂无可下载的剧集')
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
    ElMessage.warning('暂无可下载的视频链接')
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
let tick = 0
async function onTime(e){
  tick++
  if (tick % 30 === 0 && ep.value) {
    try {
      await saveEpisodeProgress(
        toIdString(contentId.value),
        toIdString(ep.value.id),
        ep.value.epNo,
        e?.target?.currentTime | 0
      )
    } catch (err) {
      console.error(err?.response?.status, err?.response?.data || err)
    }
  }
}
async function onEnded(){
  if (ep.value) {
    try {
      await saveEpisodeProgress(
        toIdString(contentId.value),
        toIdString(ep.value.id),
        ep.value.epNo,
        0
      )
    } catch (err) {
      console.error(err?.response?.status, err?.response?.data || err)
    }
  }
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
    console.error('切换点赞失败', error)
    ElMessage.error(error?.message || '操作失败')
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
    console.error('切换点踩失败', error)
    ElMessage.error(error?.message || '操作失败')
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
    console.error('收藏失败', error)
    ElMessage.error(error?.message || '收藏失败')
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
    console.error('订阅失败', error)
    ElMessage.error(error?.message || '订阅失败')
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
    console.error('更新评论点赞失败', error)
    ElMessage.error(error?.message || '操作失败')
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
    console.error('更新评论点踩失败', error)
    ElMessage.error(error?.message || '操作失败')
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
    console.error('举报评论失败', error)
    ElMessage.error(error?.message || '举报失败')
  }
}

function handleCommentReply(payload) {
  const id = payload?.commentId ?? payload
  const name = typeof payload === 'object' ? payload?.replyToUsername : ''
  replyParentId.value = id != null ? toIdString(id) : null
  commentPlaceholder.value = name ? `回复 @${name}` : '添加评论…'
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
    console.error('加载回复失败', e)
    ElMessage.error(e?.message || '加载失败')
  }
}

async function reloadPage() {
  await Promise.all([loadEpisode(), loadInteraction(), loadComments(true)])
}

function goEpisode(item){
  if (!item?.id) return
  router.push({
    name: 'Player',
    params: { id: contentId.value },
    query: { episodeId: String(item.id), ...resolveTitleQuery() },
  })
}


function openRecommend(v){
  if (!v?.id) return
  router.push({ name: 'AnimeDetail', params: { id: v.id } })
}

onMounted(() => {
  useMusicPlayerStore().pause()
  loadEpisode()
  loadInteraction()
  loadComments(true)
})
</script>

<style scoped>
/* —— 基础容器与布局（桌面大屏） —— */
/* 容器：最大宽度 1600，左右留白 20 */
.page-wrap {
  width: 100%;
  max-width: 1600px;
  margin: 0 auto;
  padding: 16px 20px;
}

/* 网格：主列 + 360px 侧栏，列间距 16 */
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

.player-box { padding: 0; } /* 播放器容器去内边距 */
.aside-title { font-weight: 600; margin-bottom: 8px; }

/* 如果你用了保持 16:9 的外包裹（可选），保持播放器自适应 */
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

/* —— 断点一：≤1600 —— 适配宽屏到中屏，略缩布局 —— */
@media (max-width: 1600px) {
  .page-wrap { max-width: 1400px; padding: 16px; }
  .grid { grid-template-columns: 1fr 340px; gap: 14px; }
}

/* —— 断点二：≤1400 —— 常见笔记本 1536/1366 更紧凑 —— */
@media (max-width: 1400px) {
  .page-wrap { max-width: 1280px; padding: 14px 16px; }
  .grid { grid-template-columns: 1fr 320px; gap: 14px; }
  .module-box { padding: 10px; }
}

/* —— 断点三：≤1200 —— 小一点的笔电，侧栏 300，间距 12 —— */
@media (max-width: 1200px) {
  .page-wrap { max-width: 1140px; padding: 12px 14px; }
  .grid { grid-template-columns: 1fr 300px; gap: 12px; }
  /* 互动条允许换行，避免溢出（如需放到 InteractionBar.vue 内则忽略这条） */
  .interaction-bar { flex-wrap: wrap; }
}

/* —— 断点四：≤1000 —— 平板/更窄笔记本，单列堆叠 —— */
@media (max-width: 1000px) {
  .page-wrap { max-width: 100%; padding: 10px 12px; }
  .grid { grid-template-columns: 1fr; gap: 12px; }
  .left, .right { gap: 10px; }
  .module-box { padding: 10px; }
}

/* —— 断点五：≤768 —— 手机进一步紧凑（可选） —— */
@media (max-width: 768px) {
  .page-wrap { padding: 8px 10px; }
  .module-box { border-radius: 6px; }
}
</style>
