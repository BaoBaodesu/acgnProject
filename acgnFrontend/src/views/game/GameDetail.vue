<template>
  <div class="min-h-screen bg-slate-50 text-slate-900">
    <!-- 顶部 Hero 区（浅色） -->
    <div class="border-b bg-gradient-to-r from-slate-50 via-white to-slate-100">
      <div class="mx-auto flex max-w-6xl gap-6 px-4 py-8 md:py-10">
        <div class="flex-shrink-0">
          <div class="relative h-64 w-48 overflow-hidden rounded-xl bg-slate-100 shadow">
            <img
                v-if="detail?.game?.coverUrl"
                :src="detail.game.coverUrl"
                alt="cover"
                class="h-full w-full object-cover"
            />
            <div
                v-else
                class="flex h-full w-full items-center justify-center text-xs text-slate-400"
            >
              暂无封面
            </div>
          </div>
        </div>

        <div class="flex-1 space-y-4">
          <p class="text-xs font-semibold uppercase tracking-[0.3em] text-rose-500">
            Game
          </p>
          <h1 class="text-2xl font-bold md:text-3xl">
            {{ detail?.game?.title }}
          </h1>
          <p class="text-sm text-slate-600">
            {{ detail?.game?.descrBrief }}
          </p>

          <div
              v-if="detail?.tags && detail.tags.length"
              class="flex flex-wrap gap-2 text-xs"
          >
            <span
                v-for="tag in detail.tags"
                :key="tag"
                class="rounded-full bg-slate-200 px-3 py-1 text-slate-700"
            >
              {{ tag }}
            </span>
          </div>

          <div
              v-if="detail?.platforms && detail.platforms.length"
              class="flex flex-wrap gap-2 text-xs"
          >
            <span
                v-for="platform in detail.platforms"
                :key="platform.code"
                class="rounded-full bg-slate-100 px-3 py-1 text-slate-700"
            >
              {{ platform.name }}
            </span>
          </div>

          <div class="flex flex-wrap items-center gap-3 text-sm">
            <button
                class="inline-flex items-center rounded-full border px-3 py-1 text-sm transition hover:bg-slate-50"
                :class="interaction.liked ? 'border-blue-500 text-blue-600 bg-blue-50' : 'border-slate-300 text-slate-700'"
                :disabled="interactionLoading"
                @click="onToggleGameLike"
            >
              点赞
            </button>

            <button
                class="inline-flex items-center rounded-full border px-3 py-1 text-sm transition hover:bg-slate-50"
                :class="interaction.disliked ? 'border-slate-500 text-slate-700 bg-slate-100' : 'border-slate-300 text-slate-700'"
                :disabled="interactionLoading"
                @click="onToggleGameDislike"
            >
              不喜欢
            </button>

            <button
                v-if="detail?.game?.officialUrl"
                type="button"
                class="inline-flex items-center gap-1.5 rounded-full bg-blue-500 px-4 py-1.5 text-sm font-medium text-white transition hover:bg-blue-600"
                @click="onGoToOfficial"
            >
              <ArrowTopRightOnSquareIcon class="h-4 w-4" />
              前往官网
            </button>

            <select
                v-model="status"
                class="rounded border border-slate-300 bg-white px-3 py-2 text-sm text-slate-800"
            >
              <option value="not-started">未开始</option>
              <option value="playing">在玩</option>
              <option value="completed">已通关</option>
              <option value="backlog">搁置</option>
            </select>

            <div class="flex flex-wrap items-center gap-3 text-xs text-slate-500">
              <span class="inline-flex items-center gap-1">
                <EyeIcon class="h-4 w-4" />
                {{ detail?.stats?.views || 0 }}
              </span>
              <span class="inline-flex items-center gap-1">
                <HeartIcon class="h-4 w-4 text-rose-500" />
                {{ detail?.stats?.likes ?? 0 }}
              </span>
              <span class="inline-flex items-center gap-1">
                <ChatBubbleLeftEllipsisIcon class="h-4 w-4" />
                {{ detail?.stats?.comments || 0 }}
              </span>
            </div>
          </div>

          <div v-if="relationButtons.length" class="flex flex-wrap items-center gap-3 text-sm mt-3">
            <button
              v-for="rel in relationButtons"
              :key="rel.type"
              class="inline-flex items-center rounded-full border border-slate-300 px-3 py-1 text-sm text-slate-700 transition hover:bg-slate-50"
              @click="router.push(rel.route)"
            >
              {{ rel.label }}
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- 主体内容（浅色卡片） -->
    <div class="mx-auto max-w-6xl space-y-8 px-4 py-8">
      <!-- 媒体画廊 -->
      <section
          v-if="detail?.media?.length"
          class="rounded-2xl bg-white p-4 shadow-sm ring-1 ring-slate-200"
      >
        <h3 class="mb-3 text-lg font-semibold text-slate-900">媒体画廊</h3>
        <div class="flex items-center gap-4 overflow-x-auto pb-3">
          <button
              v-for="(item, idx) in detail.media"
              :key="idx"
              class="relative h-32 min-w-[200px] overflow-hidden rounded-lg bg-slate-100"
              @click="openMedia(item)"
          >
            <img
                v-if="item.thumbnail || item.url"
                :src="item.thumbnail || item.url"
                class="h-full w-full object-cover"
            />
            <span
                v-if="item.type === 'video'"
                class="absolute inset-0 flex items-center justify-center"
            >
              <PlayCircleIcon
                  class="h-10 w-10 text-white drop-shadow-lg"
              />
            </span>
          </button>
        </div>
      </section>

      <!-- 介绍 + 侧栏信息 -->
      <section class="grid gap-6 lg:grid-cols-[1.6fr,1fr]">
        <article
            class="space-y-4 rounded-2xl bg-white p-6 text-slate-900 shadow-sm ring-1 ring-slate-200"
        >
          <h3 class="text-lg font-bold">游戏介绍</h3>
          <p class="leading-relaxed text-slate-700">
            {{ detail?.game?.description || '暂无介绍' }}
          </p>
        </article>

        <aside
            class="space-y-4 rounded-2xl bg-white p-6 text-slate-900 shadow-sm ring-1 ring-slate-200"
        >
          <h4 class="text-lg font-bold">信息</h4>
          <dl class="grid grid-cols-2 gap-3 text-sm">
            <template
                v-for="(value, label) in infoList"
                :key="label"
            >
              <dt class="text-slate-500">{{ label }}</dt>
              <dd class="font-medium">{{ value }}</dd>
            </template>
          </dl>

          <div class="space-y-2 text-sm">
            <p class="text-slate-500">支持语言</p>
            <div class="flex flex-wrap gap-2">
              <span
                  v-for="lang in detail?.game?.supportLang || []"
                  :key="lang"
                  class="rounded-full bg-slate-100 px-2 py-1"
              >
                {{ lang }}
              </span>
            </div>
          </div>

          <div
              v-if="detail?.links && detail.links.length"
              class="space-y-2 text-sm"
          >
            <p class="text-slate-500">外部链接</p>
            <div class="flex flex-wrap gap-2">
              <a
                  v-for="link in detail.links"
                  :key="link.url"
                  :href="link.url"
                  target="_blank"
                  rel="noopener"
                  class="inline-flex items-center gap-1 rounded-full bg-[var(--theme-accent,#e60012)] px-3 py-1 text-white"
              >
                <ArrowTopRightOnSquareIcon class="h-4 w-4" />
                <span>{{ link.label }}</span>
              </a>
            </div>
          </div>
        </aside>
      </section>

      <!-- 相关新闻 -->
      <section>
        <div
            class="rounded-2xl bg-white p-6 text-slate-900 shadow-sm ring-1 ring-slate-200"
        >
          <div class="mb-4 flex items-center justify-between">
            <h4 class="text-lg font-bold">相关资讯</h4>
            <router-link
                to="/game/news"
                class="inline-flex items-center gap-1 text-sm text-[var(--theme-accent,#e60012)]"
            >
              更多
              <ChevronRightIcon class="h-4 w-4" />
            </router-link>
          </div>
          <div class="space-y-3">
            <button
                v-for="item in news"
                :key="item.id"
                class="flex w-full items-center justify-between rounded-lg px-3 py-2 text-left hover:bg-slate-50"
                @click="router.push(`/game/news/${item.id}`)"
            >
              <div>
                <p class="text-sm font-semibold">
                  {{ item.title }}
                </p>
                <p class="text-xs text-slate-500">
                  {{ item.publishDate }}
                </p>
              </div>
              <span class="text-xs text-slate-400">
                {{ item.source }}
              </span>
            </button>
          </div>
        </div>
      </section>

      <!-- 相关推荐 -->
      <section v-if="relatedList.length">
        <div class="rounded-2xl bg-white p-6 text-slate-900 shadow-sm ring-1 ring-slate-200">
          <h4 class="mb-4 text-lg font-bold">相关推荐</h4>
          <div class="grid grid-cols-2 gap-4 sm:grid-cols-3 md:grid-cols-6">
            <router-link
              v-for="item in relatedList"
              :key="item.contentId"
              :to="`/game/${item.contentId}`"
              class="group"
            >
              <div class="relative aspect-[2/3] overflow-hidden rounded-lg bg-slate-100">
                <img :src="item.coverUrl" :alt="item.title" class="h-full w-full object-cover transition-transform duration-300 group-hover:scale-105" />
                <span v-if="item.badgeText" class="absolute right-1 top-1 rounded bg-red-500 px-1.5 py-0.5 text-xs text-white">{{ item.badgeText }}</span>
              </div>
              <p class="mt-2 truncate text-sm">{{ item.title }}</p>
            </router-link>
          </div>
        </div>
      </section>

      <!-- 评论 -->
      <section
          v-if="contentId"
          class="rounded-2xl bg-white p-6 text-slate-900 shadow-sm ring-1 ring-slate-200"
      >
        <CommentSection
            ref="commentSectionRef"
            :total="commentDisplayTotal"
            :comments="commentList"
            v-model:order="commentOrder"
            :loading="commentLoading"
            :show-load-more="commentHasMore"
            :user-avatar="userAvatar"
            :placeholder="commentPlaceholder"
            @submit="handlePostComment"
            @like="handleCommentLike"
            @dislike="handleCommentDislike"
            @report="handleCommentReport"
            @reply="handleCommentReply"
            @load-more="loadMoreComments"
            @load-replies="handleLoadReplies"
        />
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import gameApi from '@/api/gameApi'
import { getRelatedGame } from '@/api/portal/recommendApi'
import {
  fetchGameInteraction,
  toggleGameDislike,
  toggleGameLike,
} from '@/api/gameInteraction'
import {
  CommentTargetType,
  cancelDislikeComment,
  cancelLikeComment,
  dislikeComment as dislikeCommentApi,
  fetchCommentTree,
  fetchReplies,
  likeComment as likeCommentApi,
  postComment,
  reportComment as reportCommentApi,
} from '@/api/comment'
import { useUserStore } from '@/js/user'
import { useBreadcrumbTitlesStore } from '@/stores/breadcrumbTitles'
import CommentSection from '@/components/CommentSection.vue'
import type { GameNewsItem, GameStatus } from '@/types/game'
import {
  ArrowTopRightOnSquareIcon,
  ChatBubbleLeftEllipsisIcon,
  ChevronRightIcon,
  EyeIcon,
  HeartIcon,
  PlayCircleIcon,
} from '@heroicons/vue/24/solid'
import { toIdString } from '@/js/id'
import { toAbsoluteUrl } from '@/api/animeApi'
import { getContentRelations, CONTENT_TYPE_LABEL, CONTENT_TYPE_ROUTE } from '@/api/contentRelationApi'
import defaultAvatar from '@/assets/avatar.png'
import { BASE_URL } from '@/api/request'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const breadcrumbTitles = useBreadcrumbTitlesStore()

