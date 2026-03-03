<template>
  <div class="min-h-screen bg-slate-950 text-white">
    <!-- 顶部 Hero 区 -->
    <div class="relative h-[420px] overflow-hidden">
      <img
          v-if="detail?.heroImage"
          :src="detail.heroImage"
          alt=""
          class="absolute inset-0 h-full w-full object-cover"
      />
      <div class="absolute inset-0 bg-gradient-to-r from-black via-black/70 to-slate-900" />

      <div
          class="relative mx-auto flex h-full max-w-6xl items-center gap-6 px-4"
      >
        <img
            v-if="detail?.game?.coverUrl"
            :src="detail.game.coverUrl"
            alt="cover"
            class="h-72 w-56 rounded-xl object-cover shadow-xl"
        />

        <div class="flex-1 space-y-4">
          <p class="text-xs uppercase tracking-[0.3em] text-rose-200">
            Game
          </p>
          <h1 class="text-3xl font-bold">
            {{ detail?.game?.title }}
          </h1>
          <p class="text-sm text-slate-200">
            {{ detail?.game?.descrBrief }}
          </p>

          <div class="flex flex-wrap gap-2 text-xs">
            <span
                v-for="platform in detail?.platforms || []"
                :key="platform.code"
                class="rounded-full bg-white/10 px-3 py-1"
            >
              {{ platform.name }}
            </span>
          </div>

          <div class="flex flex-wrap items-center gap-3 text-sm">
            <button
                class="btn-like inline-flex items-center rounded-full border px-3 py-1 text-sm transition hover:bg-slate-100"
                :class="interaction.liked ? 'border-blue-500 text-blue-600 bg-blue-50' : 'border-slate-300 text-slate-700'"
                :disabled="interactionLoading"
                @click="onToggleGameLike"
            >
              点赞
            </button>

            <button
                class="btn-dislike inline-flex items-center rounded-full border px-3 py-1 text-sm transition hover:bg-slate-100"
                :class="interaction.disliked ? 'border-slate-500 text-slate-700 bg-slate-100' : 'border-slate-300 text-slate-700'"
                :disabled="interactionLoading"
                @click="onToggleGameDislike"
            >
              不喜欢
            </button>

            <button
                class="btn-library inline-flex items-center rounded-full border px-3 py-1 text-sm transition hover:bg-slate-100"
                :class="interaction.inLibrary ? 'border-emerald-500 text-emerald-600 bg-emerald-50' : 'border-slate-300 text-slate-700'"
                :disabled="interactionLoading"
                @click="onToggleGameLibrary"
            >
              {{ interaction.inLibrary ? "已在库中" : "加入库" }}
            </button>

            <button
                class="btn-wishlist inline-flex items-center rounded-full border px-3 py-1 text-sm transition hover:bg-slate-100"
                :class="interaction.inWishlist ? 'border-amber-500 text-amber-600 bg-amber-50' : 'border-slate-300 text-slate-700'"
                :disabled="interactionLoading"
                @click="onToggleGameWishlist"
            >
              {{ interaction.inWishlist ? "已在愿望单" : "加入愿望单" }}
            </button>

            <select
                v-model="status"
                class="rounded bg-white/10 px-3 py-2 text-sm"
            >
              <option value="not-started">未开始</option>
              <option value="playing">在玩</option>
              <option value="completed">已通关</option>
              <option value="backlog">搁置</option>
            </select>

            <div class="flex flex-wrap items-center gap-3 text-xs text-slate-300">
              <span class="inline-flex items-center gap-1">
                <EyeIcon class="h-4 w-4" />
                {{ detail?.stats?.views || 0 }}
              </span>
              <span class="inline-flex items-center gap-1">
                <HeartIcon class="h-4 w-4 text-rose-400" />
                {{ detail?.stats?.favorites || 0 }}
              </span>
              <span class="inline-flex items-center gap-1">
                <ChatBubbleLeftEllipsisIcon class="h-4 w-4" />
                {{ detail?.stats?.comments || 0 }}
              </span>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 主体内容 -->
    <div class="mx-auto max-w-6xl space-y-8 px-4 py-8">
      <!-- 媒体画廊 -->
      <section
          v-if="detail?.media?.length"
          class="rounded-2xl bg-slate-900 p-4 shadow"
      >
        <h3 class="mb-3 text-lg font-semibold">媒体画廊</h3>
        <div class="flex items-center gap-4 overflow-x-auto pb-3">
          <button
              v-for="(item, idx) in detail.media"
              :key="idx"
              class="relative h-32 min-w-[200px] overflow-hidden rounded-lg bg-slate-800"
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
            class="space-y-4 rounded-2xl bg-white p-6 text-slate-900 shadow dark:bg-slate-800 dark:text-white"
        >
          <h3 class="text-lg font-bold">游戏介绍</h3>
          <p class="leading-relaxed">
            {{ detail?.game?.description || '暂无介绍' }}
          </p>
        </article>

        <aside
            class="space-y-4 rounded-2xl bg-white p-6 text-slate-900 shadow dark:bg-slate-800 dark:text-white"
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

          <div class="space-y-2 text-sm">
            <p class="text-slate-500">外部链接</p>
            <div class="flex flex-wrap gap-2">
              <a
                  v-for="link in detail?.links || []"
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
            class="rounded-2xl bg-white p-6 text-slate-900 shadow dark:bg-slate-800 dark:text-white"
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
                class="flex w-full items-center justify-between rounded-lg px-3 py-2 text-left hover:bg-slate-50 dark:hover:bg-slate-700"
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


      <section v-if="relatedList.length">
        <div class="rounded-2xl bg-white p-6 text-slate-900 shadow dark:bg-slate-800 dark:text-white">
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

      <!-- 评论占位 -->
      <section
          class="rounded-2xl bg-white p-6 text-slate-900 shadow dark:bg-slate-800 dark:text-white"
      >
        <h4 class="text-lg font-bold">评论</h4>
        <p class="text-sm text-slate-500">评论组件预留</p>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import gameApi from '@/api/gameApi'
