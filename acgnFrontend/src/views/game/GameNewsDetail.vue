<template>
  <div class="mx-auto max-w-4xl px-4 py-6">
    <div class="flex items-center justify-between">
      <button class="rounded-md border px-3 py-2 text-sm" @click="goBack">返回</button>
    </div>

    <div v-if="store.loading" class="mt-4 text-sm text-gray-500">加载中...</div>

    <div v-else-if="store.detail" class="mt-4">
      <h1 class="text-2xl font-semibold">{{ store.detail.title }}</h1>
      <div class="mt-2 text-xs text-gray-500">
        <span>{{ formatTime(store.detail.publishTime) }}</span>
        <span v-if="store.detail.author"> · {{ store.detail.author }}</span>
        <a
          v-if="store.detail.sourceUrl"
          class="ml-2 underline"
          :href="store.detail.sourceUrl"
          target="_blank"
          rel="noreferrer"
        >
          来源
        </a>
      </div>

      <div
        v-if="store.detail.coverUrl"
        class="mt-4 overflow-hidden rounded-lg bg-gray-100 aspect-video"
      >
        <img :src="detailCoverUrl" class="h-full w-full object-cover" alt="" />
      </div>

      <div v-if="store.detail.summary" class="mt-4 rounded-lg border p-4 text-sm text-gray-700">
        {{ store.detail.summary }}
      </div>

      <div class="mt-4 rounded-lg border p-4">
        <div
          v-if="sanitizedHtml"
          class="prose prose-sm max-w-none text-gray-800"
          v-html="sanitizedHtml"
        ></div>
        <pre
          v-else
          class="whitespace-pre-wrap text-sm leading-6 text-gray-800"
        >{{ store.detail.contentText }}</pre>
      </div>

      <!-- 评论 -->
      <section v-if="newsId" class="mt-8 rounded-2xl border bg-white p-6 shadow-sm">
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

    <div v-else class="mt-4 text-sm text-gray-500">未找到资讯内容</div>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useGameNewsStore } from '@/stores/gameNews'
import { useUserStore } from '@/js/user'
import { useBreadcrumbTitlesStore } from '@/stores/breadcrumbTitles'
import { toAbsoluteUrl } from '@/api/animeApi'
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
import CommentSection from '@/components/CommentSection.vue'
import { toIdString } from '@/js/id'
import defaultAvatar from '@/assets/avatar.png'
import { BASE_URL } from '@/api/request'

const route = useRoute()
const router = useRouter()
const store = useGameNewsStore()
const userStore = useUserStore()
const breadcrumbTitles = useBreadcrumbTitlesStore()

const newsId = computed(() => toIdString(route.params.id))

const COMMENT_PAGE_SIZE = 10
const commentList = ref([])
const commentLoading = ref(false)
const commentOrder = ref('hot')
const commentPage = ref(1)
const commentPageTotal = ref(0)
const commentDisplayTotal = ref(0)
const commentPlaceholder = ref('添加评论…')
const replyParentId = ref(null)
const commentSectionRef = ref(null)
let commentFetchId = 0

const commentHasMore = computed(() => commentList.value.length < commentPageTotal.value)
const userAvatar = computed(() => {
  const url = userStore.avatarUrl
  if (!url) return defaultAvatar
  if (/^https?:\/\//i.test(url)) return url
  return url.startsWith('/') ? `${BASE_URL}${url}` : `${BASE_URL}/${url}`
})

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

const detailCoverUrl = computed(() =>
  store.detail?.coverUrl ? toAbsoluteUrl(store.detail.coverUrl) : ''
)

const sanitizedHtml = computed(() => {
  const html = store.detail?.contentHtml
  if (!html) return ''
  const withoutScripts = String(html)
    .replace(/<script[\s\S]*?>[\s\S]*?<\/script>/gi, '')
    .replace(/<style[\s\S]*?>[\s\S]*?<\/style>/gi, '')
  const withoutOnEvents = withoutScripts.replace(/\son\w+="[^"]*"/gi, '')

  // 将正文中的 img src 统一转成绝对地址，保证图片可显示
  if (typeof document === 'undefined') {
    return withoutOnEvents
  }
  const wrapper = document.createElement('div')
  wrapper.innerHTML = withoutOnEvents
  const imgs = wrapper.querySelectorAll('img')
  imgs.forEach((img) => {
    const rawSrc = img.getAttribute('src') || ''
    const abs = toAbsoluteUrl(rawSrc)
    if (abs) {
      img.setAttribute('src', abs)
    }
  })
  return wrapper.innerHTML
})

async function load() {
  const id = route.params.id
  if (!id) return
  await store.loadDetail(id)
  if (store.detail?.title && newsId.value) {
    breadcrumbTitles.setGameNewsTitle(newsId.value, store.detail.title)
  }
}

async function loadComments(reset = false) {
  if (!newsId.value) return
  if (commentLoading.value && !reset) return
  if (reset) {
    commentPage.value = 1
    commentList.value = []
  }
  commentLoading.value = true
  const fetchId = ++commentFetchId
  try {
    const res = await fetchCommentTree({
      targetType: CommentTargetType.GAME_NEWS,
      targetId: newsId.value,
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
      const seen = new Set()
      commentList.value = merged.filter((item) => {
        if (!item?.id) return false
        if (seen.has(String(item.id))) return false
        seen.add(String(item.id))
        return true
      })
    }
  } catch (e) {
    console.error('加载评论失败', e)
    ElMessage.error(e?.message || '评论加载失败')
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

function findRootComment(list, commentId) {
  const id = toIdString(commentId)
  for (const item of list) {
    if (toIdString(item.id) === id) return item
    if (Array.isArray(item.replies) && item.replies.some((r) => toIdString(r.id) === id)) return item
  }
  return null
}

function findCommentById(list, id) {
  const n = toIdString(id)
  for (const item of list) {
    if (toIdString(item.id) === n) return item
    if (Array.isArray(item.replies)) {
      const r = item.replies.find((x) => toIdString(x.id) === n)
      if (r) return r
    }
  }
  return null
}

async function handlePostComment(text) {
  const content = typeof text === 'string' ? text.trim() : ''
  if (!content || !newsId.value) return
  const parentId = replyParentId.value ? toIdString(replyParentId.value) : null
  try {
    const res = await postComment({
      targetType: CommentTargetType.GAME_NEWS,
      targetId: newsId.value,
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
      ElMessage.success('评论已发布')
    }
  } catch (e) {
    console.error('发布评论失败', e)
    ElMessage.error(e?.message || '发布失败')
  }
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
  } catch (e) {
    console.error('更新评论点赞失败', e)
    ElMessage.error(e?.message || '操作失败')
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
  } catch (e) {
    console.error('更新评论点踩失败', e)
    ElMessage.error(e?.message || '操作失败')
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
  } catch (e) {
    console.error('举报评论失败', e)
    ElMessage.error(e?.message || '举报失败')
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
  if (!parentCommentId || !newsId.value) return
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
    const existingIds = new Set(root.replies.map((r) => toIdString(r.id)))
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

onMounted(async () => {
  await load()
  await loadComments(true)
})
watch(() => route.params.id, async () => {
  await load()
  await loadComments(true)
})

function goBack() {
  const fromPage = route.query.fromPage
  const kw = route.query.keyword
  router.push({
    name: 'GameNewsHome',
    query: {
      ...(fromPage != null && { page: fromPage }),
      ...(kw != null && kw !== '' && { keyword: kw }),
    },
  })
}

function formatTime(t) {
  return t ? new Date(t).toLocaleString() : ''
}
</script>
