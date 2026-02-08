<template>
  <section class="w-full">
    <!-- 顶部：评论 + 数量 + 最热/最新 -->
    <div class="flex items-center justify-between">
      <div class="flex items-baseline gap-2">
        <h3 class="text-2xl font-semibold text-slate-900">评论</h3>
        <span class="text-sm text-slate-400">{{ total }}</span>
      </div>

      <div v-if="enableOrder" class="flex items-center text-sm">
        <button
            type="button"
            class="px-2 py-1 transition"
            :class="orderValue === 'hot' ? 'text-slate-900 font-semibold' : 'text-slate-500 hover:text-slate-700'"
            @click="setOrder('hot')"
        >
          最热
        </button>
        <span class="mx-1 text-slate-300">|</span>
        <button
            type="button"
            class="px-2 py-1 transition"
            :class="orderValue === 'new' ? 'text-slate-900 font-semibold' : 'text-slate-500 hover:text-slate-700'"
            @click="setOrder('new')"
        >
          最新
        </button>
      </div>
    </div>

    <!-- 输入区：头像 + 文本框 + 发布 -->
    <div v-if="enableInput" class="mt-4 flex items-start gap-3">
      <img
          class="h-10 w-10 rounded-full object-cover bg-slate-100"
          :src="resolveAvatar(userAvatar)"
          alt=""
      />

      <div class="flex-1">
        <textarea
            v-model="content"
            rows="3"
            class="w-full resize-none rounded-xl border border-slate-200 bg-white px-3 py-2 text-sm text-slate-800 placeholder:text-slate-400 outline-none focus:ring-2 focus:ring-blue-500/30"
            :placeholder="placeholder"
        />
        <div class="mt-2 flex justify-end">
          <button
              type="button"
              class="px-4 py-2 rounded-full bg-blue-500 text-white text-sm font-medium transition hover:bg-blue-400 disabled:opacity-50 disabled:cursor-not-allowed"
              :disabled="!content.trim()"
              @click="handleSubmit"
          >
            发布
          </button>
        </div>
      </div>
    </div>

    <div class="mt-4 border-t border-slate-100"></div>

    <!-- Loading：轻量骨架 -->
    <div v-if="loading" class="mt-4 space-y-3">
      <div class="h-4 w-2/3 rounded bg-slate-100 animate-pulse"></div>
      <div class="h-4 w-1/2 rounded bg-slate-100 animate-pulse"></div>
      <div class="h-20 w-full rounded-xl bg-slate-100 animate-pulse"></div>
    </div>

    <!-- 列表 -->
    <div v-else class="mt-4 space-y-4">
      <!-- 空态：图2那句提示 -->
      <div v-if="!comments || comments.length === 0" class="flex items-start gap-3">
        <img class="h-10 w-10 rounded-full object-cover bg-slate-100" :src="resolveAvatar(userAvatar)" alt="" />
        <div class="rounded-xl bg-slate-100 px-4 py-3 text-sm text-slate-500">
          这里是评论区，不是无人区;-)
        </div>
      </div>

      <!-- 评论项：头像 + 气泡 -->
      <article
          v-for="item in comments"
          :key="item.id"
          class="flex items-start gap-3"
      >
        <img
            class="h-10 w-10 rounded-full object-cover bg-slate-100"
            :src="resolveAvatar(item.avatar)"
            alt=""
        />

        <div class="flex-1 min-w-0">
          <div class="flex items-center gap-2">
            <span class="text-sm font-medium text-slate-900 truncate">{{ item.username }}</span>
            <span class="text-xs text-slate-400">{{ item.timeText }}</span>
            <span
                v-if="item.pinned"
                class="text-xs px-2 py-0.5 rounded-full bg-amber-100 text-amber-700"
            >
              置顶
            </span>
          </div>

          <div class="mt-2 rounded-xl bg-slate-100 px-4 py-3 text-sm text-slate-700 whitespace-pre-wrap break-words">
            {{ item.content }}
          </div>

          <div class="mt-2 flex items-center gap-4 text-xs text-slate-500">
            <button type="button" class="hover:text-slate-700" @click="handleLike(item.id)">
              {{ item.likedByCurrentUser ? '已赞' : '点赞' }}
              <span v-if="item.likeCount">&nbsp;{{ item.likeCount }}</span>
            </button>

            <button type="button" class="hover:text-slate-700" @click="handleDislike(item.id)">
              {{ item.dislikedByCurrentUser ? '已踩' : '踩' }}
              <span v-if="item.dislikeCount">&nbsp;{{ item.dislikeCount }}</span>
            </button>

            <button type="button" class="hover:text-slate-700" @click="handleReply(item.id)">
              回复
            </button>

            <span v-if="item.replyCount" class="text-slate-400">
              {{ item.replyCount }} 条回复
            </span>
          </div>
        </div>
      </article>

      <!-- 加载更多（按钮 + 触底观察） -->
      <div v-if="showLoadMore" ref="loadMoreRef" class="py-3 flex justify-center">
        <button
            type="button"
            class="text-sm text-blue-600 hover:text-blue-500"
            @click="handleLoadMore"
        >
          加载更多
        </button>
      </div>
    </div>
  </section>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { BASE_URL } from '@/api/request'
import defaultAvatar from '@/assets/avatar.png'

const props = defineProps({
  total: { type: Number, default: 0 },
  comments: { type: Array, default: () => [] },
  loading: { type: Boolean, default: false },
  order: { type: String, default: 'hot' },
  userAvatar: String,
  enableInput: { type: Boolean, default: true },
  enableOrder: { type: Boolean, default: true },
  placeholder: { type: String, default: '添加评论…' },
  showLoadMore: { type: Boolean, default: false }
})

const emit = defineEmits([
  'update:order',
  'submit',
  'like',
  'dislike',
  'reply',
  'load-more'
])

const resolveAvatar = (avatar) => {
  if (!avatar) return defaultAvatar
  if (/^https?:\/\//i.test(avatar)) return avatar
  if (avatar.startsWith('/')) return `${BASE_URL}${avatar}`
  return `${BASE_URL}/${avatar}`
}

const content = ref('')

const orderValue = computed({
  get: () => props.order,
  set: (val) => emit('update:order', val)
})

function setOrder(val) {
  if (val !== orderValue.value) {
    orderValue.value = val
  }
}

function handleSubmit() {
  const text = content.value.trim()
  if (!text) return
  emit('submit', text)
  content.value = ''
}

function handleLike(id) {
  emit('like', id)
}

function handleDislike(id) {
  emit('dislike', id)
}

function handleReply(id) {
  emit('reply', id)
}

function handleLoadMore() {
  if (props.loading) return
  emit('load-more')
}

const loadMoreRef = ref(null)
let observer = null

function setupObserver() {
  if (!loadMoreRef.value) return
  if (observer) observer.disconnect()

  observer = new IntersectionObserver((entries) => {
    entries.forEach((entry) => {
      if (entry.isIntersecting) handleLoadMore()
    })
  })

  observer.observe(loadMoreRef.value)
}

onMounted(() => {
  if (props.showLoadMore) nextTick(setupObserver)
})

watch(
    () => props.showLoadMore,
    (val) => {
      if (val) nextTick(setupObserver)
      else if (observer) observer.disconnect()
    }
)

onBeforeUnmount(() => {
  if (observer) observer.disconnect()
})
</script>