const detail = ref<any>(null)
const news = ref<GameNewsItem[]>([])
const status = ref<GameStatus>('not-started')
const statusReady = ref(false)
const relatedList = ref<any[]>([])

const interaction = ref({
  liked: false,
  disliked: false,
  inLibrary: false,
  inWishlist: false,
})
const interactionLoading = ref(false)
const relations = ref<any[]>([])
const relationButtons = computed(() =>
  relations.value.map((r: any) => ({
    type: r.target_type,
    label: '相关' + (CONTENT_TYPE_LABEL[r.target_type] || ''),
    route: (CONTENT_TYPE_ROUTE[r.target_type] || '/') + String(r.target_id ?? ''),
  }))
)

const COMMENT_PAGE_SIZE = 10
const commentList = ref<any[]>([])
const commentLoading = ref(false)
const commentOrder = ref('hot')
const commentPage = ref(1)
const commentPageTotal = ref(0)
const commentDisplayTotal = ref(0)
const commentPlaceholder = ref('添加评论…')
const replyParentId = ref<string | null>(null)
const commentSectionRef = ref<InstanceType<typeof CommentSection> | null>(null)
let commentFetchId = 0

const commentHasMore = computed(() => commentList.value.length < commentPageTotal.value)
const userAvatar = computed(() => {
  const url = userStore.avatarUrl
  if (!url) return defaultAvatar
  if (/^https?:\/\//i.test(url)) return url
  return url.startsWith('/') ? `${BASE_URL}${url}` : `${BASE_URL}/${url}`
})

function mapComment(item: any = {}) {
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

const contentId = computed(() => toIdString(route.params.id))

const infoList = computed(() => ({
  开发商: detail.value?.game?.developer || '未知',
  发行商: detail.value?.game?.publisher || '未知',
  发售时间: detail.value?.game?.releaseDate || '未知',
  支持平台: (detail.value?.platforms || [])
      .map((p: any) => p.name)
      .join(' / '),
  支持语言: (detail.value?.game?.supportLang || []).join('、'),
}))

const loadRelations = async () => {
  if (!contentId.value) return
  try {
    const res = await getContentRelations(contentId.value)
    relations.value = Array.isArray(res?.data) ? res.data : (Array.isArray(res) ? res : [])
  } catch (e) {
    relations.value = []
  }
}

const fetchDetail = async () => {
  try {
    const { id } = route.params
    const res = await gameApi.fetchGameDetail(id as string)
    detail.value = normalizeDetail(res)
    if (detail.value?.game?.title && contentId.value) {
      breadcrumbTitles.setGameTitle(contentId.value, detail.value.game.title)
    }
  } catch (e) {
    console.error('Failed to fetch game detail:', e)
  }
}

const loadComments = async (reset = false) => {
  if (!contentId.value) return
  if (commentLoading.value && !reset) return
  if (reset) {
    commentPage.value = 1
    commentList.value = []
  }
  commentLoading.value = true
  const fetchId = ++commentFetchId
  try {
    const res = await fetchCommentTree({
      targetType: CommentTargetType.GAME,
      targetId: contentId.value,
      page: commentPage.value,
      size: COMMENT_PAGE_SIZE,
      order: commentOrder.value,
      replySize: 3,
    })
    const data = res?.data ?? res
    if (fetchId !== commentFetchId) return
    const list = Array.isArray(data?.list) ? data.list.map(mapComment) : []
    const nextPageTotal = Number(data?.total ?? commentPageTotal.value ?? 0) || 0
    commentPageTotal.value = nextPageTotal
    if (!commentDisplayTotal.value || commentDisplayTotal.value < nextPageTotal) {
      commentDisplayTotal.value = nextPageTotal
    }
    commentPage.value = (Number(data?.page ?? commentPage.value) || commentPage.value) + 1
    if (reset) {
      commentList.value = list
    } else {
      const merged = [...commentList.value, ...list]
      const seen = new Set<string>()
      commentList.value = merged.filter((item) => {
        if (!item?.id) return false
        if (seen.has(String(item.id))) return false
        seen.add(String(item.id))
        return true
      })
    }
  } catch (e) {
    console.error('加载评论失败', e)
    ElMessage.error((e as Error)?.message || '评论加载失败')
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

function findRootComment(list: any[], commentId: string) {
  const id = toIdString(commentId)
  for (const item of list) {
    if (toIdString(item.id) === id) return item
    if (Array.isArray(item.replies) && item.replies.some((r: any) => toIdString(r.id) === id)) return item
  }
  return null
}

function findCommentById(list: any[], id: string) {
  const n = toIdString(id)
  for (const item of list) {
    if (toIdString(item.id) === n) return item
    if (Array.isArray(item.replies)) {
      const r = item.replies.find((x: any) => toIdString(x.id) === n)
      if (r) return r
    }
  }
  return null
}

const handlePostComment = async (text: string) => {
  const content = typeof text === 'string' ? text.trim() : ''
  if (!content || !contentId.value) return
  const parentId = replyParentId.value ? toIdString(replyParentId.value) : null
  try {
    const res = await postComment({
      targetType: CommentTargetType.GAME,
      targetId: contentId.value,
      content,
      parentId: parentId || undefined,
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
      if (detail.value?.stats) {
        detail.value.stats.comments = (detail.value.stats.comments || 0) + 1
      }
      ElMessage.success('评论已发布')
    }
  } catch (e) {
    console.error('发布评论失败', e)
    ElMessage.error((e as Error)?.message || '发布失败')
  }
}

const handleCommentLike = async (id: string) => {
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
  } catch (e) {
    console.error('更新评论点赞失败', e)
    ElMessage.error((e as Error)?.message || '操作失败')
  }
}

const handleCommentDislike = async (id: string) => {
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
  } catch (e) {
    console.error('更新评论点踩失败', e)
    ElMessage.error((e as Error)?.message || '操作失败')
  }
}

const handleCommentReport = async (payload: { commentId: string; reason: string }) => {
  const normalizedId = toIdString(payload?.commentId)
  const target = findCommentById(commentList.value, normalizedId)
  if (!target) return
  try {
    await reportCommentApi(normalizedId, { reason: payload?.reason || '' })
    target.reportedByCurrentUser = true
    ElMessage.success('举报已提交')
  } catch (e) {
    console.error('举报评论失败', e)
    ElMessage.error((e as Error)?.message || '举报失败')
  }
}

const handleCommentReply = (payload: { commentId: string; replyToUsername?: string }) => {
  const id = payload?.commentId ?? payload
  const name = typeof payload === 'object' ? payload?.replyToUsername : ''
  replyParentId.value = id != null ? toIdString(id) : null
  commentPlaceholder.value = name ? `回复 @${name}` : '添加评论…'
  nextTick(() => commentSectionRef.value?.focusInput?.())
}

const handleLoadReplies = async ({ parentCommentId }: { parentCommentId: string }) => {
  if (!parentCommentId || !contentId.value) return
  const pid = toIdString(parentCommentId)
  const root = commentList.value.find((item) => toIdString(item.id) === pid)
  if (!root) return
  const loaded = (root.replies || []).length
  const page = Math.floor(loaded / 20) + 1
  try {
    const res = await fetchReplies(pid, { page, size: 20, order: commentOrder.value })
    const data = res?.data ?? res
    const list = Array.isArray(data?.list) ? data.list.map(mapComment) : []
    if (!root.replies) root.replies = []
    const existingIds = new Set(root.replies.map((r: any) => toIdString(r.id)))
    for (const r of list) {
      if (!existingIds.has(toIdString(r.id))) {
        root.replies.push(r)
        existingIds.add(toIdString(r.id))
      }
    }
  } catch (e) {
    console.error('加载回复失败', e)
    ElMessage.error((e as Error)?.message || '加载失败')
  }
}

const fetchNews = async () => {
  try {
    const { id } = route.params
    const res = await gameApi.fetchGameNews(id as string)
    news.value = res?.data || res || []
  } catch (e) {
    console.error('Failed to fetch game news:', e)
  }
}

const loadRelated = async () => {
  try {
    const id = toIdString(route.params.id)
    const res = await getRelatedGame(id, 6)
    const list = res?.data || res || []
    relatedList.value = Array.isArray(list)
      ? list.map((item: any) => ({
          ...item,
          coverUrl: toAbsoluteUrl(item?.coverUrl || item?.cover || ''),
        }))
      : []
  } catch (e) {
    relatedList.value = []
  }
}

const loadInteraction = async () => {
  if (!contentId.value) return
  statusReady.value = false
  try {
    const res = await fetchGameInteraction(toIdString(contentId.value))
    if (res.code === 200 && res.data) {
      interaction.value = res.data
      status.value = normalizeUserStatus(res.data.userStatus)
      statusReady.value = true
      const cnt = Number(res.data?.commentCount ?? detail.value?.stats?.comments ?? 0)
      if (cnt > 0 && !commentDisplayTotal.value) commentDisplayTotal.value = cnt
    }
  } catch (e) {
    console.error('Failed to load interaction state:', e)
    statusReady.value = true
  }
}

const onToggleGameLike = async () => {
  if (!contentId.value || interactionLoading.value) return
  interactionLoading.value = true
  try {
    const res = await toggleGameLike(toIdString(contentId.value))
    if (res.code === 200) {
      interaction.value.liked = res.data
      if (res.data) interaction.value.disliked = false
      if (detail.value?.stats) {
        const likes = Number((detail.value.stats as any).likes) || 0
        ;(detail.value.stats as any).likes = res.data ? likes + 1 : Math.max(0, likes - 1)
      }
    }
  } finally {
    interactionLoading.value = false
  }
}

const onToggleGameDislike = async () => {
  if (!contentId.value || interactionLoading.value) return
  interactionLoading.value = true
  try {
    const res = await toggleGameDislike(toIdString(contentId.value))
    if (res.code === 200) {
      interaction.value.disliked = res.data
      if (res.data) interaction.value.liked = false
    }
  } finally {
    interactionLoading.value = false
  }
}

const onGoToOfficial = () => {
  const url = detail.value?.game?.officialUrl
  const title = detail.value?.game?.title || '该游戏'
  if (!url) return
  ElMessageBox.confirm(`是否前往「${title}」的官网？`, '提示', {
    confirmButtonText: '确认',
    cancelButtonText: '取消',
    type: 'info',
  })
    .then(() => {
      window.open(url, '_blank')
    })
    .catch(() => {})
}

const openMedia = (item: any) => {
  if (item.url && item.type === 'video') {
    window.open(item.url, '_blank')
  }
}

const normalizeDetail = (raw: any) => {
  const source = raw?.data || raw || {}
  const cover = toAbsoluteUrl(source.coverUrl || '')
  return {
    links: Array.isArray(source.links) ? source.links.filter((item: any) => item?.url) : [],
    media: Array.isArray(source.media) ? source.media : [],
    tags: Array.isArray(source.tags) ? source.tags : [],
    platforms: Array.isArray(source.platforms) ? source.platforms : [],
    stats: {
      views: source?.stats?.viewCount ?? 0,
      likes: source?.stats?.likeCount ?? 0,
      favorites: source?.stats?.favoriteCount ?? 0,
      comments: source?.stats?.commentCount ?? 0,
    },
    game: {
      id: source.id,
      title: source.title || '',
      descrBrief: source.descrBrief || '',
      coverUrl: cover,
      description: source.description || '',
      officialUrl: source.officialUrl || '',
      developer: source.developer || '',
      publisher: source.publisher || '',
      releaseDate: source.releaseDate || '',
      supportLang: Array.isArray(source.supportLangList) ? source.supportLangList : [],
      status: source.status || '',
    },
  }
}

const normalizeUserStatus = (value?: string): GameStatus => {
  switch (value) {
    case 'playing':
      return 'playing'
    case 'beaten':
    case 'completed':
      return 'completed'
    case 'dropped':
    case 'backlog':
      return 'backlog'
    default:
      return 'not-started'
  }
}

// 进入详情页时滚动到顶部（游戏中心布局的滚动容器是 #game-main-scroll）
function scrollToTop() {
  window.scrollTo(0, 0)
  const main = document.getElementById('game-main-scroll')
  if (main) main.scrollTop = 0
}

// 记录观看（用于详情页观看数，不鉴权）
function recordGameView() {
  const id = route.params.id
  if (id) gameApi.recordGameView(id)
}

// 初始化 & 路由复用
onMounted(async () => {
  scrollToTop()
  recordGameView()
  await fetchDetail()
  nextTick(scrollToTop)
  await Promise.all([fetchNews(), loadInteraction(), loadRelated(), loadComments(true), loadRelations()])
})

watch(
    () => route.params.id,
    async () => {
      scrollToTop()
      recordGameView()
      await fetchDetail()
      nextTick(scrollToTop)
      await Promise.all([fetchNews(), loadInteraction(), loadRelated(), loadComments(true), loadRelations()])
    },
)

// 状态变化时更新到后端
watch(
    () => status.value,
    async (newStatus, oldStatus) => {
      if (!statusReady.value) return
      if (newStatus === oldStatus) return
      try {
        const { id } = route.params
        await gameApi.updateGameStatus(id as string, newStatus)
      } catch (e) {
        console.error('Failed to update game status:', e)
      }
    },
)
</script>