import { getRelatedGame } from '@/api/portal/recommendApi'
import {
  fetchGameInteraction,
  toggleGameDislike,
  toggleGameLike,
  toggleGameLibrary,
  toggleGameWishlist,
} from '@/api/gameInteraction'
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

const route = useRoute()
const router = useRouter()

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

const fetchDetail = async () => {
  try {
    const { id } = route.params
    const res = await gameApi.fetchGameDetail(id as string)
    detail.value = normalizeDetail(res)
  } catch (e) {
    console.error('Failed to fetch game detail:', e)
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
    relatedList.value = res?.data || res || []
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

const onToggleGameLibrary = async () => {
  if (!contentId.value || interactionLoading.value) return
  interactionLoading.value = true
  try {
    const res = await toggleGameLibrary(toIdString(contentId.value))
    if (res.code === 200) {
      interaction.value.inLibrary = res.data
    }
  } finally {
    interactionLoading.value = false
  }
}

const onToggleGameWishlist = async () => {
  if (!contentId.value || interactionLoading.value) return
  interactionLoading.value = true
  try {
    const res = await toggleGameWishlist(toIdString(contentId.value))
    if (res.code === 200) {
      interaction.value.inWishlist = res.data
    }
  } finally {
    interactionLoading.value = false
  }
}

const openMedia = (item: any) => {
  if (item.url && item.type === 'video') {
    window.open(item.url, '_blank')
  }
}

const normalizeDetail = (raw: any) => {
  const source = raw?.data || raw || {}
  return {
    heroImage: source.heroImage || source.coverUrl || '',
    links: Array.isArray(source.links) ? source.links.filter((item: any) => item?.url) : [],
    media: Array.isArray(source.media) ? source.media : [],
    platforms: Array.isArray(source.platforms) ? source.platforms : [],
    stats: {
      views: source?.stats?.viewCount ?? 0,
      favorites: source?.stats?.favoriteCount ?? 0,
      comments: source?.stats?.commentCount ?? 0,
    },
    game: {
      id: source.id,
      title: source.title || '',
      descrBrief: source.descrBrief || '',
      coverUrl: source.coverUrl || '',
      description: source.description || '',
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

// 初始化 & 路由复用
onMounted(async () => {
  await fetchDetail()
  await Promise.all([fetchNews(), loadInteraction(), loadRelated()])
})

watch(
    () => route.params.id,
    async () => {
      await fetchDetail()
      await Promise.all([fetchNews(), loadInteraction(), loadRelated()])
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
